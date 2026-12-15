package birdy.mixin;

import birdy.util.IModdedPet;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.passive.CatEntity;
import net.minecraft.entity.passive.TameableEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @Inject(method = "damage", at = @At("HEAD"))
    private void onHitIncreaseAwareness(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {

        // Ép kiểu an toàn (Safe Cast): Kiểm tra xem entity bị đánh có phải là Thú cưng (IModdedPet)
        // và có phải là động vật có thể thuần hóa (TameableEntity) hay không.
        if ((Object) this instanceof IModdedPet modPet && (Object) this instanceof TameableEntity tameable) {

            // Nếu con thú ĐANG HOANG DÃ (chưa được thuần hóa) mà bị người chơi hoặc mob đánh
            if (!tameable.isTamed()) {
                // Tăng 3 điểm cảnh giác, giới hạn không vượt quá mức tối đa là 20
                modPet.setAwareness(Math.min(20, modPet.getAwareness() + 3));
            }
        }

    }// THÊM MỚI: Can thiệp vào lực nhảy
    @Inject(method = "getJumpVelocity", at = @At("RETURN"), cancellable = true)
    private void boostCatJumpVelocity(CallbackInfoReturnable<Float> cir) {
        // Kiểm tra xem thực thể hiện tại có phải là Mèo không
        if ((Object) this instanceof CatEntity) {
            // Mặc định Vanilla là ~0.42f (1 ô). Trả về 0.65f để mèo nhảy cao khoảng 2.2 ô
            cir.setReturnValue(0.65f);
        }
    }
}