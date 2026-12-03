package com.attributeswap;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/** Config disimpan di .minecraft/config/attributeswap.json */
public final class SwapConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("attributeswap.json");
	private static SwapConfig instance = new SwapConfig();

	public boolean enabled = true;

	/** Slot (1-9) tempat kamu biasa memegang item; atributnya yang dipinjam. */
	public int mainSlot = 1;
	/** Slot tujuan swap saat KLIK KIRI (mis. mace / spear). */
	public int leftSwapSlot = 2;
	/** Slot tujuan swap saat KLIK KANAN. */
	public int rightSwapSlot = 3;

	public boolean leftClick = true;
	public boolean rightClick = false;

	/** Klik kiri hanya swap kalau crosshair di entity. (Matikan untuk lunge/reach spear.) */
	public boolean leftOnlyWhenTargetingEntity = false;
	/** Klik kiri hanya swap kalau sedang di udara dan jatuh (untuk smash mace). */
	public boolean leftOnlyWhileFalling = false;
	/** Hanya swap kalau sedang memegang mainSlot. */
	public boolean onlyFromMainSlot = true;

	/** Berapa tick server tetap di slot swap sebelum "ghost" balik (0 = tick yang sama, disarankan). */
	public int serverReturnDelay = 0;
	/** Berapa tick hotbar di client tetap menampilkan slot swap (visual). 0 = tidak kelihatan. */
	public int visualTicks = 3;

	/** Klik kanan: tahan swap selama tombol ditahan (untuk spear charge, bow, makan, dll). */
	public boolean rightHold = true;
	/** Jeda tick setelah tombol kanan dilepas sebelum balik. */
	public int rightReleaseDelay = 0;

	public boolean debug = false;

	public static SwapConfig get() {
		return instance;
	}

	public static void load() {
		if (Files.exists(PATH)) {
			try (Reader reader = Files.newBufferedReader(PATH)) {
				SwapConfig loaded = GSON.fromJson(reader, SwapConfig.class);
				if (loaded != null) {
					instance = loaded;
				}
			} catch (Exception e) {
				AttributeSwapClient.LOGGER.error("Gagal membaca config, pakai default", e);
			}
		}
		instance.sanitize();
		save();
	}

	public static void save() {
		instance.sanitize();
		try (Writer writer = Files.newBufferedWriter(PATH)) {
			GSON.toJson(instance, writer);
		} catch (Exception e) {
			AttributeSwapClient.LOGGER.error("Gagal menyimpan config", e);
		}
	}

	private void sanitize() {
		mainSlot = clamp(mainSlot, 1, 9);
		leftSwapSlot = clamp(leftSwapSlot, 1, 9);
		rightSwapSlot = clamp(rightSwapSlot, 1, 9);
		serverReturnDelay = clamp(serverReturnDelay, 0, 20);
		visualTicks = clamp(visualTicks, 0, 20);
		rightReleaseDelay = clamp(rightReleaseDelay, 0, 20);
	}

	private static int clamp(int v, int min, int max) {
		return Math.max(min, Math.min(max, v));
	}
}
