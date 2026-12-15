package birdy.entity.client.watermob.fish;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.passive.FishEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class SharedFishEntity extends FishEntity implements GeoEntity {

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public SharedFishEntity(EntityType<? extends FishEntity> entityType, World world) {
        super(entityType, world);
    }

    // ================= CHỈ SỐ CƠ BẢN =================
    public static DefaultAttributeContainer.Builder createAttributes() {
        return FishEntity.createFishAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 6.0) // 3 tim
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.5f); // Tốc độ bơi
    }
    @Override
    public void tickMovement() {
        super.tickMovement();

        // Chỉ chạy trên Server và áp dụng riêng cho Halibut
        if (!this.getWorld().isClient && this.getType() == birdy.entity.ModEntities.HALIBUT) {
            if (this.isTouchingWater()) {
                // Kiểm tra khối ngay dưới chân cá. Nếu vẫn là nước (chưa chạm đất):
                if (this.getWorld().getFluidState(this.getBlockPos().down()).isIn(net.minecraft.registry.tag.FluidTags.WATER)) {
                    // Cấp một lực chìm đủ mạnh để thắng lực bơi lên của SwimAroundGoal
                    this.setVelocity(this.getVelocity().add(0.0, -0.4, 0.0));
                } else {
                    // Khi đã chạm đáy bùn/cát, giảm tốc độ di chuyển để nó bơi chậm chạp sát đáy
                    this.setMovementSpeed(0.5f);
                }
            }
        }
    }
    // AI của Vanilla FishEntity (Bơi vòng quanh, bỏ chạy khi bị đánh)
    // đã được tự động tích hợp bên trong class cha FishEntity.
    // Các tập tính riêng như Halibut nằm đáy hay Anglerfish ở biển sâu
    // sẽ được game xử lý tự nhiên thông qua điều kiện Spawn (ở ModSpawns) và Hitbox.

    // ================= GECKOLIB ANIMATION =================
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 5, state -> {
            // Yêu cầu: Tất cả các cá chỉ dùng 1 anim duy nhất là 'move'
            // Dù đang bơi, đứng yên dưới nước hay giãy trên bờ đều gọi 'move'
            state.getController().setAnimation(RawAnimation.begin().thenLoop("move"));
            return software.bernie.geckolib.animation.PlayState.CONTINUE;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    // ================= BẮT BUỘC CỦA FISH_ENTITY =================
    @Override
    protected SoundEvent getFlopSound() {
        return SoundEvents.ENTITY_SALMON_FLOP; // Tiếng cá giãy trên bờ
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_SALMON_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_SALMON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_SALMON_DEATH;
    }

    @Override
    public ItemStack getBucketItem() {
        // Tạm thời trả về rỗng. Nếu bạn muốn bắt vào xô thì sẽ thêm Item Bucket sau.
        return ItemStack.EMPTY;
    }
}