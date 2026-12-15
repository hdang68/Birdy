package birdy.mixin;

import birdy.entity.ModEntities;
import birdy.entity.client.landmob.cow.CustomCowEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.CowEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MobEntity.class)
public class CowSpawnMixin {

    @Inject(method = "tick", at = @At("HEAD"))
    private void swapCowOnSpawn(CallbackInfo ci) {

        if ((Object) this instanceof CowEntity cow) {

            if (!cow.getWorld().isClient() && !cow.isRemoved() && cow.getType() == EntityType.COW) {

                CustomCowEntity customCow = ModEntities.CUSTOM_COW.create(cow.getWorld());
                if (customCow != null) {
                    customCow.refreshPositionAndAngles(cow.getX(), cow.getY(), cow.getZ(), cow.getYaw(), cow.getPitch());
                    if (cow.hasCustomName()) customCow.setCustomName(cow.getCustomName());

                    // Đồng bộ trạng thái bò con / bò lớn
                    if (cow.isBaby()) {
                        customCow.setBaby(true);
                        customCow.setBreedingAge(cow.getBreedingAge());
                    }

                    // Kế thừa dây buộc nếu có
                    if (cow.isLeashed()) {
                        customCow.attachLeash(cow.getLeashHolder(), true);
                    }

                    // Tỉ lệ 50% Đực, 50% Cái
                    customCow.setMale(cow.getRandom().nextFloat() < 0.50f);

                    // Kiểm tra xem bê con khi đẻ ra có mang gen màu kế thừa từ bố mẹ hay không
                    int inheritedVariant = 0;
                    for (String tag : cow.getCommandTags()) {
                        if (tag.startsWith("birdy_cow_variant_")) {
                            try {
                                inheritedVariant = Integer.parseInt(tag.substring("birdy_cow_variant_".length()));
                            } catch (NumberFormatException ignored) {}
                            break;
                        }
                    }

                    if (inheritedVariant >= 1 && inheritedVariant <= 3) {
                        customCow.setVariant(inheritedVariant);
                    } else {
                        // Nếu không có gen bố mẹ (bò hoang dã tự nhiên), lấy theo Biome
                        customCow.setVariant(CustomCowEntity.getVariantForBiome(cow.getWorld().getBiome(cow.getBlockPos())));
                    }

                    cow.getWorld().spawnEntity(customCow);
                }

                // Xóa con bò Vanilla đi
                cow.discard();
            }
        }
    }
}
