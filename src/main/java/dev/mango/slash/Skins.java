package dev.mango.slash;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Writes the small mangoslash_skin pack that points every vanilla spear at the chosen model. */
public final class Skins {
	private static final Logger LOG = LoggerFactory.getLogger("mangoslash");
	private static final String[] TIERS = {"wooden", "stone", "copper", "iron", "golden", "diamond", "netherite"};
	private static final Path PACK = FabricLoader.getInstance().getGameDir().resolve("resourcepacks").resolve("mangoslash_skin");

	public static List<String> options() {
		return List.of("default_spear", "katana_spear", "void_katana", "custom:" + MangoClient.config.customSkin);
	}

	private static String model(String skin, String tier) {
		if (skin.equals("default_spear")) return tier + "_spear";
		return skin.startsWith("custom:") ? skin.substring(7) : skin;
	}

	/** Returns a chat message. Nothing changes if a model is missing, so no purple-black items. */
	public static String apply(String skin) {
		Minecraft mc = Minecraft.getInstance();
		for (String tier : TIERS) {
			Identifier file = Identifier.fromNamespaceAndPath("mango", "models/item/" + model(skin, tier) + ".json");
			if (mc.getResourceManager().getResource(file).isEmpty()) {
				LOG.warn("Skin {} not applied: missing {}", skin, file);
				return "Missing " + file + ". Enable 1-RESOURCEPACK (v14) first.";
			}
		}
		try {
			Path items = PACK.resolve("assets/minecraft/items");
			Files.createDirectories(items);
			Files.writeString(PACK.resolve("pack.mcmeta"),
					"{\"pack\":{\"description\":\"Mango Slash skin\",\"min_format\":97,\"max_format\":97}}");
			for (String tier : TIERS) {
				Files.writeString(items.resolve(tier + "_spear.json"),
						"{\"model\":{\"type\":\"minecraft:model\",\"model\":\"mango:item/" + model(skin, tier)
								+ "\"},\"swap_animation_scale\":1.95}");
			}
		} catch (IOException e) {
			LOG.error("Could not write skin pack {}", PACK, e);
			return "Could not write the skin pack; see latest.log";
		}
		MangoClient.config.skin = skin;
		MangoClient.config.save();
		if (!mc.getResourcePackRepository().getSelectedIds().contains("file/mangoslash_skin")) {
			return "Skin saved. Enable mangoslash_skin ABOVE 1-RESOURCEPACK (once).";
		}
		mc.reloadResourcePacks();
		return "Skin: " + skin + " (reloading)";
	}
}
