package com.attributeswap;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.phys.EntityHitResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Easy / Auto Attribute Swap.
 *
 * Saat klik baru terdeteksi di awal tick:
 *  1. slot di CLIENT diganti ke slot swap  -> hotbar terlihat berganti dan game (client) memakai item itu
 *     (penting untuk lunge/jab spear, yang diputuskan client berdasarkan item di tangan);
 *  2. paket "pilih slot swap" dikirim ke server  -> server memproses aksi dengan item swap.
 *
 * Klik kiri  : "ghost swap". Di akhir tick yang sama server dikembalikan ke slot asli lewat paket
 *              (cooldown serangan tidak reset), sementara hotbar di client tetap menampilkan slot swap
 *              selama [visualTicks] tick lalu balik.
 * Klik kanan : (mode hold) swap bertahan selama tombol kanan ditahan, balik saat dilepas.
 */
public class AttributeSwapClient implements ClientModInitializer {
	public static final String MOD_ID = "attributeswap";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static KeyMapping toggleKey;
	private static KeyMapping configKey;

	private static boolean prevAttackDown = false;
	private static boolean prevUseDown = false;
	private static double prevY = 0;

	// --- state sesi swap ---
	private static boolean sessionActive = false;
	private static boolean holdUse = false;
	private static boolean ghostPending = false;
	private static int realSlot = -1;   // slot asli (0-8)
	private static int shownSlot = -1;  // slot swap yang sedang ditampilkan di client (0-8)
	private static int ghostDelay = 0;
	private static int clientHold = 0;

	@Override
	public void onInitializeClient() {
		SwapConfig.load();

		KeyMapping.Category category = KeyMapping.Category.register(
				Identifier.fromNamespaceAndPath(MOD_ID, "main"));

		toggleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.attributeswap.toggle", InputConstants.Type.KEYBOARD, InputConstants.KEY_G, category));
		configKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.attributeswap.config", InputConstants.Type.KEYBOARD, InputConstants.KEY_H, category));

		ClientTickEvents.START_CLIENT_TICK.register(AttributeSwapClient::onStartTick);
		ClientTickEvents.END_CLIENT_TICK.register(AttributeSwapClient::onEndTick);
	}

	private static void resetSession() {
		sessionActive = false;
		holdUse = false;
		ghostPending = false;
		realSlot = -1;
		shownSlot = -1;
		ghostDelay = 0;
		clientHold = 0;
	}

	private static void sendSlot(Minecraft client, int slot) {
		ClientPacketListener connection = client.getConnection();
		if (connection != null) {
			connection.send(new ServerboundSetCarriedItemPacket(slot));
		}
	}

	private static void onStartTick(Minecraft client) {
		boolean attackDown = client.options.keyAttack.isDown();
		boolean useDown = client.options.keyUse.isDown();
		boolean attackPressed = attackDown && !prevAttackDown;
		boolean usePressed = useDown && !prevUseDown;
		prevAttackDown = attackDown;
		prevUseDown = useDown;

		LocalPlayer player = client.player;
		if (player == null) {
			resetSession();
			return;
		}

		double y = player.getY();
		boolean falling = !player.onGround() && y < prevY - 0.001;
		prevY = y;

		SwapConfig cfg = SwapConfig.get();
		if (!cfg.enabled) return;
		if (holdUse) return; // klik kanan sedang ditahan

		boolean left = attackPressed && cfg.leftClick;
		boolean right = usePressed && cfg.rightClick;
		if (!left && !right) return;
		if (player.isUsingItem()) return; // jangan batalkan makan / blok shield

		Inventory inventory = player.getInventory();
		int selected = inventory.getSelectedSlot();
		// Kalau sesi ghost masih menampilkan slot swap, "slot asli" adalah realSlot.
		int current = (sessionActive && selected == shownSlot) ? realSlot : selected;

		int main = cfg.mainSlot - 1;
		int target = (left ? cfg.leftSwapSlot : cfg.rightSwapSlot) - 1;
		if (target == current) return;
		if (cfg.onlyFromMainSlot && current != main) return;

		if (left) {
			if (cfg.leftOnlyWhenTargetingEntity && !(client.hitResult instanceof EntityHitResult)) return;
			if (cfg.leftOnlyWhileFalling && !falling) return;
		}

		if (client.getConnection() == null) return;

		if (!sessionActive) {
			realSlot = current;
		}
		shownSlot = target;
		sessionActive = true;

		// 1) client: ganti slot (visual + dipakai logika client)
		inventory.setSelectedSlot(target);
		// 2) server: pilih slot swap sebelum aksi klik dikirim
		sendSlot(client, target);

		if (right && !left && cfg.rightHold) {
			holdUse = true;
			ghostPending = false;
			clientHold = cfg.rightReleaseDelay;
		} else {
			ghostPending = true;
			ghostDelay = cfg.serverReturnDelay;
			clientHold = cfg.visualTicks;
		}

		if (cfg.debug) {
			player.sendSystemMessage(Component.literal(
					"[Attribute Swap] " + (left ? "klik kiri" : "klik kanan")
							+ ": slot " + (realSlot + 1) + " -> " + (target + 1)));
		}
	}

	private static void onEndTick(Minecraft client) {
		LocalPlayer player = client.player;
		if (player == null) {
			resetSession();
			return;
		}

		if (sessionActive) {
			SwapConfig cfg = SwapConfig.get();
			Inventory inventory = player.getInventory();
			int selected = inventory.getSelectedSlot();

			if (selected != shownSlot) {
				// Pemain pindah slot sendiri: sinkronkan server ke slot pilihan pemain.
				sendSlot(client, selected);
				resetSession();
			} else {
				if (holdUse && !client.options.keyUse.isDown()) {
					holdUse = false;
					clientHold = cfg.rightReleaseDelay;
				}

				if (!holdUse) {
					if (ghostPending) {
						if (ghostDelay <= 0) {
							// Ghost: server balik ke slot asli di tick yang sama.
							sendSlot(client, realSlot);
							ghostPending = false;
						} else {
							ghostDelay--;
						}
					}

					if (!ghostPending) {
						if (clientHold <= 0) {
							inventory.setSelectedSlot(realSlot);
							sendSlot(client, realSlot);
							resetSession();
						} else {
							clientHold--;
						}
					}
				}
			}
		}

		while (toggleKey.consumeClick()) {
			SwapConfig cfg = SwapConfig.get();
			cfg.enabled = !cfg.enabled;
			SwapConfig.save();
			player.sendSystemMessage(Component.literal(
					"[Attribute Swap] " + (cfg.enabled ? "ON" : "OFF")));
		}

		while (configKey.consumeClick()) {
			client.gui.setScreen(new SwapConfigScreen());
		}
	}
}
