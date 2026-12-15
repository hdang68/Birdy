package birdy.util;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.GoatEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.List;

public class AnimalComfortHelper {

    /**
     * Cập nhật điểm Comfort Score cho thực thể động vật theo chu kỳ (5–10 giây).
     *
     * @param animal Con vật cần kiểm tra
     * @param comfortData Interface chứa điểm Comfort
     * @param lastPos Vị trí ở chu kỳ kiểm tra trước đó
     * @return Vị trí hiện tại để lưu làm mốc cho chu kỳ tiếp theo
     */
    public static BlockPos updateComfort(AnimalEntity animal, IComfortableAnimal comfortData, BlockPos lastPos) {
        World world = animal.getWorld();
        BlockPos currentPos = animal.getBlockPos();

        // 1. Quãng đường di chuyển thực tế (so sánh với vị trí đợt trước)
        double distSq = lastPos != null ? lastPos.getSquaredDistance(currentPos) : 100.0;
        boolean hasMoved = distSq >= 2.25; // di chuyển được >= 1.5 block
        boolean barelyMoved = distSq < 0.64; // di chuyển < 0.8 block (gần như đứng im một chỗ)

        // 2. Kiểm tra ô 1x1 (bị nhốt xung quanh bởi 4 hướng tường/hàng rào vững chắc)
        boolean isTrappedIn1x1 = isEnclosedIn1x1(world, currentPos);

        // 3. Mật độ cá thể cùng loài xung quanh (bán kính 5 block)
        Box densityBox = new Box(currentPos).expand(5.0, 3.0, 5.0);
        List<? extends AnimalEntity> nearbySameSpecies = world.getEntitiesByClass(
                animal.getClass(),
                densityBox,
                e -> e != animal && e.isAlive()
        );
        int sameSpeciesCount = nearbySameSpecies.size();

        // 4. Quét môi trường xung quanh (bán kính 5 block, độ cao từ chân -1 đến +2)
        int airBlocks = 0;
        int naturalGrassBlocks = 0;

        int r = 5;
        BlockPos.Mutable mutable = new BlockPos.Mutable();
        for (int dx = -r; dx <= r; dx += 2) {
            for (int dz = -r; dz <= r; dz += 2) {
                for (int dy = -1; dy <= 2; dy++) {
                    mutable.set(currentPos.getX() + dx, currentPos.getY() + dy, currentPos.getZ() + dz);
                    BlockState state = world.getBlockState(mutable);

                    if (state.isAir()) {
                        airBlocks++;
                    } else if (state.isOf(Blocks.GRASS_BLOCK)
                            || state.isIn(BlockTags.DIRT)
                            || state.isOf(Blocks.SHORT_GRASS)
                            || state.isOf(Blocks.TALL_GRASS)
                            || state.isOf(Blocks.FERN)
                            || state.isOf(Blocks.MOSS_BLOCK)
                            || state.getFluidState().isIn(FluidTags.WATER)) {
                        naturalGrassBlocks++;
                    }
                }
            }
        }

        // 5. Tính toán biến thiên điểm Comfort (delta)
        int delta = 0;

        // Động vật ăn cỏ (bò, cừu, dê): cần ăn cỏ để duy trì điểm vui vẻ
        boolean isRuminant = (animal instanceof CowEntity || animal instanceof SheepEntity || animal instanceof GoatEntity);
        if (isRuminant) {
            int ticksWithoutGrass = comfortData.getTicksSinceLastGrass();
            if (ticksWithoutGrass > 4800) {
                // Hơn 4 phút không được ăn cỏ -> tụt mạnh
                delta -= 8;
            } else if (ticksWithoutGrass > 2400) {
                // Hơn 2 phút không được ăn cỏ -> tụt
                delta -= 5;
            } else if (ticksWithoutGrass < 1200) {
                // Vừa được ăn cỏ gần đây (< 1 phút) -> thưởng điểm thoải mái
                delta += 3;
            }
        }

        // Điểm cộng (Thoải mái):
        if (hasMoved) {
            delta += 4; // Di chuyển tự do
        }
        if (sameSpeciesCount <= 4) {
            delta += 3; // Mật độ vừa phải, không quá 4 con cùng loài quanh 5 block
        }
        if (naturalGrassBlocks >= 5) {
            delta += 3; // Môi trường tự nhiên có cỏ/đất/nước
        }
        if (airBlocks >= 20) {
            delta += 2; // Không gian thoáng đãng, nhiều không khí
        }

        // Điểm trừ (Khó chịu/Ức chế):
        if (isTrappedIn1x1) {
            delta -= 12; // Bị giam trong ô 1x1 chật hẹp
        } else if (barelyMoved) {
            delta -= 5; // Hầu như không nhúc nhích được
        }

        if (sameSpeciesCount > 4) {
            // Chen chúc: trên 4 con bị trừ điểm theo cấp độ
            int excess = sameSpeciesCount - 4;
            delta -= Math.min(6 + excess * 2, 16);
        }

        if (naturalGrassBlocks == 0) {
            delta -= 3; // Đứng trên sàn đá/gỗ/sắt công nghiệp, thiếu thiên nhiên
        }
        if (airBlocks < 8) {
            delta -= 4; // Ngột ngạt, bí bách
        }

        int currentScore = comfortData.getComfortScore();
        int newScore = Math.max(0, Math.min(100, currentScore + delta));
        comfortData.setComfortScore(newScore);

        return currentPos;
    }

    private static boolean isEnclosedIn1x1(World world, BlockPos pos) {
        int blockedDirections = 0;
        BlockPos.Mutable mutable = new BlockPos.Mutable();

        for (Direction dir : Direction.Type.HORIZONTAL) {
            mutable.set(pos).move(dir);
            BlockState footLevel = world.getBlockState(mutable);
            BlockState headLevel = world.getBlockState(mutable.up());

            boolean footBlocked = isBlockingBlock(world, mutable, footLevel);
            boolean headBlocked = isBlockingBlock(world, mutable.up(), headLevel);

            if (footBlocked || headBlocked) {
                blockedDirections++;
            }
        }
        return blockedDirections >= 4;
    }

    private static boolean isBlockingBlock(World world, BlockPos pos, BlockState state) {
        return state.isSolidBlock(world, pos)
                || state.isIn(BlockTags.FENCES)
                || state.isIn(BlockTags.WALLS)
                || state.isIn(BlockTags.FENCE_GATES)
                || !state.getCollisionShape(world, pos).isEmpty();
    }
}
