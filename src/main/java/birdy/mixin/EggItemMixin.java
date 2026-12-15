package birdy.mixin;

import birdy.block.ChickenEggBlock;
import birdy.block.ModBlocks;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.EggItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Item.class)
public class EggItemMixin {

    @Inject(method = "useOnBlock", at = @At("HEAD"), cancellable = true)
    private void placeEggOnBlock(ItemUsageContext context, CallbackInfoReturnable<ActionResult> cir) {
        // 1. Kiểm tra xem Item đang cầm có phải là Trứng Vanilla không
        if ((Object) this instanceof EggItem) {
            PlayerEntity player = context.getPlayer();

            // 2. Chỉ kích hoạt khi người chơi đang đè nút Shift (Sneaking)
            if (player != null && player.isSneaking()) {
                World world = context.getWorld();

                // ItemPlacementContext tự động tính toán vị trí khối sẽ được đặt
                // (ví dụ: click vào mặt trên của cỏ thì đặt lên trên, click vào hông thì đặt bên hông)
                ItemPlacementContext placementContext = new ItemPlacementContext(context);

                // 3. Nếu vị trí đó có thể đặt block được
                if (placementContext.canPlace()) {
                    BlockPos placePos = placementContext.getBlockPos();

                    // Lấy trạng thái block sẽ đặt (nó sẽ tự gọi hàm getPlacementState trong ChickenEggBlock)
                    // Nhờ vậy, nó tự động xử lý luôn việc cộng dồn trứng (lên tối đa 3 quả)
                    BlockState stateToPlace = ModBlocks.CHICKEN_EGG_BLOCK.getPlacementState(placementContext);

                    // BẮT BUỘC KIỂM TRA: Khối trứng có được phép tồn tại ở vị trí này không?
                    if (stateToPlace != null && stateToPlace.canPlaceAt(world, placePos)) {

                        // 4. Đặt block trứng xuống đất
                        world.setBlockState(placePos, stateToPlace, 3);

                        // Phát tiếng bộp bộp khi đặt khối
                        world.playSound(player, placePos, SoundEvents.ENTITY_CHICKEN_EGG, SoundCategory.BLOCKS, 1.0f, 0.8f);

                        // 5. Trừ đi 1 quả trứng trên tay người chơi (nếu không phải chế độ Sáng Tạo)
                        if (!player.isCreative()) {
                            context.getStack().decrement(1);
                        }

                        // 6. Hủy luồng Vanilla, trả về SUCCESS để game biết là hành động đã xử lý xong (không ném trứng đi)
                        cir.setReturnValue(ActionResult.SUCCESS);
                    }
                }
            }
        }
    }
}