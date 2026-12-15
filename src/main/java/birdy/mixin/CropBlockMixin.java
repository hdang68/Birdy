package birdy.mixin; // Thay đổi package nếu cần

import birdy.block.ModBlocks;
import net.minecraft.block.AttachedStemBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.block.StemBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Can thiệp vào toàn bộ cây trồng thông thường và cuống (dưa hấu, bí ngô)
@Mixin({CropBlock.class, StemBlock.class, AttachedStemBlock.class})
public class CropBlockMixin {

    // Can thiệp vào đầu hàm canPlantOnTop (Hàm kiểm tra đất trồng)
    @Inject(method = "canPlantOnTop", at = @At("HEAD"), cancellable = true)
    private void allowRichFarmland(BlockState floor, BlockView world, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {

        // Nếu khối bên dưới là Đất màu mỡ của chúng ta
        if (floor.isOf(ModBlocks.RICH_FARMLAND)) {
            // Ép game trả về kết quả HỢP LỆ (true) và dừng hàm của Vanilla lại
            cir.setReturnValue(true);
        }
    }
}