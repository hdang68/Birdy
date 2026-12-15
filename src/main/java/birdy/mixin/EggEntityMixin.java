package birdy.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.projectile.thrown.EggEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EggEntity.class)
public class EggEntityMixin {

    // Chặn ngay tại bước game cố gắng tạo ra thực thể Gà
    @Redirect(
            method = "onCollision",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityType;create(Lnet/minecraft/world/World;)Lnet/minecraft/entity/Entity;")
    )
    private Entity preventChickenSpawn(EntityType<?> instance, World world) {
        // Trả về null khiến đoạn code Vanilla kiểm tra (if chickenEntity != null) bị sai
        // Kết quả: Game không sinh ra con gà nào cả, trứng tự động vỡ và biến mất.
        return null;
    }
}