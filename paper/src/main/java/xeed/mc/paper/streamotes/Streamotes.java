package xeed.mc.paper.streamotes;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import io.papermc.paper.event.server.ServerResourcesReloadedEvent;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.regex.Pattern;

public final class Streamotes extends JavaPlugin implements Listener {
	public static final Pattern VALID_CHANNEL_PATTERN = Pattern.compile("[_a-zA-Z]\\w+");

	private static final String CHANNEL = "xeed:streamotes";
	private static final String COMMAND = "streamotes";
	private static final String RELOAD = "reload";
	private static final String FORCE_RELOAD = "force-reload";
	private static final String EMOJIS = "emojis";

	private static final int SCHEMA_VERSION = 1;

	private ModConfigModel config = new ModConfigModel();
	private String version = "0.0.0";
	private final EmojiMenu emojiMenu = new EmojiMenu(this);

	ModConfigModel modConfig() {
		return config;
	}

	private String getConfigPath() {
		return getServer().getPluginsFolder().toPath().resolve("../config/streamotes.json5").toString();
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onPlayerRegisterChannel(PlayerRegisterChannelEvent event) {
		if (event.getChannel().equals(CHANNEL)) {
			getServer().getAsyncScheduler().runDelayed(this, t -> {
				event.getPlayer().sendPluginMessage(this, CHANNEL, createConfigPacket(false));
				getLogger().info("Sent config packet to " + event.getPlayer().getName());
			}, 200, TimeUnit.MILLISECONDS);
		}
	}

	@EventHandler(priority = EventPriority.MONITOR)
	public void onJoin(PlayerJoinEvent event) {
		var player = event.getPlayer();
		player.getScheduler().runDelayed(this, t -> {
			if (player.isOnline() && player.getListeningPluginChannels().contains(CHANNEL)) {
				player.sendPluginMessage(this, CHANNEL, createConfigPacket(false));
				getLogger().info("Resent config packet to " + player.getName());
			}
		}, null, 40);
	}

	@SuppressWarnings({ "deprecation", "ConstantValue" })
	private String getSelfVersion() {
		try {
			var desc = getDescription();
			if (desc != null) return desc.getVersion();
		}
		catch (Throwable ignored) {
		}

		try {
			return getPluginMeta().getVersion();
		}
		catch (Throwable ignored) {
			return "0.0.0";
		}
	}

	private void onReload(boolean forceClear) {
		reloadModConfig();
		getServer().sendPluginMessage(this, CHANNEL, createConfigPacket(forceClear));
		emojiMenu.reload();
	}

	@EventHandler(priority = EventPriority.MONITOR)
	public void onReload(ServerResourcesReloadedEvent event) {
		onReload(false);
	}

	private void reloadModConfig() {
		var gson = new Gson();
		try (var input = new InputStreamReader(new FileInputStream(getConfigPath()))) {
			config = gson.fromJson(input, ModConfigModel.class);
			ModConfigModel.verifyChannels(config);
			getLogger().info("Config reloaded");
		}
		catch (IOException e) {
			getLogger().log(Level.SEVERE, "Config reload failed", e);
		}
		version = getSelfVersion();
	}

	private void saveModConfig() {
		var gson = new GsonBuilder().setPrettyPrinting().create();
		try (var output = new OutputStreamWriter(new FileOutputStream(getConfigPath()))) {
			ModConfigModel.verifyChannels(config);
			output.write(gson.toJson(config));
		}
		catch (IOException e) {
			getLogger().log(Level.SEVERE, "Config save failed", e);
		}
	}

	@Override
	public void onEnable() {
		if (!new File(getConfigPath()).exists()) {
			saveModConfig();
		}

		var cmd = Objects.requireNonNull(getCommand(COMMAND));
		cmd.setUsage("Usage: /" + COMMAND + " [" + EMOJIS + "|" + RELOAD + "|" + FORCE_RELOAD + "]");
		cmd.setTabCompleter(this);
		cmd.setExecutor(this);

		getServer().getPluginManager().registerEvents(this, this);
		getServer().getMessenger().registerOutgoingPluginChannel(this, CHANNEL);
		reloadModConfig();
		emojiMenu.start();
	}

	@Override
	public void onDisable() {
		getServer().getMessenger().unregisterOutgoingPluginChannel(this, CHANNEL);
	}

	private byte[] createConfigPacket(boolean forceClear) {
		config.forceClearCache = forceClear;
		config.versionName = version;
		config.versionCode = SCHEMA_VERSION;
		var json = new Gson().toJson(config, ModConfigModel.class);
		return json.getBytes(StandardCharsets.UTF_8);
	}

	@Override
	public @Nullable List<String> onTabComplete(@NonNull CommandSender sender, Command command, @NonNull String alias, String @NonNull [] args) {
		if (command.getName().equals(COMMAND) && args.length == 1) {
			boolean admin = sender.hasPermission("xeed.mc.streamotes") || sender.isOp();
			var options = admin ? List.of(EMOJIS, FORCE_RELOAD, RELOAD) : List.of(EMOJIS);
			return options.stream().filter(o -> o.startsWith(args[0])).toList();
		}

		return super.onTabComplete(sender, command, alias, args);
	}

	@Override
	public boolean onCommand(@NotNull CommandSender sender, Command command, @NotNull String label, String @NonNull [] args) {
		if (command.getName().equals(COMMAND)) {
			if (args.length > 0 && args[0].equalsIgnoreCase(EMOJIS)) {
				if (!(sender instanceof Player player)) {
					sender.sendMessage("Only for players");
					return true;
				}
				emojiMenu.show(player, String.join(" ", Arrays.copyOfRange(args, 1, args.length)), 0);
				return true;
			}
			if (args.length > 0 && (args[0].equals(RELOAD) || args[0].equals(FORCE_RELOAD))) {
				if (!sender.hasPermission("xeed.mc.streamotes") && !sender.isOp()) {
					sender.sendMessage("Insufficient permissions to execute command!");
					return true;
				}

				onReload(args[0].equals(FORCE_RELOAD));
				return true;
			}
		}

		return super.onCommand(sender, command, label, args);
	}
}
