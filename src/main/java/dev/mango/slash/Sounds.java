package dev.mango.slash;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Custom .ogg files are copied into the mangoslash_custom resource pack.
 * swing.ogg and hit.ogg also replace the vanilla spear sounds.
 */
public final class Sounds {
	private static final Logger LOG = LoggerFactory.getLogger("mangoslash");
	public static final String[] EVENTS = {"charge_start", "charge_loop", "release", "swing", "hit", "void", "elytra_lunge"};
	public static final Path FOLDER = FabricLoader.getInstance().getConfigDir().resolve("mangoslash").resolve("sounds");
	private static final Path PACK = FabricLoader.getInstance().getGameDir().resolve("resourcepacks").resolve("mangoslash_custom");
	private static final List<String> CUSTOM = new ArrayList<>();

	public static int reload() {
		CUSTOM.clear();
		try {
			Files.createDirectories(FOLDER);
			Path out = PACK.resolve("assets/mangoslash/sounds/custom");
			Files.createDirectories(out);
			Files.createDirectories(PACK.resolve("assets/minecraft"));
			List<String> own = new ArrayList<>();
			List<String> vanilla = new ArrayList<>();
			try (DirectoryStream<Path> files = Files.newDirectoryStream(FOLDER, "*.ogg")) {
				for (Path file : files) {
					if (!check(file)) continue;
					String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
					name = name.substring(0, name.length() - 4).replaceAll("[^a-z0-9_-]", "_");
					Files.copy(file, out.resolve(name + ".ogg"), StandardCopyOption.REPLACE_EXISTING);
					String sound = "{\"sounds\":[\"mangoslash:custom/" + name + "\"]}";
					own.add("\"custom." + name + "\":" + sound);
					CUSTOM.add(name);
					if (List.of(EVENTS).contains(name)) {
						own.add("\"" + name + "\":{\"replace\":true,\"sounds\":[\"mangoslash:custom/" + name + "\"]}");
					}
					String event = name.equals("swing") ? "attack" : name.equals("hit") ? "hit" : null;
					if (event != null) {
						for (String material : new String[] {"spear", "spear_wood"}) {
							vanilla.add("\"item." + material + "." + event + "\":{\"replace\":true,\"sounds\":[\"mangoslash:custom/" + name + "\"]}");
						}
					}
					LOG.info("Loaded custom sound custom:{}", name);
				}
			}
			Files.writeString(PACK.resolve("assets/mangoslash/sounds.json"), "{" + String.join(",", own) + "}");
			Files.writeString(PACK.resolve("assets/minecraft/sounds.json"), "{" + String.join(",", vanilla) + "}");
			Files.writeString(PACK.resolve("pack.mcmeta"),
					"{\"pack\":{\"description\":\"Mango Slash custom sounds\",\"min_format\":97,\"max_format\":97}}");
			LOG.info("{} custom sound(s) in {}. Enable mangoslash_custom and press F3+T.", CUSTOM.size(), FOLDER);
		} catch (IOException e) {
			LOG.error("Could not load custom sounds from {}", FOLDER, e);
		}
		return CUSTOM.size();
	}

	/** Minecraft plays Ogg Vorbis only; stereo plays without distance fading. */
	private static boolean check(Path file) throws IOException {
		byte[] data = Files.readAllBytes(file);
		String head = new String(data, 0, Math.min(data.length, 128), StandardCharsets.ISO_8859_1);
		int at = head.indexOf("\u0001vorbis");
		if (!head.startsWith("OggS") || at < 0 || at + 11 >= data.length) {
			LOG.warn("Skipped {}: not an Ogg Vorbis file (renamed mp3 and Opus do not work)", file.getFileName());
			return false;
		}
		int channels = data[at + 11] & 255;
		if (channels != 1) LOG.warn("{} has {} channels; convert it to mono", file.getFileName(), channels);
		return true;
	}

	public static List<String> options() {
		List<String> list = new ArrayList<>(List.of("pack", "trident", "breeze", "sonic", "off"));
		for (String name : CUSTOM) list.add("custom:" + name);
		return list;
	}

	private static String idFor(String choice, String builtIn) {
		if (choice.startsWith("custom:")) return "mangoslash:custom." + choice.substring(7);
		return switch (choice) {
			case "pack" -> builtIn;
			case "trident" -> "minecraft:item.trident.riptide_3";
			case "breeze" -> "minecraft:entity.breeze.wind_burst";
			case "sonic" -> "minecraft:entity.warden.sonic_boom";
			default -> null;
		};
	}

	public static void play(String choice, String builtIn) {
		Minecraft mc = Minecraft.getInstance();
		String id = idFor(choice, builtIn);
		if (id == null || mc.player == null || mc.level == null) return;
		if (mc.getSoundManager().getSoundEvent(Identifier.parse(id)) == null) {
			LOG.warn("NOT LOADED: SoundEvent {} (nothing played). For custom sounds enable mangoslash_custom and press F3+T.", id);
			return;
		}
		SoundEvent event = SoundEvent.createVariableRangeEvent(Identifier.parse(id));
		mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(), event,
				SoundSource.PLAYERS, MangoClient.config.volume, MangoClient.config.pitch, false);
	}

	public static void stop(String builtIn) {
		Minecraft.getInstance().getSoundManager().stop(Identifier.parse(builtIn), SoundSource.PLAYERS);
	}

	/** Reports the SoundEvent ID and whether its .ogg is really there, then plays it. */
	public static String test(String name) {
		Minecraft mc = Minecraft.getInstance();
		String id = "mangoslash:" + name;
		boolean event = mc.getSoundManager().getSoundEvent(Identifier.parse(id)) != null;
		String path = CUSTOM.contains(name) && mc.getResourcePackRepository().getSelectedIds().contains("file/mangoslash_custom")
				? "sounds/custom/" + name + ".ogg" : "sounds/" + name + ".ogg";
		boolean file = mc.getResourceManager().getResource(Identifier.fromNamespaceAndPath("mangoslash", path)).isPresent();
		String report = id + " event=" + (event ? "OK" : "MISSING") + " ogg=mangoslash:" + path + " " + (file ? "OK" : "MISSING");
		LOG.info(report);
		play("pack", id);
		return report;
	}
}
