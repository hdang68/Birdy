package birdy.mixin;

import birdy.entity.ModEntities;
import birdy.entity.client.landmob.chicken.ChickEntity;
import birdy.entity.client.landmob.chicken.HenEntity;
import birdy.entity.client.landmob.chicken.RoosterEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.ChickenEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MobEntity.class)
public class ChickenSpawnMixin {

    @Inject(method = "tick", at = @At("HEAD"))
    private void swapChickenOnSpawn(CallbackInfo ci) {
        if ((Object) this instanceof ChickenEntity chicken) {

            // Chạy 1 lần khi Gà Vanilla xuất hiện (tuổi = 1)
            if (!chicken.getWorld().isClient() && chicken.age == 1 && chicken.getType() == EntityType.CHICKEN) {

                // 1. Nếu là Gà Con (Từ trứng nở ra hoặc sinh tự nhiên) -> Biến thành ChickEntity
                if (chicken.isBaby()) {
                    ChickEntity chick = ModEntities.CHICK.create(chicken.getWorld());
                    if (chick != null) {
                        chick.refreshPositionAndAngles(chicken.getX(), chicken.getY(), chicken.getZ(), chicken.getYaw(), chicken.getPitch());
                        if (chicken.hasCustomName()) chick.setCustomName(chicken.getCustomName());
                        chicken.getWorld().spawnEntity(chick);
                    }
                }
                // 2. Nếu là Gà Lớn
                else {
                    if (chicken.getRandom().nextFloat() < 0.4f) {
                        RoosterEntity rooster = ModEntities.ROOSTER.create(chicken.getWorld());
                        if (rooster != null) {
                            rooster.refreshPositionAndAngles(chicken.getX(), chicken.getY(), chicken.getZ(), chicken.getYaw(), chicken.getPitch());
                            if (chicken.hasCustomName()) rooster.setCustomName(chicken.getCustomName());
                            chicken.getWorld().spawnEntity(rooster);
                        }
                    } else {
                        HenEntity hen = ModEntities.HEN.create(chicken.getWorld());
                        if (hen != null) {
                            hen.refreshPositionAndAngles(chicken.getX(), chicken.getY(), chicken.getZ(), chicken.getYaw(), chicken.getPitch());
                            if (chicken.hasCustomName()) hen.setCustomName(chicken.getCustomName());
                            chicken.getWorld().spawnEntity(hen);
                        }
                    }
                }

                // Hủy gà Vanilla
                chicken.discard();
            }
        }
    }
}