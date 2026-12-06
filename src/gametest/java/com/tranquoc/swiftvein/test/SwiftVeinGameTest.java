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
}
