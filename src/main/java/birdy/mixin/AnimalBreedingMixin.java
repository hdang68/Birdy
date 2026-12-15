package birdy.mixin;

import birdy.util.IGenderedAnimal;
import net.minecraft.entity.passive.AnimalEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AnimalEntity.class)
public abstract class AnimalBreedingMixin {

    // Can thiệp vào hàm kiểm tra điều kiện sinh đẻ của game
    @Inject(method = "canBreedWith", at = @At("HEAD"), cancellable = true)
    private void genderBasedBreeding(AnimalEntity other, CallbackInfoReturnable<Boolean> cir) {
        AnimalEntity self = (AnimalEntity) (Object) this;

        // 1. Kiểm tra xem cả 2 con vật có được gắn Hệ thống giới tính không
        if (self instanceof IGenderedAnimal genderedSelf && other instanceof IGenderedAnimal genderedOther) {

            // 2. Kiểm tra xem chúng có cùng giống loài không (Vd: Cùng là Bò)
            boolean isSameSpecies = genderedSelf.getSpeciesClass().isAssignableFrom(other.getClass()) ||
                    genderedOther.getSpeciesClass().isAssignableFrom(self.getClass());

            if (isSameSpecies) {
                // 3. Nếu cùng giới tính (Đực x Đực hoặc Cái x Cái) -> CẤM ĐẺ
                if (genderedSelf.isMale() == genderedOther.isMale()) {
                    cir.setReturnValue(false);
                }
                // 4. Nếu khác giới VÀ cả 2 đều đã được cho ăn lúa/cà rốt (đang phát tình) -> CHO ĐẺ
                else if (self.isInLove() && other.isInLove()) {
                    cir.setReturnValue(true);
                }
            }
        }
        // Nếu không thuộc hệ thống giới tính (ví dụ Gà, Heo chưa được bạn mod), game tự dùng luật Vaniila
    }
}