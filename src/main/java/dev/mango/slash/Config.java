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
	}
	public static final String[] STYLES = {"arc", "cross", "thrust"};

	public boolean enabled = true;
	public int color = 0xA040FF;
	public String style = "arc";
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

	/** Accepts a preset name or RRGGBB (with or without #). */
	public boolean setColor(String text) {
		Integer preset = PRESETS.get(text.toLowerCase());
		if (preset != null) {
			color = preset;
		} else {
			String hex = text.startsWith("#") ? text.substring(1) : text;
			if (!hex.matches("[0-9a-fA-F]{6}")) return false;
			color = Integer.parseInt(hex, 16);
		}
		save();
		return true;
	}
}
