package com.tranquoc.swiftvein;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

// config/swiftvein.json — sửa xong vào lại thế giới (hoặc khởi động lại server) là có tác dụng.
public class SwiftVeinConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static SwiftVeinConfig instance = new SwiftVeinConfig();

	// Số khối tối đa mỗi lần (tính cả khối đầu tiên).
	public int maxBlocks = 64;
	// Phải ngồi xổm mới phá cả mạch.
	public boolean requireSneak = true;
	// Gom đồ rơi và kinh nghiệm về chân người chơi.
	public boolean gatherDrops = true;
	// Dừng khi công cụ chỉ còn chừng này độ bền (không làm gãy công cụ).
	public int keepDurability = 1;
	// Chế độ Sáng tạo cũng phá cả mạch.
	public boolean inCreative = false;

	public static SwiftVeinConfig get() {
		return instance;
	}

	public static void load() {
		Path file = FabricLoader.getInstance().getConfigDir().resolve("swiftvein.json");
		if (Files.exists(file)) {
			try (Reader reader = Files.newBufferedReader(file)) {
				SwiftVeinConfig read = GSON.fromJson(reader, SwiftVeinConfig.class);
				if (read != null) {
					instance = read;
				}
			} catch (IOException | RuntimeException e) {
				SwiftVein.LOGGER.warn("Could not read {}, using defaults", file, e);
			}
		}
		try (Writer writer = Files.newBufferedWriter(file)) {
			GSON.toJson(instance, writer); // ghi lại để có đủ mục mới
		} catch (IOException e) {
			SwiftVein.LOGGER.warn("Could not write {}", file, e);
		}
	}
}
