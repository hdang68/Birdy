package birdy.mixin;

import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.SpiderEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Đánh dấu class mục tiêu cần can thiệp là SpiderEntity của game
@Mixin(SpiderEntity.class)
public class SpiderEntityMixin {

    // Can thiệp vào hàm tạo chỉ số (máu, tốc độ...) của nhện ngay trước khi nó trả về kết quả
    @Inject(method = "createSpiderAttributes", at = @At("RETURN"))
    private static void reduceSpiderSize(CallbackInfoReturnable<DefaultAttributeContainer.Builder> cir) {

        // Lấy danh sách các chỉ số mặc định mà game vừa tạo ra cho Nhện
        DefaultAttributeContainer.Builder builder = cir.getReturnValue();

        // Thêm thuộc tính Scale = 0.5 (Giảm 1/2 kích thước)
        builder.add(EntityAttributes.GENERIC_SCALE, 0.5D);
                builder .add(EntityAttributes.GENERIC_MAX_HEALTH, 3.0);
    }
}