package birdy.entity.client.landmob.chicken;

import birdy.sound.ModSounds;
import birdy.util.IGenderedAnimal;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class RoosterEntity extends ChickenEntity implements GeoEntity, IGenderedAnimal {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    // Biến lưu trữ ID của ngoại hình (0, 1, 2, 3)
    private static final TrackedData<Integer> VARIANT = DataTracker.registerData(RoosterEntity.class, TrackedDataHandlerRegistry.INTEGER);

    public RoosterEntity(EntityType<? extends ChickenEntity> entityType, World world) {
        super(entityType, world);
        this.setVariant(this.random.nextInt(4));

    }

    public static DefaultAttributeContainer.Builder setAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 6.0D)

                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.25D);
    }
    // ---------------------------------------------
    // CHUYỂN QUYỀN ĐẺ TRỨNG CHO GÀ MÁI
    // ---------------------------------------------
    @Override
    public void breed(ServerWorld world, AnimalEntity other) {
        // Nếu game bắt con Trống thực hiện giao phối,
        // ta đẩy quyền thực thi hàm breed() lại cho con Mái (other)
        if (other instanceof HenEntity hen) {
            hen.breed(world, this);
        }
    }
    // ---------------------------------------------
    // HỆ THỐNG BIẾN THỂ (VARIANTS)
    // ---------------------------------------------
    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(VARIANT, 0); // Mặc định là ngoại hình 0
    }

    public int getVariant() {
        return this.dataTracker.get(VARIANT);
    }

    public void setVariant(int variant) {
        this.dataTracker.set(VARIANT, variant);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("Variant", this.getVariant());
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.setVariant(nbt.getInt("Variant"));
    }

    // ---------------------------------------------
    // HÀNH VI ĐẶC TRƯNG CỦA GÀ TRỐNG
    // ---------------------------------------------
    @Override
    public void tickMovement() {
        super.tickMovement();
        // 1. CHẶN ĐẺ TRỨNG: Ép đồng hồ đẻ trứng luôn ở mức cao
        if (!this.getWorld().isClient()) {
            this.eggLayTime = 6000;
        }
    }

    @Override
    public void mobTick() {
        super.mobTick();

        // 2. GÁY VÀO BUỔI SÁNG (4h - 7h)
        if (!this.getWorld().isClient()) {
            // Lấy thời gian trong ngày (0 = 6h sáng, 24000 = 1 ngày)
            long timeOfDay = this.getWorld().getTimeOfDay() % 24000;

            // 4h sáng = 22000, 7h sáng = 1000
            boolean isMorning = timeOfDay >= 22000 || timeOfDay <= 1000;

            if (isMorning) {
                // Tỉ lệ random gáy (khoảng 1 lần mỗi 200 tick ~ 10 giây)
                if (this.random.nextInt(1200) == 0) {

                    float pitch = (this.random.nextFloat() - this.random.nextFloat()) * 0.2f + 1.0f;
                    this.playSound(ModSounds.ROOSTER_CROW, 2.0f, pitch);
                }
            }
        }
    }
    // ---------------------------------------------
    // RƠI VẬT PHẨM KHI CHẾT
    // ---------------------------------------------
    @Override
    public void onDeath(DamageSource damageSource) {
        super.onDeath(damageSource);

        // Chỉ thực thi rơi đồ trên Server
        if (!this.getWorld().isClient()) {

            // 1. Rơi thịt gà (Kiểm tra xem có bị chết cháy không)
            if (this.isOnFire()) {
                this.dropItem(Items.COOKED_CHICKEN, 1);
            } else {
                this.dropItem(Items.CHICKEN, 1);
            }

            // 2. Rơi từ 0 đến 2 lông gà
            int featherAmount = this.random.nextInt(3);
            if (featherAmount > 0) {
                this.dropItem(Items.FEATHER, featherAmount);
            }
        }
    }
    // ---------------------------------------------
    // CHẶN SÁT THƯƠNG RƠI
    // ---------------------------------------------
    @Override
    public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
        // Trả về false để báo cho game biết: "Con vật này không nhận sát thương rơi"
        return false;
    }
    // ---------------------------------------------
    // GECKOLIB VÀ HỆ THỐNG GIỚI TÍNH
    // ---------------------------------------------
    @Override
    public boolean isMale() { return true; }

    @Override
    public Class<? extends AnimalEntity> getSpeciesClass() { return ChickenEntity.class; }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 5, state -> {
            // 1. Ưu tiên cao nhất: Nếu đang ở trên không (không chạm đất) -> Vỗ cánh
            if (!this.isOnGround()) {
                state.getController().setAnimation(RawAnimation.begin().thenLoop("flap"));
                return PlayState.CONTINUE;
            }

            // 2. Ưu tiên thứ hai: Nếu đang di chuyển trên mặt đất -> Đi bộ
            if (state.isMoving()) {
                state.getController().setAnimation(RawAnimation.begin().thenLoop("walk"));
                return PlayState.CONTINUE;
            }

            // 3. Cuối cùng: Đứng im -> Đứng thở/mổ mổ
            state.getController().setAnimation(RawAnimation.begin().thenLoop("idle"));
            return PlayState.CONTINUE;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return this.cache; }
}