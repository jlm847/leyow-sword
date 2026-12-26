package dev.mango.slash;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

public final class Config {
	public static final Map<String, Integer> PRESETS = new LinkedHashMap<>();
	static {
		PRESETS.put("purple", 0xA040FF);
		PRESETS.put("crimson", 0xDC143C);
		PRESETS.put("emerald", 0x30D070);
		PRESETS.put("cyan", 0x20E0FF);
		PRESETS.put("gold", 0xFFC020);
		PRESETS.put("haki", 0xC0102A);
		PRESETS.put("void", 0x8A2BE2);
		PRESETS.put("flame", 0xFF7A10);
	}
	public static final String[] STYLES = {"arc", "cross", "thrust"};

	public boolean enabled = true;
	public int color = 0xA040FF;
	public int coreColor = 0xE8CCFF;
	public boolean particles = true;
	public String style = "arc";
	public String swingSound = "pack";
	public String skin = "default_spear";
	public String customSkin = "my_skin";
	public boolean aura = true;
	public boolean rainbow = false;
	public int version = 0;
	public String lungeSound = "pack";
	public String voidSound = "pack";
	public float volume = 1.0F;
	public float pitch = 1.0F;

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("mangoslash.json");

	public static Config load() {
		try {
			if (Files.exists(FILE)) {
				Config c = GSON.fromJson(Files.readString(FILE), Config.class);
				if (c != null) {
					return c.fix();
				}
			}
		} catch (IOException | RuntimeException e) {
			System.err.println("[mangoslash] Could not read config: " + e);
		}
		return new Config();
	}

	private Config fix() {
		if (style == null) style = "arc";
		if (version < 3) {
			swingSound = "pack";
			version = 3;
		}
		if (swingSound == null) swingSound = "pack";
		if (skin == null) skin = "default_spear";
		if (customSkin == null || !customSkin.matches("[a-z0-9_]+")) customSkin = "my_skin";
		if (lungeSound == null) lungeSound = "pack";
		if (voidSound == null) voidSound = "pack";
		volume = Math.max(0.0F, Math.min(1.0F, volume));
		pitch = Math.max(0.5F, Math.min(2.0F, pitch));
		return this;
	}

	public void save() {
		try {
			Files.writeString(FILE, GSON.toJson(this));
		} catch (IOException e) {
			System.err.println("[mangoslash] Could not save config: " + e);
		}
	}

	private static int lighten(int rgb) {
		int r = (((rgb >> 16) & 255) + 510) / 3;
		int g = (((rgb >> 8) & 255) + 510) / 3;
		int b = ((rgb & 255) + 510) / 3;
		return (r << 16) | (g << 8) | b;
	}

	/** Accepts a preset name or RRGGBB (with or without #). */
	public boolean setColor(String text) {
		if (text.equalsIgnoreCase("rgb")) {
			rainbow = true;
			save();
			return true;
		}
		Integer preset = PRESETS.get(text.toLowerCase());
		if (preset != null) {
			color = preset;
		} else {
			String hex = text.startsWith("#") ? text.substring(1) : text;
			if (!hex.matches("[0-9a-fA-F]{6}")) return false;
			color = Integer.parseInt(hex, 16);
		}
		rainbow = false;
		coreColor = switch (text.toLowerCase()) {
			case "haki", "void" -> 0x14000A;
			case "flame" -> 0xFFE860;
			default -> lighten(color);
		};
		save();
		return true;
	}
}
