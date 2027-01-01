package com.tranquoc.swiftvein;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

// Phá cả trăm khối trong một tick mà không giật: đồ rơi và kinh nghiệm được gộp TRƯỚC khi sinh ra, nên một mạch to chỉ
// thêm vài thực thể thay vì hàng trăm (máy chủ khỏi xử lý, máy chơi khỏi vẽ); hiệu ứng vỡ khối chỉ gửi vài cái đầu.
// Mod khác (Soulfellow) dùng chung: VeinBatch.run(level, chỗ gom đồ, việc phá khối).
public final class VeinBatch {
	private static @Nullable VeinBatch active;

	private final ServerLevel level;
	private final List<ItemStack> drops = new ArrayList<>();
	private int experience;
	private int effects;

	private VeinBatch(ServerLevel level) {
		this.level = level;
	}

	public static void run(ServerLevel level, Vec3 feet, Runnable work) {
		if (active != null || !level.getServer().isSameThread()) {
			work.run(); // lồng nhau: lượt ngoài lo
			return;
		}
		VeinBatch batch = new VeinBatch(level);
		active = batch;
		try {
			work.run();
		} finally {
			active = null; // kể cả khi có lỗi: phần đã phá vẫn trả đủ đồ
			batch.release(feet);
		}
	}

	private void release(Vec3 feet) {
		for (ItemStack stack : drops) {
			ItemEntity item = new ItemEntity(level, feet.x, feet.y, feet.z, stack, 0.0, 0.0, 0.0);
			item.setNoPickUpDelay();
			level.addFreshEntity(item);
		}
		if (experience > 0) {
			ExperienceOrb.award(level, feet, experience);
		}
	}

	// Mixin gọi: thực thể sắp được thêm vào thế giới. Trả về true nếu đã gộp (không thêm nữa).
	public static boolean absorb(ServerLevel level, Entity entity) {
		VeinBatch batch = active;
		if (batch == null || batch.level != level || !SwiftVeinConfig.get().gatherDrops) {
			return false;
		}
		if (entity.getClass() == ItemEntity.class) {
			batch.add(((ItemEntity) entity).getItem().copy());
			return true;
		}
		if (entity.getClass() == ExperienceOrb.class) {
			batch.experience += ((ExperienceOrb) entity).getValue();
			return true;
		}
		return false;
	}

	private void add(ItemStack stack) {
		if (stack.isStackable()) {
			for (ItemStack have : drops) {
				int room = have.getMaxStackSize() - have.getCount();
				if (room > 0 && ItemStack.isSameItemSameComponents(have, stack)) {
					int moved = Math.min(room, stack.getCount());
					have.grow(moved);
					stack.shrink(moved);
					if (stack.isEmpty()) {
						return;
					}
				}
			}
		}
		if (!stack.isEmpty()) {
			drops.add(stack);
		}
	}

	// Mixin gọi: hạt + tiếng vỡ khối (mã 2001, hoặc 2014 nếu chỉ có hạt). Trả về true nếu đã đủ, khỏi gửi.
	public static boolean muteBreakEffect(ServerLevel level) {
		VeinBatch batch = active;
		return batch != null && batch.level == level && batch.effects++ >= SwiftVeinConfig.get().breakEffects;
	}
}
