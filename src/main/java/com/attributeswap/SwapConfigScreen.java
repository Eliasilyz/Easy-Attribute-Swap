package com.attributeswap;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

/** Layar pengaturan sederhana (tombol siklik). Buka dengan keybind (default H). */
public class SwapConfigScreen extends Screen {
	public SwapConfigScreen() {
		super(Component.literal("Easy Attribute Swap"));
	}

	@Override
	protected void init() {
		SwapConfig cfg = SwapConfig.get();

		int colW = 150;
		int gap = 10;
		int left = this.width / 2 - colW - gap / 2;
		int right = this.width / 2 + gap / 2;
		int row = 22;
		int y = this.height / 2 - 4 * row;

		int titleWidth = this.font.width(this.title);
		StringWidget title = new StringWidget(this.width / 2 - titleWidth / 2, y - 22, titleWidth, 12, this.title, this.font);
		this.addRenderableWidget(title);

		// 1
		cycle(left, y, colW,
				() -> label("Auto Swap", onOff(cfg.enabled)),
				() -> cfg.enabled = !cfg.enabled);
		cycle(right, y, colW,
				() -> label("Trigger", triggerName(cfg)),
				() -> {
					if (cfg.leftClick && !cfg.rightClick) {
						cfg.leftClick = false;
						cfg.rightClick = true;
					} else if (!cfg.leftClick && cfg.rightClick) {
						cfg.leftClick = true;
					} else {
						cfg.leftClick = true;
						cfg.rightClick = false;
					}
				});

		// 2
		y += row;
		cycle(left, y, colW,
				() -> label("Main slot", String.valueOf(cfg.mainSlot)),
				() -> cfg.mainSlot = cfg.mainSlot % 9 + 1);
		cycle(right, y, colW,
				() -> label("Hanya dari main slot", onOff(cfg.onlyFromMainSlot)),
				() -> cfg.onlyFromMainSlot = !cfg.onlyFromMainSlot);

		// 3
		y += row;
		cycle(left, y, colW,
				() -> label("Swap slot (kiri)", String.valueOf(cfg.leftSwapSlot)),
				() -> cfg.leftSwapSlot = cfg.leftSwapSlot % 9 + 1);
		cycle(right, y, colW,
				() -> label("Swap slot (kanan)", String.valueOf(cfg.rightSwapSlot)),
				() -> cfg.rightSwapSlot = cfg.rightSwapSlot % 9 + 1);

		// 4
		y += row;
		cycle(left, y, colW,
				() -> label("Kiri: hanya ke entity", onOff(cfg.leftOnlyWhenTargetingEntity)),
				() -> cfg.leftOnlyWhenTargetingEntity = !cfg.leftOnlyWhenTargetingEntity);
		cycle(right, y, colW,
				() -> label("Kiri: hanya saat jatuh", onOff(cfg.leftOnlyWhileFalling)),
				() -> cfg.leftOnlyWhileFalling = !cfg.leftOnlyWhileFalling);

		// 5
		y += row;
		cycle(left, y, colW,
				() -> label("Visual hotbar", cfg.visualTicks + " tick"),
				() -> cfg.visualTicks = (cfg.visualTicks + 1) % 11);
		cycle(right, y, colW,
				() -> label("Server balik (kiri)", cfg.serverReturnDelay + " tick"),
				() -> cfg.serverReturnDelay = (cfg.serverReturnDelay + 1) % 6);

		// 6
		y += row;
		cycle(left, y, colW,
				() -> label("Kanan: tahan swap", onOff(cfg.rightHold)),
				() -> cfg.rightHold = !cfg.rightHold);
		cycle(right, y, colW,
				() -> label("Kanan: delay lepas", cfg.rightReleaseDelay + " tick"),
				() -> cfg.rightReleaseDelay = (cfg.rightReleaseDelay + 1) % 6);

		// 7
		y += row;
		cycle(left, y, colW,
				() -> label("Debug chat", onOff(cfg.debug)),
				() -> cfg.debug = !cfg.debug);
		this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose())
				.bounds(right, y, colW, 20)
				.build());
	}

	private void cycle(int x, int y, int w, Supplier<Component> label, Runnable onClick) {
		this.addRenderableWidget(Button.builder(label.get(), button -> {
			onClick.run();
			button.setMessage(label.get());
		}).bounds(x, y, w, 20).build());
	}

	private static Component label(String name, String value) {
		return Component.literal(name + ": " + value);
	}

	private static String onOff(boolean v) {
		return v ? "ON" : "OFF";
	}

	private static String triggerName(SwapConfig cfg) {
		if (cfg.leftClick && cfg.rightClick) return "Kiri + Kanan";
		if (cfg.rightClick) return "Klik Kanan";
		return "Klik Kiri";
	}

	@Override
	public void onClose() {
		SwapConfig.save();
		super.onClose();
	}
}
