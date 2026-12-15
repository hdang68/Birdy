package birdy.item;

import birdy.block.ModBlocks;
import birdy.block.RichFarmlandBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.block.StemBlock;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class ExcrementItem extends BlockItem {

    public ExcrementItem(Block block, Settings settings) {
        super(block, settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        BlockState state = world.getBlockState(pos);

        BlockPos farmlandPos = pos;
        BlockState farmlandState = state;

        // Cho phép click trực tiếp vào cây trồng (lúa, cà rốt,...) để bón phân cho ô đất bên dưới
        if (state.getBlock() instanceof CropBlock || state.getBlock() instanceof StemBlock) {
            farmlandPos = pos.down();
            farmlandState = world.getBlockState(farmlandPos);
        }

        // 1. Nếu là Farmland thường: Biến thành Rich Farmland với đầy đủ 3 vụ mùa
        if (farmlandState.isOf(Blocks.FARMLAND)) {
            if (!world.isClient()) {
                world.setBlockState(farmlandPos, ModBlocks.RICH_FARMLAND.getDefaultState()
                        .with(FarmlandBlock.MOISTURE, farmlandState.get(FarmlandBlock.MOISTURE))
                        .with(RichFarmlandBlock.NUTRITION, RichFarmlandBlock.MAX_NUTRITION), 3);

                world.playSound(null, farmlandPos, SoundEvents.ITEM_BONE_MEAL_USE, SoundCategory.BLOCKS, 1.0F, 1.0F);

                if (world instanceof ServerWorld serverWorld) {
                    serverWorld.spawnParticles(ParticleTypes.COMPOSTER,
                            farmlandPos.getX() + 0.5, farmlandPos.getY() + 1.0, farmlandPos.getZ() + 0.5,
                            6, 0.2, 0.1, 0.2, 0.02);
                }

                if (context.getPlayer() != null && !context.getPlayer().isCreative()) {
                    context.getStack().decrement(1);
                }
            }
            return ActionResult.SUCCESS;
        }

        // 2. Nếu đã là Rich Farmland: Nếu đã tiêu hao bớt các vụ (nutrition < 3), cho phép bón thêm để nạp lại đầy 3 vụ
        if (farmlandState.isOf(ModBlocks.RICH_FARMLAND)) {
            int currentNutrition = farmlandState.contains(RichFarmlandBlock.NUTRITION) ? farmlandState.get(RichFarmlandBlock.NUTRITION) : 3;
            if (currentNutrition < RichFarmlandBlock.MAX_NUTRITION) {
                if (!world.isClient()) {
                    world.setBlockState(farmlandPos, farmlandState.with(RichFarmlandBlock.NUTRITION, RichFarmlandBlock.MAX_NUTRITION), 3);
                    world.playSound(null, farmlandPos, SoundEvents.ITEM_BONE_MEAL_USE, SoundCategory.BLOCKS, 1.0F, 1.0F);

                    if (world instanceof ServerWorld serverWorld) {
                        serverWorld.spawnParticles(ParticleTypes.COMPOSTER,
                                farmlandPos.getX() + 0.5, farmlandPos.getY() + 1.0, farmlandPos.getZ() + 0.5,
                                6, 0.2, 0.1, 0.2, 0.02);
                    }

                    if (context.getPlayer() != null && !context.getPlayer().isCreative()) {
                        context.getStack().decrement(1);
                    }
                }
                return ActionResult.SUCCESS;
            }
            // Nếu đã đầy 3 vụ mùa thì không làm gì để tránh lãng phí phân và không đặt đè khối phân lên cây
            return ActionResult.PASS;
        }

        // 3. Nếu không phải thao tác bón đất, thực hiện lệnh đặt khối ExcrementBlock xuống đất như bình thường
        return super.useOnBlock(context);
    }
}