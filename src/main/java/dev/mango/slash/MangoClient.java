package dev.mango.slash;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import org.lwjgl.sdl.SDLScancode;

public final class MangoClient implements ClientModInitializer {
	public static Config config;
	private static final TagKey<Item> SPEARS = TagKey.create(Registries.ITEM, Identifier.parse("minecraft:spears"));

	private boolean wasAttacking;
	private boolean wasCharging;
	private float lastStrength = 1.0F;
	private static boolean openMenu;
	private int chargeTicks;

	@Override
	public void onInitializeClient() {
		config = Config.load();
		Sounds.reload();
		Effects.register();

		KeyMapping menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.mangoslash.menu",
				InputConstants.Type.KEYBOARD, SDLScancode.SDL_SCANCODE_K, KeyMapping.Category.MISC));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (menuKey.consumeClick()) openMenu = true;
			if (openMenu) {
				openMenu = false;
				client.gui.setScreen(new MenuScreen());
			}
			tick(client);
		});
		registerCommands();
	}

	private void tick(Minecraft client) {
		LocalPlayer player = client.player;
		boolean attacking = client.options.keyAttack.isDown();
		boolean charging = false;
		if (player != null && client.level != null) {
			boolean spear = player.getMainHandItem().is(SPEARS);
			charging = player.isUsingItem() && player.getUseItem().is(SPEARS);
			boolean jab = spear && !charging && attacking && !wasAttacking && client.gui.screen() == null && lastStrength >= 0.99F;
			if (charging) {
				if (!wasCharging) {
					chargeTicks = 0;
					Sounds.play("pack", "mangoslash:charge_start");
				} else if (chargeTicks % 20 == 12) {
					Sounds.play("pack", "mangoslash:charge_loop");
				}
				chargeTicks++;
				Effects.setCharge(Math.min(1.0F, chargeTicks / 30.0F));
			} else if (wasCharging) {
				Effects.setCharge(0.0F);
				Sounds.stop("mangoslash:charge_loop");
				act(player, "mangoslash:release");
			}
			if (jab) {
				act(player, "mangoslash:swing");
				if (client.hitResult instanceof EntityHitResult) Sounds.play("pack", "mangoslash:hit");
			}
			lastStrength = player.getAttackStrengthScale(0.0F);
		} else {
			Effects.setCharge(0.0F);
		}
		wasAttacking = attacking;
		wasCharging = charging;
	}

	private static void act(LocalPlayer player, String sound) {
		Effects.spawn();
		Sounds.play(config.swingSound, sound);
		if (inVoid(player)) {
			Sounds.play(config.voidSound, "mangoslash:void");
		} else if (player.isFallFlying()) {
			Sounds.play(config.lungeSound, "mangoslash:elytra_lunge");
		}
	}

	private static boolean inVoid(LocalPlayer player) {
		Level level = Minecraft.getInstance().level;
		double y = player.getY();
		if (level.dimension() == Level.END) return y <= 40;
		if (level.dimension() == Level.NETHER) return y <= 0;
		return level.dimension() == Level.OVERWORLD && y <= -64;
	}

	private static void say(String text) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player != null) player.sendSystemMessage(Component.literal("[Mango] " + text));
	}

	private static void setSound(String kind, String choice) {
		if (!Sounds.options().contains(choice)) {
			say("Options: " + String.join(", ", Sounds.options()));
			return;
		}
		if (kind.equals("swing")) config.swingSound = choice;
		else if (kind.equals("lunge")) config.lungeSound = choice;
		else config.voidSound = choice;
		config.save();
		say(kind + " sound: " + choice);
	}

	private void registerCommands() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(
				ClientCommands.literal("mango")
						.executes(c -> {
							openMenu = true;
							return 1;
						})
						.then(ClientCommands.literal("toggle").executes(c -> {
							config.enabled = !config.enabled;
							config.save();
							say("Effect " + (config.enabled ? "ON" : "OFF"));
							return 1;
						}))
						.then(ClientCommands.literal("color").then(ClientCommands.argument("value", StringArgumentType.word()).executes(c -> {
							String value = StringArgumentType.getString(c, "value");
							say(config.setColor(value) ? "Color: " + value : "Use purple, crimson, emerald, cyan, gold, haki, void, flame, rgb, or RRGGBB");
							return 1;
						})))
						.then(ClientCommands.literal("style").then(ClientCommands.argument("name", StringArgumentType.word()).executes(c -> {
							String name = StringArgumentType.getString(c, "name");
							if (java.util.List.of(Config.STYLES).contains(name)) {
								config.style = name;
								config.save();
								say("Style: " + name);
							} else {
								say("Styles: arc, cross, thrust");
							}
							return 1;
						})))
						.then(ClientCommands.literal("aura").executes(c -> {
							config.aura = !config.aura;
							config.save();
							say("Haki aura " + (config.aura ? "ON" : "OFF"));
							return 1;
						}))
						.then(ClientCommands.literal("skin").then(ClientCommands.argument("name", StringArgumentType.greedyString()).executes(c -> {
							String name = StringArgumentType.getString(c, "name");
							if (name.startsWith("custom:") && name.substring(7).matches("[a-z0-9_]+")) config.customSkin = name.substring(7);
							say(Skins.options().contains(name) ? Skins.apply(name) : "Skins: " + String.join(", ", Skins.options()));
							return 1;
						})))
						.then(ClientCommands.literal("sound").then(ClientCommands.literal("test").executes(c -> {
							for (String event : Sounds.EVENTS) say(Sounds.test(event));
							return 1;
						}).then(ClientCommands.argument("name", StringArgumentType.word()).executes(c -> {
							say(Sounds.test(StringArgumentType.getString(c, "name")));
							return 1;
						}))))
						.then(ClientCommands.literal("swing").then(ClientCommands.argument("sound", StringArgumentType.greedyString()).executes(c -> {
							setSound("swing", StringArgumentType.getString(c, "sound"));
							return 1;
						})))
						.then(ClientCommands.literal("lunge").then(ClientCommands.argument("sound", StringArgumentType.greedyString()).executes(c -> {
							setSound("lunge", StringArgumentType.getString(c, "sound"));
							return 1;
						})))
						.then(ClientCommands.literal("void").then(ClientCommands.argument("sound", StringArgumentType.greedyString()).executes(c -> {
							setSound("void", StringArgumentType.getString(c, "sound"));
							return 1;
						})))
						.then(ClientCommands.literal("volume").then(ClientCommands.argument("v", FloatArgumentType.floatArg(0.0F, 1.0F)).executes(c -> {
							config.volume = FloatArgumentType.getFloat(c, "v");
							config.save();
							return 1;
						})))
						.then(ClientCommands.literal("pitch").then(ClientCommands.argument("p", FloatArgumentType.floatArg(0.5F, 2.0F)).executes(c -> {
							config.pitch = FloatArgumentType.getFloat(c, "p");
							config.save();
							return 1;
						})))
						.then(ClientCommands.literal("reload").executes(c -> {
							say(Sounds.reload() + " custom sound(s). Enable mangoslash_custom, then press F3+T.");
							return 1;
						}))));
	}
}
