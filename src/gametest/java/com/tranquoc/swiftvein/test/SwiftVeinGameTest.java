package com.tranquoc.swiftvein.test;

import com.tranquoc.swiftvein.VeinMiner;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;

public class SwiftVeinGameTest {

    @GameTest
    public void veinFollowsOreGroupOnly(GameTestHelper helper) {
        helper.setBlock(1, 1, 1, Blocks.IRON_ORE);
        helper.setBlock(2, 1, 1, Blocks.IRON_ORE);
        helper.setBlock(3, 2, 2, Blocks.DEEPSLATE_IRON_ORE); // chéo vẫn nối
        helper.setBlock(1, 2, 1, Blocks.COAL_ORE);           // quặng khác: không lấy
        helper.setBlock(5, 1, 1, Blocks.IRON_ORE);           // không nối: không lấy
        BlockPos origin = helper.absolutePos(new BlockPos(1, 1, 1));
        List<BlockPos> vein = VeinMiner.findVein(helper.getLevel(), origin, Blocks.IRON_ORE.defaultBlockState(), 63);
        helper.assertTrue(vein.size() == 2, "Iron + diagonal Deepslate Iron, got " + vein.size());
        helper.assertTrue(VeinMiner.isOre(Blocks.DIAMOND_ORE.defaultBlockState()), "Diamond Ore is an ore");
        helper.assertTrue(!VeinMiner.isOre(Blocks.STONE.defaultBlockState()), "Stone is not");
        helper.succeed();
    }

    @GameTest
    public void veinRespectsLimit(GameTestHelper helper) {
        for (int x = 0; x < 6; x++) {
            for (int z = 0; z < 6; z++) {
                helper.setBlock(x, 1, z, Blocks.COAL_ORE);
            }
        }
        BlockPos origin = helper.absolutePos(new BlockPos(0, 1, 0));
        List<BlockPos> vein = VeinMiner.findVein(helper.getLevel(), origin, Blocks.COAL_ORE.defaultBlockState(), 10);
        helper.assertTrue(vein.size() == 10, "Stops at the limit, got " + vein.size());
        helper.succeed();
    }

	// Mạch 125 Quặng than: phá một lượt, đủ than và kinh nghiệm, nhưng chỉ thêm vài thực thể.
	@GameTest
	public void bigVeinDropsFewEntities(GameTestHelper helper) {
		var level = helper.getLevel();
		BlockPos base = helper.absolutePos(new BlockPos(1, 1, 1));
		for (BlockPos pos : BlockPos.betweenClosed(base, base.offset(4, 4, 4))) {
			level.setBlockAndUpdate(pos, Blocks.COAL_ORE.defaultBlockState());
		}
		var player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
		player.setPos(base.getX() + 0.5, base.getY(), base.getZ() - 1.5);
		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE));
		player.setShiftKeyDown(true);
		com.tranquoc.swiftvein.SwiftVeinConfig.get().inCreative = true; // người chơi giả của game luôn báo là Sáng tạo
		long start = System.nanoTime();
		player.gameMode.destroyBlock(base);
		double ms = (System.nanoTime() - start) / 1.0E6;
		var area = new net.minecraft.world.phys.AABB(base).inflate(8.0);
		var items = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, area);
		var orbs = level.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, area);
		int coal = items.stream().mapToInt(e -> e.getItem().getCount()).sum();
		System.out.println("[swiftvein-bench] 125 blocks: " + ms + " ms, items " + items.size() + ", orbs " + orbs.size() + ", coal " + coal);
		helper.assertTrue(level.getBlockState(base.offset(4, 4, 4)).isAir(), "Whole vein broken");
		helper.assertTrue(coal == 125, "All 125 coal, got " + coal);
		helper.assertTrue(!orbs.isEmpty(), "Experience is kept");
		helper.assertTrue(items.size() <= 4 && orbs.size() <= 12, "Few entities: " + items.size() + " items, " + orbs.size() + " orbs");
		helper.assertTrue(player.getMainHandItem().getDamageValue() == 125, "Tool wears per block");
		helper.succeed();
	}
}
