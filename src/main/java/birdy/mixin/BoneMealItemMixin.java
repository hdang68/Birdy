package birdy.mixin; // Hãy đổi lại cho đúng package của bạn

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.block.StemBlock;
import net.minecraft.item.BoneMealItem;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BoneMealItem.class)
public class BoneMealItemMixin {

    // Can thiệp ngay khi người chơi cầm Bột xương click chuột phải vào một khối
    @Inject(method = "useOnBlock", at = @At("HEAD"), cancellable = true)
    private void preventCropBoneMeal(ItemUsageContext context, CallbackInfoReturnable<ActionResult> cir) {
        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        BlockState state = world.getBlockState(pos);
        Block block = state.getBlock();

        // Kiểm tra xem khối bị click có phải là Cây nông sản (Lúa, Cà rốt...)
        // hoặc Cuống (Dưa hấu, Bí ngô) hay không.
        if (block instanceof CropBlock || block instanceof StemBlock || block instanceof net.minecraft.block.SaplingBlock) {

            // Trả về lệnh PASS: Game sẽ hiểu là hành động không thành công.
            // Bột xương sẽ KHÔNG bị trừ đi, và cây cũng KHÔNG lớn lên.
            cir.setReturnValue(ActionResult.PASS);
        }
    }
}