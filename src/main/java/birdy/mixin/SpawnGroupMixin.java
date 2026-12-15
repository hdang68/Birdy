package birdy.mixin;

import net.minecraft.entity.SpawnGroup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SpawnGroup.class)
public class SpawnGroupMixin {

    @Inject(method = "getCapacity", at = @At("HEAD"), cancellable = true)
    private void birdy$increaseMobCap(CallbackInfoReturnable<Integer> cir) {
        SpawnGroup group = (SpawnGroup) (Object) this;

        // Tăng giới hạn AMBIENT (mặc định 15 -> 20)
        if (group == SpawnGroup.AMBIENT) {
            cir.setReturnValue(20);
        }
        // Tăng giới hạn CREATURE (mặc định 10 -> 15)
        else if (group == SpawnGroup.CREATURE) {
            cir.setReturnValue(15);
        }
    }
}