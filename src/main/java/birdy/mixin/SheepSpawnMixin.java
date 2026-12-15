package birdy.mixin;

import birdy.entity.ModEntities;
import birdy.entity.client.landmob.sheep.CustomSheepEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.util.DyeColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MobEntity.class)
public class SheepSpawnMixin {

    @Inject(method = "tick", at = @At("HEAD"))
    private void swapSheep(CallbackInfo ci) {

        if ((Object) this instanceof SheepEntity sheep) {

            if (!sheep.getWorld().isClient() && !sheep.isRemoved() && sheep.getType() == EntityType.SHEEP) {

                // Ép cừu con Vanilla thành màu trắng (để không bị lạc quẻ khi lớn lên)
                if (sheep.isBaby() && sheep.getColor() != DyeColor.WHITE) {
                    sheep.setColor(DyeColor.WHITE);
                }

                // NẾU LÀ CỪU LỚN -> Tráo ngay
                if (!sheep.isBaby()) {
                    CustomSheepEntity customSheep = ModEntities.CUSTOM_SHEEP.create(sheep.getWorld());
                    if (customSheep != null) {
                        customSheep.refreshPositionAndAngles(sheep.getX(), sheep.getY(), sheep.getZ(), sheep.getYaw(), sheep.getPitch());
                        if (sheep.hasCustomName()) customSheep.setCustomName(sheep.getCustomName());

                        // Kế thừa trạng thái cắt lông của Vanilla
                        customSheep.setSheared(sheep.isSheared());

                        // Kế thừa giới tính (30% đực, 70% cái)
                        customSheep.setMale(sheep.getRandom().nextFloat() < 0.30f);

                        sheep.getWorld().spawnEntity(customSheep);
                    }

                    sheep.discard(); // Hủy cừu Vanilla
                }
            }
        }
    }
}