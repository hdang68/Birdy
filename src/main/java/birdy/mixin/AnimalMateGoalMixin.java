package birdy.mixin;

import birdy.util.IGenderedAnimal;
import net.minecraft.entity.ai.goal.AnimalMateGoal;
import net.minecraft.entity.passive.AnimalEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Nhắm thẳng vào AI tìm bạn tình của game
@Mixin(AnimalMateGoal.class)
public class AnimalMateGoalMixin {

    @Shadow @Final protected AnimalEntity animal;

    // Gắn tag @Mutable để cho phép Mixin ghi đè lên biến final của Vanilla
    @Mutable
    @Shadow @Final protected Class<? extends AnimalEntity> entityClass;

    // Can thiệp ngay khi AI này được khởi tạo cho con vật
    @Inject(method = "<init>(Lnet/minecraft/entity/passive/AnimalEntity;D)V", at = @At("RETURN"))
    private void expandSearchForGenderedAnimals(AnimalEntity animal, double speed, CallbackInfo ci) {

        // Nếu con vật này có áp dụng hệ thống giới tính
        if (this.animal instanceof IGenderedAnimal genderedAnimal) {

            // Ép AI tìm lớp cha "CowEntity" thay vì lớp con
            // Bắt nó phải tìm lớp cha "CowEntity" (Loài gốc mà bạn đã thiết lập)
            this.entityClass = genderedAnimal.getSpeciesClass();
        }
    }

    // Đề phòng trường hợp game gọi constructor có 3 tham số (tùy phiên bản Fabric)
    @Inject(method = "<init>(Lnet/minecraft/entity/passive/AnimalEntity;DLjava/lang/Class;)V", at = @At("RETURN"))
    private void expandSearchForGenderedAnimals3Args(AnimalEntity animal, double speed, Class<? extends AnimalEntity> entityClass, CallbackInfo ci) {
        if (this.animal instanceof IGenderedAnimal genderedAnimal) {
            this.entityClass = genderedAnimal.getSpeciesClass();
        }
    }
}