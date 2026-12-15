package birdy.mixin;

import birdy.entity.ModEntities;
import birdy.entity.client.landmob.goat.CustomGoatEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.GoatEntity;
import net.minecraft.nbt.NbtCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MobEntity.class)
public class GoatSpawnMixin {

    @Inject(method = "tick", at = @At("HEAD"))
    private void swapGoat(CallbackInfo ci) {

        if ((Object) this instanceof GoatEntity goat) {

            // Đảm bảo chỉ tráo đổi Dê Vanilla (để không bị vòng lặp vô tận với Dê Custom)
            if (!goat.getWorld().isClient() && !goat.isRemoved() && goat.getType() == EntityType.GOAT) {

                // NẾU LÀ DÊ LỚN -> Tiến hành tráo đổi ngay lập tức
                if (!goat.isBaby()) {
                    CustomGoatEntity customGoat = ModEntities.CUSTOM_GOAT.create(goat.getWorld());

                    if (customGoat != null) {
                        // 1. Copy vị trí và góc nhìn
                        customGoat.refreshPositionAndAngles(goat.getX(), goat.getY(), goat.getZ(), goat.getYaw(), goat.getPitch());

                        // 2. Copy tên hiển thị (nếu người chơi đã dùng Name Tag)
                        if (goat.hasCustomName()) {
                            customGoat.setCustomName(goat.getCustomName());
                        }

                        // 3. COPY DỮ LIỆU ĐẶC BIỆT BẰNG NBT (Sừng trái, Sừng phải, Trạng thái La hét)
                        NbtCompound nbt = new NbtCompound();
                        goat.writeCustomDataToNbt(nbt);       // Rút dữ liệu từ Dê Vanilla
                        customGoat.readCustomDataFromNbt(nbt); // Bơm dữ liệu sang Dê Custom

                        // 4. Quyết định giới tính (50% Đực, 50% Cái)
                        // Do lệnh spawn qua Mixin sẽ không kích hoạt hàm initialize(), ta phải tự tung xúc xắc
                        customGoat.setMale(goat.getRandom().nextFloat() < 0.50f);

                        // 5. Thả Dê Custom xuống thế giới
                        goat.getWorld().spawnEntity(customGoat);
                    }

                    // 6. Xóa sổ Dê Vanilla
                    goat.discard();
                }
            }
        }
    }
}