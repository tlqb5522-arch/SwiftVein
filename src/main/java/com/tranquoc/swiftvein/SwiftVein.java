package com.tranquoc.swiftvein;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// Swift Vein: ngồi xổm khi đào một khối quặng thì phá luôn cả mạch quặng nối liền, ngay trong cùng tick.
// Chạy hoàn toàn trên server (chơi đơn, LAN, server riêng; máy chơi không bắt buộc cài).
public class SwiftVein implements ModInitializer {
	public static final String MOD_ID = "swiftvein";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		SwiftVeinConfig.load();
		ServerLifecycleEvents.SERVER_STARTING.register(server -> SwiftVeinConfig.load()); // vào lại thế giới là đọc lại cấu hình
		// Khối đầu tiên người chơi tự đào xong (game đã xử lý: đồ rơi, mòn công cụ...) thì phá phần còn lại của mạch.
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
				VeinMiner.onBlockBroken(serverLevel, serverPlayer, pos, state);
			}
		});
	}
}
