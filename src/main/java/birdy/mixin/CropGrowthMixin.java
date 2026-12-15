package birdy.mixin;

import birdy.block.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(CropBlock.class)
public class CropGrowthMixin {

    // Can thiệp vào hàm tính toán tốc độ lớn của cây (getAvailableMoisture)
    @Redirect(
            method = "getAvailableMoisture",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/block/BlockState;isOf(Lnet/minecraft/block/Block;)Z")
    )
    private static boolean treatRichFarmlandAsVanilla(BlockState state, Block block) {
        // Khi game kiểm tra xem khối bên dưới có phải là Đất canh tác (Farmland) không
        return state.isOf(block) || state.isOf(ModBlocks.RICH_FARMLAND);
    }
}