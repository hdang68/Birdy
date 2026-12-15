package birdy.mixin;

import birdy.entity.ModEntities;
import birdy.entity.client.landmob.cow.CustomCowEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CowEntity.class)
public class CowBreedMixin {

    @Inject(method = "createChild", at = @At("HEAD"), cancellable = true)
    private void makeCustomBabyCow(ServerWorld world, PassiveEntity entity, CallbackInfoReturnable<CowEntity> cir) {
        // Nếu đã là CustomCowEntity thì để phương thức của CustomCowEntity tự xử lý
        if ((Object) this instanceof CustomCowEntity) {
            return;
        }

        CustomCowEntity baby = ModEntities.CUSTOM_COW.create(world);
        if (baby != null) {
            baby.setBaby(true);
            baby.setMale(world.getRandom().nextFloat() < 0.50f);
            baby.setVariant(CustomCowEntity.getVariantForBiome(world.getBiome(baby.getBlockPos())));
            cir.setReturnValue(baby);
        }
    }
}
