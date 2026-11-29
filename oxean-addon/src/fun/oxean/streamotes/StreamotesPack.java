package fun.oxean.streamotes;

import java.io.IOException;
import java.io.InputStream;
import java.net.ConnectException;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.SocketTimeoutException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class StreamotesPack implements ClientModInitializer {
    public static final String CHANNEL_ID = "99899949";
    private static final String NAMESPACE = "oxean_streamotes";
    private static final Logger LOG = LoggerFactory.getLogger("OxeanStreamotes");
    private static final Set<String> SERVERS = Set.of("oxean.fun", "mc.oxean.fun", "89.35.130.173");
    private static final Set<String> PROVIDERS = Set.of("7tv.io", "cdn.7tv.app", "api.betterttv.net",
        "cdn.betterttv.net", "api.frankerfacez.com", "cdn.frankerfacez.com", "twitchemotes.com",
        "www.twitchmetrics.net", "static-cdn.jtvnw.net");
    private static final URI PROBE = URI.create("https://cdn.7tv.app/emote/01GGD5PJA8000FH13S498E9D8X/1x.webp");
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
    private static final FontDescription TINY = new FontDescription.Resource(Identifier.parse("oxean:tiny"));

    private record Archive(ResourceManager resources, String revision) {}
    private static final class Session {
        final Connection connection;
        volatile Runnable reload;
        boolean failed;
        boolean offered;

        Session(Connection connection) {
            this.connection = connection;
        }
    }

    private static volatile Session session;
    private static volatile Archive archive;

    @Override
    public void onInitializeClient() {
        EmoteShaders.register();
        ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> {
            var server = mc.getCurrentServer();
            if (server == null || !SERVERS.contains(ServerAddress.parseString(server.ip).getHost().toLowerCase(Locale.ROOT))) {
                session = null;
                return;
            }
            if (session == null || session.connection != handler.getConnection()) {
                session = new Session(handler.getConnection());
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> {
            if (session != null && session.connection == handler.getConnection() && !session.connection.isConnected()) {
                session = null;
            }
        });
        ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(id("emotes"), new SimpleReloadListener<Archive>() {
            @Override
            protected Archive prepare(PreparableReloadListener.SharedState state) {
                ResourceManager manager = state.resourceManager();
                var revision = manager.getResource(id("revision.txt"));
                if (revision.isEmpty()) {
                    return null;
                }
                try (InputStream input = revision.get().open()) {
                    String hash = new String(input.readNBytes(65), StandardCharsets.US_ASCII);
                    return hash.matches("[a-f0-9]{64}") ? new Archive(manager, hash) : null;
                } catch (IOException e) {
                    LOG.warn("Could not read the Oxean emote pack revision", e);
                    return null;
                }
            }

            @Override
            protected void apply(Archive next, PreparableReloadListener.SharedState state) {
                Archive previous = archive;
                archive = next;
                Session current = session;
                String oldRevision = previous == null ? "" : previous.revision();
                String newRevision = next == null ? "" : next.revision();
                if (current != null && current.reload != null && current.connection.isConnected() && !oldRevision.equals(newRevision)) {
                    current.reload.run();
                    LOG.info("Streamotes pack {}", next == null ? "unloaded" : "loaded: " + next.revision());
                }
            }
        });
    }

    public static void configured(Runnable reload) {
        Session current = session;
        if (current == null || current.reload != null) {
            return;
        }
        current.reload = reload;
        if (hasPack()) {
            return;
        }
        showOffer(current);
        HTTP.sendAsync(HttpRequest.newBuilder(PROBE).timeout(Duration.ofSeconds(6))
            .method("HEAD", HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.discarding())
            .whenComplete((response, error) -> {
                if (error != null || (response != null && (response.statusCode() == 403 || response.statusCode() == 451))) {
                    failed(current, PROBE, error);
                }
            });
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NAMESPACE, path);
    }

    public static boolean hasPack() {
        Session current = session;
        return current != null && current.connection.isConnected() && archive != null;
    }

    public static InputStream open(URI uri) {
        Archive current = archive;
        if (current == null || !hasPack() || !isProvider(uri)) {
            return null;
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(uri.toString().getBytes(StandardCharsets.UTF_8));
            var found = current.resources().getResource(id("http/" + HexFormat.of().formatHex(digest) + ".bin"));
            return found.isPresent() ? found.get().open() : null;
        } catch (IOException e) {
            LOG.debug("Could not open bundled emote resource", e);
            return null;
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean isProvider(URI uri) {
        return uri.getHost() != null && PROVIDERS.contains(uri.getHost().toLowerCase(Locale.ROOT));
    }

    public static void failed(URI uri, Throwable error) {
        failed(session, uri, error);
    }

    private static void failed(Session current, URI uri, Throwable error) {
        if (current == null || !isProvider(uri) || hasPack() || (error != null && !connectionError(error))) {
            return;
        }
        Minecraft.getInstance().execute(() -> {
            if (current == session) {
                current.failed = true;
                showOffer(current);
            }
        });
    }

    private static boolean connectionError(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof HttpTimeoutException || cause instanceof SocketTimeoutException
                || cause instanceof ConnectException || cause instanceof UnknownHostException
                || cause instanceof java.nio.channels.UnresolvedAddressException) {
                return true;
            }
        }
        return false;
    }

    private static void showOffer(Session current) {
        if (current.offered || !current.failed || current.reload == null || hasPack() || !current.connection.isConnected()) {
            return;
        }
        current.offered = true;
        var link = Component.literal("[Скачать пак эмоций]").withStyle(style -> style.withColor(0x7FD8FF)
            .withFont(TINY).withClickEvent(new ClickEvent.RunCommand("/pack emotes")));
        var message = Component.literal("⋆ ").withColor(0x3A8DFF)
            .append(Component.literal("Эмоции не загрузились. ").withStyle(style -> style.withColor(0x8A9BB8).withFont(TINY)))
            .append(link);
        Minecraft.getInstance().gui.hud.getChat().addClientSystemMessage(message);
    }
}
