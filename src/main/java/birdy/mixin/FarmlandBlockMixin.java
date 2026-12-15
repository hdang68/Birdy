package birdy.mixin;

import birdy.util.AnimalTrampleHelper;
import net.minecraft.block.BlockState;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.block.SugarCaneBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FarmlandBlock.class)
public class FarmlandBlockMixin {

    // Khi động vật nhảy hoặc rơi từ trên cao xuống đất cày, phá hủy cây trồng mà không rơi ra item
    @Inject(
            method = "onLandedUpon",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/block/FarmlandBlock;setToDirt(Lnet/minecraft/entity/Entity;Lnet/minecraft/block/BlockState;Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;)V"
            )
    )
    private void destroyCropWithoutDropsOnLanded(World world, BlockState state, BlockPos pos, Entity entity, float fallDistance, CallbackInfo ci) {
        if (entity instanceof AnimalEntity animal) {
            if (AnimalTrampleHelper.isImmune(animal)) {
                return;
            }
            BlockPos cropPos = pos.up();
            BlockState cropState = world.getBlockState(cropPos);
            if (cropState.getBlock() instanceof SugarCaneBlock) {
                AnimalTrampleHelper.breakSugarCaneColumn(world, cropPos);
            } else if (AnimalTrampleHelper.isCropBlock(cropState)) {
                world.breakBlock(cropPos, false);
            }
        }
    }
}
