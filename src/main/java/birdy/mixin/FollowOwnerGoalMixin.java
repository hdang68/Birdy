package birdy.mixin;

import birdy.util.IModdedPet;
import net.minecraft.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.entity.passive.TameableEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FollowOwnerGoal.class)
public class FollowOwnerGoalMixin {

    @Shadow @Final private TameableEntity tameable;

    // Ngăn Goal bắt đầu nếu đang bật Wandering
    @Inject(method = "canStart", at = @At("HEAD"), cancellable = true)
    private void stopFollowingIfWandering(CallbackInfoReturnable<Boolean> cir) {
        if (this.tameable instanceof IModdedPet modPet && modPet.isWanderingMode()) {
            cir.setReturnValue(false);
        }
    }

    // THÊM MỚI: Ép Goal dừng lại ngay lập tức nếu đang chạy mà Wandering bị bật
    @Inject(method = "shouldContinue", at = @At("HEAD"), cancellable = true)
    private void cancelFollowingIfWandering(CallbackInfoReturnable<Boolean> cir) {
        if (this.tameable instanceof IModdedPet modPet && modPet.isWanderingMode()) {
            cir.setReturnValue(false); // Buộc dừng hành động bám đuôi lập tức
        }
    }
}