package dev.mango.slash;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class MenuScreen extends Screen {
	public MenuScreen() {
		super(Component.literal("Mango Slash"));
	}

	@Override
	protected void init() {
		Config config = MangoClient.config;
		int left = width / 2 - 155;
		int right = width / 2 + 5;
		int y = Math.max(10, height / 2 - 100);

		button(left, y, 150, "Effect: " + (config.enabled ? "ON" : "OFF"), b -> {
			config.enabled = !config.enabled;
			b.setMessage(Component.literal("Effect: " + (config.enabled ? "ON" : "OFF")));
		});
		button(right, y, 150, "Style: " + config.style, b -> {
			config.style = next(List.of(Config.STYLES), config.style);
			b.setMessage(Component.literal("Style: " + config.style));
		});

		int x = left;
		for (String name : Config.PRESETS.keySet()) {
			button(x, y + 24, 62, name, b -> config.setColor(name));
			x += 62;
		}

		EditBox hex = new EditBox(font, left, y + 48, 150, 20, Component.literal("Hex color"));
		hex.setMaxLength(7);
		hex.setValue(String.format("#%06X", config.color));
		addRenderableWidget(hex);
		button(right, y + 48, 150, "Apply hex", b -> {
			boolean ok = config.setColor(hex.getValue());
			b.setMessage(Component.literal(ok ? "Applied" : "Invalid: use #RRGGBB"));
		});

		button(left, y + 72, 150, "Lunge: " + config.lungeSound, b -> {
			config.lungeSound = next(Sounds.options(), config.lungeSound);
			b.setMessage(Component.literal("Lunge: " + config.lungeSound));
		});
		button(right, y + 72, 150, "Void: " + config.voidSound, b -> {
			config.voidSound = next(Sounds.options(), config.voidSound);
			b.setMessage(Component.literal("Void: " + config.voidSound));
		});

		addRenderableWidget(new Slider(left, y + 96, "Volume", 0.0F, 1.0F, config.volume, v -> config.volume = v));
		addRenderableWidget(new Slider(right, y + 96, "Pitch", 0.5F, 2.0F, config.pitch, v -> config.pitch = v));

		button(left, y + 120, 150, "Test lunge sound", b -> Sounds.play(config.lungeSound, "mango:spear.elytra_lunge"));
		button(right, y + 120, 150, "Test void sound", b -> Sounds.play(config.voidSound, "mango:spear.void"));
		button(left, y + 144, 150, "Reload custom sounds", b ->
				b.setMessage(Component.literal(Sounds.reload() + " loaded, press F3+T")));
		button(right, y + 144, 150, "Done", b -> onClose());
	}

	private void button(int x, int y, int w, String text, Consumer<Button> action) {
		addRenderableWidget(Button.builder(Component.literal(text), action::accept).bounds(x, y, w, 20).build());
	}

	private static String next(List<String> list, String current) {
		return list.get((list.indexOf(current) + 1) % list.size());
	}

	@Override
	public void onClose() {
		MangoClient.config.save();
		minecraft.gui.setScreen(null);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private static final class Slider extends AbstractSliderButton {
		private final String label;
		private final float min;
		private final float max;
		private final Consumer<Float> setter;

		Slider(int x, int y, String label, float min, float max, float start, Consumer<Float> setter) {
			super(x, y, 150, 20, Component.empty(), (start - min) / (max - min));
			this.label = label;
			this.min = min;
			this.max = max;
			this.setter = setter;
			updateMessage();
		}

		private float current() {
			return (float) (min + value * (max - min));
		}

		@Override
		protected void updateMessage() {
			setMessage(Component.literal(label + ": " + String.format("%.2f", current())));
		}

		@Override
		protected void applyValue() {
			setter.accept(current());
		}
	}
}
