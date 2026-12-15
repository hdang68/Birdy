package birdy.mixin;

import birdy.entity.client.landmob.sheep.CustomSheepEntity;
import birdy.util.IComfortableAnimal;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SheepEntity.class)
public abstract class SheepEntityMixin {

    @Inject(method = "onEatingGrass", at = @At("HEAD"), cancellable = true)
    private void checkComfortOnEatingGrass(CallbackInfo ci) {
        // Nếu là CustomSheepEntity thì đã có hàm override riêng xử lý
        if ((Object) this instanceof CustomSheepEntity) {
            return;
        }

        SheepEntity self = (SheepEntity) (Object) this;
        if (self instanceof IComfortableAnimal comfortable) {
            comfortable.onAteGrass();
        }
        if (self instanceof IComfortableAnimal comfortable && comfortable.getComfortScore() < 60) {
            if (self.isBaby()) {
                self.growUp(60);
            }
            if (!self.getWorld().isClient() && self.getWorld() instanceof ServerWorld serverWorld) {
                // Hiện particle khói xám báo hiệu cừu không đủ thoải mái để mọc lại lông
                serverWorld.spawnParticles(ParticleTypes.SMOKE,
                        self.getX(), self.getY() + 0.5D, self.getZ(),
                        4, 0.2D, 0.2D, 0.2D, 0.02D);
            }
            ci.cancel();
        }
    }
}
