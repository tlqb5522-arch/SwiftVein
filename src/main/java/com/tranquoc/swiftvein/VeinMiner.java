package com.tranquoc.swiftvein;

import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

// Phá cả mạch quặng trong một tick:
//   1. tìm các khối quặng nối liền (26 hướng, cả chéo) cùng loại với khối vừa đào: cùng khối,
//      hoặc cùng nhóm quặng (Quặng sắt và Quặng sắt đá sâu là một mạch);
//   2. phá từng khối bằng chính cách game phá khối cho người chơi (ServerPlayerGameMode.destroyBlock):
//      công cụ mòn từng khối, Gia tài / Mềm mại, đói, thống kê, vùng bảo vệ, mod khác chặn được — y như đào tay;
//   3. đồ rơi và kinh nghiệm của cả mạch gộp thành vài chồng dưới chân người chơi (VeinBatch), không sinh từng món.
// Tất cả xong trong cùng tick nên cả mạch biến mất một lượt, không có vết nứt / hoạt ảnh chạy trễ từng khối.
public final class VeinMiner {
	// Nhóm quặng theo thẻ chung của Fabric (c:ores/iron...), gồm cả quặng mod khác cùng loại.
	private static final List<TagKey<Block>> ORE_GROUPS = List.of(
			ConventionalBlockTags.COAL_ORES, ConventionalBlockTags.IRON_ORES, ConventionalBlockTags.COPPER_ORES,
			ConventionalBlockTags.GOLD_ORES, ConventionalBlockTags.REDSTONE_ORES, ConventionalBlockTags.LAPIS_ORES,
			ConventionalBlockTags.DIAMOND_ORES, ConventionalBlockTags.EMERALD_ORES, ConventionalBlockTags.QUARTZ_ORES,
			ConventionalBlockTags.NETHERITE_SCRAP_ORES);

	private static boolean busy; // khối do mạch phá cũng gọi lại sự kiện: bỏ qua

	private VeinMiner() {}

	public static void onBlockBroken(ServerLevel level, ServerPlayer player, BlockPos origin, BlockState state) {
		SwiftVeinConfig config = SwiftVeinConfig.get();
		if (busy || (config.requireSneak && !player.isShiftKeyDown()) || player.isSpectator()
				|| (player.isCreative() && !config.inCreative) || !isOre(state)
				|| !player.hasCorrectToolForDrops(state)) {
			return;
		}
		List<BlockPos> vein = findVein(level, origin, state, config.maxBlocks - 1);
		if (vein.isEmpty()) {
			return;
		}
		busy = true;
		try {
			// Đồ rơi, kinh nghiệm của cả mạch gộp sẵn rồi mới sinh ra dưới chân người chơi (VeinBatch).
			VeinBatch.run(level, player.position(), () -> breakAll(level, player, state, vein, config));
		} finally {
			busy = false;
		}
		if (config.gatherDrops) {
			gather(level, player, new AABB(origin).inflate(1.0)); // đồ của khối đầu tiên (game tự phá)
		}
	}

	private static void breakAll(ServerLevel level, ServerPlayer player, BlockState state, List<BlockPos> vein, SwiftVeinConfig config) {
		for (BlockPos pos : vein) {
			ItemStack tool = player.getMainHandItem();
			if (tool.isDamageableItem() && tool.getMaxDamage() - tool.getDamageValue() <= config.keepDurability) {
				break; // không làm gãy công cụ
			}
			BlockState current = level.getBlockState(pos);
			if (sameVein(state, current) && player.hasCorrectToolForDrops(current)) {
				player.gameMode.destroyBlock(pos);
			}
		}
	}

	public static boolean isOre(BlockState state) {
		return state.is(ConventionalBlockTags.ORES);
	}

	public static boolean sameVein(BlockState origin, BlockState other) {
		if (other.getBlock() == origin.getBlock()) {
			return true;
		}
		for (TagKey<Block> group : ORE_GROUPS) {
			if (origin.is(group) && other.is(group)) {
				return true;
			}
		}
		return false;
	}

	// Tìm theo chiều rộng từ khối gốc (đã vỡ nên dò quanh nó), gần trước xa sau.
	public static List<BlockPos> findVein(ServerLevel level, BlockPos origin, BlockState originState, int limit) {
		List<BlockPos> found = new ArrayList<>();
		LongOpenHashSet seen = new LongOpenHashSet();
		LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
		seen.add(origin.asLong());
		queue.enqueue(origin.asLong());
		BlockPos.MutableBlockPos next = new BlockPos.MutableBlockPos();
		while (!queue.isEmpty() && found.size() < limit) {
			BlockPos at = BlockPos.of(queue.dequeueLong());
			for (int dx = -1; dx <= 1 && found.size() < limit; dx++) {
				for (int dy = -1; dy <= 1 && found.size() < limit; dy++) {
					for (int dz = -1; dz <= 1 && found.size() < limit; dz++) {
						next.set(at.getX() + dx, at.getY() + dy, at.getZ() + dz);
						long key = next.asLong();
						if (!seen.add(key) || !level.isLoaded(next)) {
							continue;
						}
						if (sameVein(originState, level.getBlockState(next))) {
							found.add(next.immutable());
							queue.enqueue(key);
						}
					}
				}
			}
		}
		return found;
	}

	// Đồ và kinh nghiệm vừa rơi trong tick này (chưa tick lần nào) quanh mạch: dồn về chân, nhặt được ngay.
	private static void gather(ServerLevel level, ServerPlayer player, AABB area) {
		Vec3 feet = player.position();
		for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, area, e -> e.tickCount == 0)) {
			item.setPos(feet.x, feet.y, feet.z);
			item.setDeltaMovement(Vec3.ZERO);
			item.setNoPickUpDelay();
		}
		for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, area, e -> e.tickCount == 0)) {
			orb.setPos(feet.x, feet.y, feet.z);
			orb.setDeltaMovement(Vec3.ZERO);
		}
	}
}
