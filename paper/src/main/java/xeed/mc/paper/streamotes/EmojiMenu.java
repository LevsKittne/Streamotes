package xeed.mc.paper.streamotes;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;

final class EmojiMenu {
    private static final TextColor BLUE = TextColor.fromHexString("#5CD0FF");
    private static final TextColor LIGHT = TextColor.fromHexString("#A8E6FF");
    private static final TextColor GOLD = TextColor.fromHexString("#FFC94A");
    private static final int PER_PAGE = 60;
    private static final ClickCallback.Options OPTIONS = ClickCallback.Options.builder()
            .uses(ClickCallback.UNLIMITED_USES).lifetime(Duration.ofHours(6)).build();

    private final Streamotes plugin;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15)).followRedirects(HttpClient.Redirect.NORMAL).build();
    private volatile Map<String, String> emotes = Map.of();

    EmojiMenu(Streamotes plugin) {
        this.plugin = plugin;
    }

    void start() {
        plugin.getServer().getAsyncScheduler().runAtFixedRate(plugin, t -> load(), 1, 360, TimeUnit.MINUTES);
    }

    void reload() {
        plugin.getServer().getAsyncScheduler().runNow(plugin, t -> load());
    }

    private JsonElement get(String url) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(30))
                .header("User-Agent", "Streamotes-Oxean").build();
        HttpResponse<String> r = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() != 200) {
            throw new IllegalStateException(url + " -> " + r.statusCode());
        }
        return JsonParser.parseString(r.body());
    }

    private static void collect(Map<String, String> out, JsonArray list, String key, String source) {
        if (list == null) {
            return;
        }
        for (JsonElement e : list) {
            out.putIfAbsent(e.getAsJsonObject().get(key).getAsString(), source);
        }
    }

    private void load() {
        ModConfigModel cfg = plugin.modConfig();
        Map<String, String> out = new LinkedHashMap<>();
        for (String raw : cfg.emoteChannels) {
            String ch = raw.toLowerCase(Locale.ROOT);
            String id;
            try {
                id = get("https://api.ivr.fi/v2/twitch/user?login=" + ch).getAsJsonArray().get(0).getAsJsonObject().get("id").getAsString();
            } catch (Exception e) {
                plugin.getLogger().warning("twitch " + ch + ": " + e.getMessage());
                continue;
            }
            if (cfg.x7tvChannelEmotes) {
                try {
                    JsonObject set = get("https://7tv.io/v3/users/twitch/" + id).getAsJsonObject().getAsJsonObject("emote_set");
                    collect(out, set.getAsJsonArray("emotes"), "name", "7TV " + ch);
                } catch (Exception e) {
                    plugin.getLogger().warning("7tv " + ch + ": " + e.getMessage());
                }
            }
            if (cfg.bttvChannelEmotes) {
                try {
                    JsonObject b = get("https://api.betterttv.net/3/cached/users/twitch/" + id).getAsJsonObject();
                    collect(out, b.getAsJsonArray("channelEmotes"), "code", "BTTV " + ch);
                    collect(out, b.getAsJsonArray("sharedEmotes"), "code", "BTTV " + ch);
                } catch (Exception e) {
                    plugin.getLogger().warning("bttv " + ch + ": " + e.getMessage());
                }
            }
        }
        if (cfg.x7tvEmotes) {
            try {
                collect(out, get("https://7tv.io/v3/emote-sets/global").getAsJsonObject().getAsJsonArray("emotes"), "name", "7TV");
            } catch (Exception e) {
                plugin.getLogger().warning("7tv global: " + e.getMessage());
            }
        }
        if (cfg.bttvEmotes) {
            try {
                collect(out, get("https://api.betterttv.net/3/cached/emotes/global").getAsJsonArray(), "code", "BTTV");
            } catch (Exception e) {
                plugin.getLogger().warning("bttv global: " + e.getMessage());
            }
        }
        if (!out.isEmpty()) {
            emotes = out;
        }
        plugin.getLogger().info("Emoji menu: " + out.size() + " emotes");
    }

    void show(Player p, String query, int page) {
        Map<String, String> all = emotes;
        String q = query.toLowerCase(Locale.ROOT);
        List<String> names = all.keySet().stream().filter(n -> q.isEmpty() || n.toLowerCase(Locale.ROOT).contains(q)).toList();
        int pages = Math.max(1, (names.size() + PER_PAGE - 1) / PER_PAGE);
        int cur = Math.max(0, Math.min(page, pages - 1));
        List<ActionButton> buttons = new ArrayList<>();
        for (String n : names.subList(cur * PER_PAGE, Math.min(names.size(), (cur + 1) * PER_PAGE))) {
            String label = n.length() > 16 ? n.substring(0, 15) + "…" : n;
            buttons.add(ActionButton.builder(Component.text(label, NamedTextColor.WHITE))
                    .tooltip(Component.text(n, BLUE).appendNewline().append(Component.text(all.get(n), NamedTextColor.GRAY))
                            .appendNewline().append(Component.text("Нажми, чтобы скопировать", LIGHT)))
                    .width(100)
                    .action(DialogAction.staticAction(ClickEvent.copyToClipboard(n)))
                    .build());
        }
        if (cur > 0) {
            buttons.add(nav("← Назад", p, query, cur - 1));
        }
        if (cur < pages - 1) {
            buttons.add(nav("Вперёд →", p, query, cur + 1));
        }
        buttons.add(ActionButton.builder(Component.text("Искать", GOLD))
                .width(100)
                .action(DialogAction.customClick((view, audience) -> {
                    String text = view.getText("q");
                    p.getScheduler().run(plugin, t -> show(p, text == null ? "" : text.strip(), 0), null);
                }, OPTIONS))
                .build());
        Component info = all.isEmpty()
                ? Component.text("Список ещё загружается, попробуй через минуту.", NamedTextColor.GRAY)
                : Component.text("Нажми на эмодзи, чтобы скопировать название, потом вставь его в чат. Найдено: " + names.size()
                        + (pages > 1 ? ", страница " + (cur + 1) + " из " + pages : ""), LIGHT);
        Dialog dialog = Dialog.create(b -> b.empty()
                .base(DialogBase.builder(Component.text("Эмодзи Streamotes", GOLD))
                        .canCloseWithEscape(true)
                        .pause(false)
                        .afterAction(DialogBase.DialogAfterAction.NONE)
                        .body(List.of(DialogBody.plainMessage(info, 400)))
                        .inputs(List.of(DialogInput.text("q", Component.text("Поиск", LIGHT)).initial(query).width(300).maxLength(32).build()))
                        .build())
                .type(DialogType.multiAction(buttons).columns(5).build()));
        p.showDialog(dialog);
    }

    private ActionButton nav(String label, Player p, String query, int page) {
        return ActionButton.builder(Component.text(label, BLUE))
                .width(100)
                .action(DialogAction.customClick((view, audience) -> p.getScheduler().run(plugin, t -> show(p, query, page), null), OPTIONS))
                .build();
    }
}
