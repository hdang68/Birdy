package birdy.util;

import birdy.entity.client.bird.BirdEntity;
import birdy.entity.client.bird.eagle.EagleEntity;
import birdy.entity.client.bird.vulture.VultureEntity;
import birdy.entity.client.landmob.chicken.ChickEntity;
import birdy.entity.client.landmob.chicken.HenEntity;
import birdy.entity.client.landmob.chicken.RoosterEntity;
import birdy.entity.client.landmob.rat.MouseEntity;
import net.minecraft.block.AttachedStemBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.block.StemBlock;
import net.minecraft.block.SugarCaneBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.entity.passive.ParrotEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;

import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public class AnimalTrampleHelper {

    // Lưu trữ các ô đất cày / cây trồng mà con vật đã đứng ở tick trước để tránh tính toán trùng lặp liên tục
    private static final Map<Entity, Set<BlockPos>> LAST_STEPPED_POS = Collections.synchronizedMap(new WeakHashMap<>());

    /**
     * Kiểm tra xem con vật có thuộc diện miễn nhiễm (chim, chuột, gà con...) hay không
     */
    public static boolean isImmune(AnimalEntity animal) {
        if (animal instanceof BirdEntity
                || animal instanceof EagleEntity
                || animal instanceof VultureEntity
                || animal instanceof ParrotEntity) {
            return true;
        }

        if ((Object) animal instanceof MouseEntity) {
            return true;
        }

        if (animal instanceof ChickEntity
                || animal instanceof HenEntity
                || animal instanceof RoosterEntity
                || animal instanceof ChickenEntity) {
            return true;
        }

        // Bổ sung an toàn: bất kỳ sinh vật nào có bề ngang quá nhỏ (< 0.45 block)
        return animal.getWidth() < 0.45F;
    }

    /**
     * Kiểm tra xem con vật có đang chạy nhanh hoặc hoảng sợ hay không
     */
    public static boolean isPanickingOrRunning(AnimalEntity animal) {
        if (animal.isSprinting() || animal.isOnFire()) {
            return true;
        }
        if (animal.getAttacker() != null && (animal.age - animal.getLastAttackedTime() < 100)) {
            return true;
        }
        return animal.getVelocity().horizontalLengthSquared() > 0.035D;
    }

    /**
     * Kiểm tra xem một BlockState có phải là cây trồng (lúa, cà rốt, khoai tây, dưa, bí ngô, mía...) hay không
     */
    public static boolean isCropBlock(BlockState state) {
        return state.getBlock() instanceof CropBlock
                || state.isIn(BlockTags.CROPS)
                || state.getBlock() instanceof StemBlock
                || state.getBlock() instanceof AttachedStemBlock
                || state.getBlock() instanceof SugarCaneBlock;
    }

    /**
     * Phá hủy toàn bộ cột mía từ trên xuống dưới mà không rơi item (tránh item rớt từ các đốt mía trên cao)
     */
    public static void breakSugarCaneColumn(World world, BlockPos canePos) {
        BlockPos top = canePos;
        while (world.getBlockState(top.up()).getBlock() instanceof SugarCaneBlock) {
            top = top.up();
        }
        while (top.getY() >= canePos.getY() && world.getBlockState(top).getBlock() instanceof SugarCaneBlock) {
            world.breakBlock(top, false);
            top = top.down();
        }
    }

    /**
     * Xử lý giẫm nát cây trồng và biến đất cày thành đất thường
     */
    public static void tryTrample(AnimalEntity animal) {
        World world = animal.getWorld();
        if (world.isClient() || !animal.isAlive()) {
            return;
        }

        // Tôn trọng GameRule doMobGriefing
        if (!world.getGameRules().getBoolean(GameRules.DO_MOB_GRIEFING)) {
            return;
        }

        // Bỏ qua động vật thuộc diện miễn nhiễm
        if (isImmune(animal)) {
            return;
        }

        // Động vật phải đang di chuyển (không tính khi đứng yên)
        if (!animal.limbAnimator.isLimbMoving() && animal.getVelocity().horizontalLengthSquared() < 0.0005D) {
            return;
        }

        Box box = animal.getBoundingBox().contract(0.05D);
        int minBlockX = MathHelper.floor(box.minX);
        int maxBlockX = MathHelper.floor(box.maxX);
        int minBlockZ = MathHelper.floor(box.minZ);
        int maxBlockZ = MathHelper.floor(box.maxZ);
        int minY = MathHelper.floor(box.minY - 0.5D);
        int maxY = MathHelper.floor(box.minY + 0.2D);

        Set<BlockPos> currentPositions = new HashSet<>();
        Set<BlockPos> lastPositions = LAST_STEPPED_POS.get(animal);
        boolean isPanicking = isPanickingOrRunning(animal);
        float chance = isPanicking ? 1.0F : 0.25F;

        for (int x = minBlockX; x <= maxBlockX; x++) {
            for (int z = minBlockZ; z <= maxBlockZ; z++) {
                for (int y = minY; y <= maxY; y++) {
                    BlockPos soilPos = new BlockPos(x, y, z);
                    BlockState soilState = world.getBlockState(soilPos);
                    BlockPos cropPos = soilPos.up();
                    BlockState cropState = world.getBlockState(cropPos);

                    boolean isFarmland = soilState.getBlock() instanceof FarmlandBlock;
                    boolean isCrop = isCropBlock(cropState) || isCropBlock(soilState);

                    if (isFarmland || isCrop) {
                        BlockPos targetKey = isFarmland ? soilPos : (isCropBlock(cropState) ? cropPos : soilPos);
                        currentPositions.add(targetKey);

                        if (lastPositions != null && lastPositions.contains(targetKey)) {
                            break; // Ô này đã được tính toán trong bước trước đó
                        }

                        if (animal.getRandom().nextFloat() < chance) {
                            if (isFarmland) {
                                if (cropState.getBlock() instanceof SugarCaneBlock) {
                                    breakSugarCaneColumn(world, cropPos);
                                } else if (isCropBlock(cropState)) {
                                    world.breakBlock(cropPos, false);
                                }
                                FarmlandBlock.setToDirt(animal, soilState, world, soilPos);
                            } else {
                                BlockPos toBreak = isCropBlock(cropState) ? cropPos : soilPos;
                                BlockState toBreakState = world.getBlockState(toBreak);
                                if (toBreakState.getBlock() instanceof SugarCaneBlock) {
                                    breakSugarCaneColumn(world, toBreak);
                                } else {
                                    world.breakBlock(toBreak, false);
                                }

                                BlockPos belowPos = toBreak.down();
                                BlockState belowState = world.getBlockState(belowPos);
                                if (belowState.getBlock() instanceof FarmlandBlock) {
                                    FarmlandBlock.setToDirt(animal, belowState, world, belowPos);
                                }
                            }
                        }
                        break; // Đã xử lý xong cột (x, z) này, chuyển sang cột tiếp theo
                    }
                }
            }
        }

        if (!currentPositions.isEmpty()) {
            LAST_STEPPED_POS.put(animal, currentPositions);
        } else {
            LAST_STEPPED_POS.remove(animal);
        }
    }
}
