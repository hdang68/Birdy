package birdy.mixin;

import birdy.entity.ModEntities;
import birdy.entity.client.landmob.pig.CustomPigEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MobEntity.class)
public class PigSpawnMixin {

    @Inject(method = "tick", at = @At("HEAD"))
    private void swapPig(CallbackInfo ci) {

        if ((Object) this instanceof PigEntity pig) {

            if (!pig.getWorld().isClient() && !pig.isRemoved() && pig.getType() == EntityType.PIG) {

                CustomPigEntity customPig = ModEntities.CUSTOM_PIG.create(pig.getWorld());
                if (customPig != null) {
                    customPig.refreshPositionAndAngles(pig.getX(), pig.getY(), pig.getZ(), pig.getYaw(), pig.getPitch());
                    if (pig.hasCustomName()) customPig.setCustomName(pig.getCustomName());

                    // Đồng bộ trạng thái lợn con / lợn lớn
                    if (pig.isBaby()) {
                        customPig.setBaby(true);
                        customPig.setBreedingAge(pig.getBreedingAge());
                    } else {
                        if (pig.isSaddled()) {
                            customPig.saddle(ItemStack.EMPTY, SoundCategory.NEUTRAL);
                        }
                    }

                    // Kế thừa dây buộc nếu có
                    if (pig.isLeashed()) {
                        customPig.attachLeash(pig.getLeashHolder(), true);
                    }

                    // Tỉ lệ 50% Đực, 50% Cái
                    customPig.setMale(pig.getRandom().nextFloat() < 0.50f);

                    // Kiểm tra xem lợn con khi đẻ ra có mang gen màu kế thừa từ bố mẹ hay không
                    int inheritedVariant = 0;
                    for (String tag : pig.getCommandTags()) {
                        if (tag.startsWith("birdy_pig_variant_")) {
                            try {
                                inheritedVariant = Integer.parseInt(tag.substring("birdy_pig_variant_".length()));
                            } catch (NumberFormatException ignored) {}
                            break;
                        }
                    }

                    if (inheritedVariant >= 1 && inheritedVariant <= 3) {
                        customPig.setVariant(inheritedVariant);
                    } else {
                        // Nếu không có gen bố mẹ (lợn hoang dã tự nhiên), lấy theo Biome
                        customPig.setVariant(CustomPigEntity.getVariantForBiome(pig.getWorld().getBiome(pig.getBlockPos())));
                    }

                    pig.getWorld().spawnEntity(customPig);
                }

                // Xóa con lợn Vanilla đi
                pig.discard();
            }
        }
    }
}
