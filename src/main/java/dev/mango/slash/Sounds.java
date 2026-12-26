package dev.mango.slash;

import java.io.IOException;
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

/** Custom .ogg files are copied into a small resource pack that Minecraft can load. */
public final class Sounds {
	public static final Path FOLDER = FabricLoader.getInstance().getConfigDir().resolve("mangoslash").resolve("sounds");
	private static final Path PACK = FabricLoader.getInstance().getGameDir().resolve("resourcepacks").resolve("mangoslash_custom");
	private static final List<String> CUSTOM = new ArrayList<>();

	public static int reload() {
		CUSTOM.clear();
		try {
			Files.createDirectories(FOLDER);
			Path out = PACK.resolve("assets/mangoslash/sounds/custom");
			Files.createDirectories(out);
			StringBuilder json = new StringBuilder("{");
			try (DirectoryStream<Path> files = Files.newDirectoryStream(FOLDER, "*.ogg")) {
				for (Path file : files) {
					String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
					name = name.substring(0, name.length() - 4).replaceAll("[^a-z0-9_-]", "_");
					Files.copy(file, out.resolve(name + ".ogg"), StandardCopyOption.REPLACE_EXISTING);
					if (!CUSTOM.isEmpty()) json.append(',');
					json.append("\"custom.").append(name).append("\":{\"sounds\":[\"mangoslash:custom/").append(name).append("\"]}");
					CUSTOM.add(name);
				}
			}
			json.append('}');
			Files.writeString(PACK.resolve("assets/mangoslash/sounds.json"), json.toString());
			Files.writeString(PACK.resolve("pack.mcmeta"),
					"{\"pack\":{\"description\":\"Mango Slash custom sounds\",\"min_format\":97,\"max_format\":97}}");
		} catch (IOException e) {
			System.err.println("[mangoslash] Could not load custom sounds: " + e);
		}
		return CUSTOM.size();
	}

	public static List<String> options() {
		List<String> list = new ArrayList<>(List.of("pack", "trident", "breeze", "sonic", "off"));
		for (String name : CUSTOM) list.add("custom:" + name);
		return list;
	}

	private static String idFor(String choice, String packId) {
		if (choice.startsWith("custom:")) return "mangoslash:custom." + choice.substring(7);
		return switch (choice) {
			case "pack" -> packId;
			case "trident" -> "minecraft:item.trident.riptide_3";
			case "breeze" -> "minecraft:entity.breeze.wind_burst";
			case "sonic" -> "minecraft:entity.warden.sonic_boom";
			default -> null;
		};
	}

	public static void play(String choice, String packId) {
		Minecraft mc = Minecraft.getInstance();
		String id = idFor(choice, packId);
		if (id == null || mc.player == null || mc.level == null) return;
		SoundEvent event = SoundEvent.createVariableRangeEvent(Identifier.parse(id));
		mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(), event,
				SoundSource.PLAYERS, MangoClient.config.volume, MangoClient.config.pitch, false);
	}
}
