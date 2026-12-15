package birdy.entity.client.landmob.sheep;

import birdy.util.IComfortableAnimal;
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
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.DyeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.DyeColor;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class CustomSheepEntity extends SheepEntity implements GeoEntity, IGenderedAnimal {

    // Số lần cừu phải ăn cỏ để mọc lại lông (Vanilla là 1 lần, ở đây tăng lên 3 lần)
    public static final int REQUIRED_GRASS_TO_REGROW = 3;
    private int grassEatenForWool = 0;

    private static final TrackedData<Boolean> IS_MALE = DataTracker.registerData(CustomSheepEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public CustomSheepEntity(EntityType<? extends SheepEntity> entityType, World world) {
        super(entityType, world);
        // Ép cừu thành màu trắng (Đề phòng mã Vanilla can thiệp)
        this.setColor(DyeColor.WHITE);

    }

    @Override
    public net.minecraft.entity.EntityData initialize(net.minecraft.world.ServerWorldAccess world, net.minecraft.world.LocalDifficulty difficulty, net.minecraft.entity.SpawnReason spawnReason, @org.jetbrains.annotations.Nullable net.minecraft.entity.EntityData entityData) {

        // Chỉ Server mới được tung đồng xu. Sau đó nó sẽ tự động đồng bộ (sync) kết quả này cho Client vẽ hình!
        this.setMale(this.random.nextFloat() < 0.50f);

        return super.initialize(world, difficulty, spawnReason, entityData);
    }
    public static DefaultAttributeContainer.Builder setAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 8.0D)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.23D)
        .add(EntityAttributes.GENERIC_SCALE, 1.2D);
    }

    // --- HỆ THỐNG GIỚI TÍNH ---
    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(IS_MALE, false);
    }

    public void setMale(boolean isMale) { this.dataTracker.set(IS_MALE, isMale); }

    @Override
    public boolean isMale() { return this.dataTracker.get(IS_MALE); }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("IsMale", this.isMale());
        nbt.putInt("GrassEatenForWool", this.grassEatenForWool);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.setMale(nbt.getBoolean("IsMale"));
        if (nbt.contains("GrassEatenForWool")) {
            this.grassEatenForWool = nbt.getInt("GrassEatenForWool");
        }
    }

    @Override
    public void setSheared(boolean sheared) {
        super.setSheared(sheared);
        if (sheared) {
            this.grassEatenForWool = 0;
        }
    }

    /**
     * Cừu phải ăn nhiều lần cỏ hơn mới mọc lại lông (REQUIRED_GRASS_TO_REGROW = 3 lần).
     * Khi chưa đủ số lần, cừu vẫn giữ trạng thái bị cạo lông.
     */
    @Override
    public void onEatingGrass() {
        if (this instanceof IComfortableAnimal comfortable) {
            comfortable.onAteGrass();
        }
        if (this.isBaby()) {
            this.growUp(60);
        }
        if (this.isSheared()) {
            // Chỉ mọc lại lông sau khi ăn cỏ nếu Comfort >= 60
            if (this instanceof IComfortableAnimal comfortable && comfortable.getComfortScore() < 60) {
                if (!this.getWorld().isClient() && this.getWorld() instanceof ServerWorld serverWorld) {
                    serverWorld.spawnParticles(ParticleTypes.SMOKE,
                            this.getX(), this.getY() + 0.5D, this.getZ(),
                            4, 0.2D, 0.2D, 0.2D, 0.02D);
                }
                return;
            }

            this.grassEatenForWool++;
            if (this.grassEatenForWool >= REQUIRED_GRASS_TO_REGROW) {
                this.setSheared(false);
                this.grassEatenForWool = 0;
                if (!this.getWorld().isClient() && this.getWorld() instanceof ServerWorld serverWorld) {
                    serverWorld.spawnParticles(ParticleTypes.HAPPY_VILLAGER,
                            this.getX(), this.getY() + 0.5D, this.getZ(),
                            5, 0.3D, 0.3D, 0.3D, 0.02D);
                }
            }
        }
    }

    @Override
    public Class<? extends AnimalEntity> getSpeciesClass() {
        return SheepEntity.class;
    }

    // --- RƠI VẬT PHẨM TÙY CHỈNH THEO GIỚI TÍNH ---
    @Override
    public void onDeath(DamageSource damageSource) {
        super.onDeath(damageSource);

        if (!this.getWorld().isClient()) {

            // Toán học chuẩn của bạn: Đực rơi 2-3 thịt, Cái rơi 0-1 thịt
            int meatAmount = this.isMale() ? (2 + this.random.nextInt(2)) : (this.random.nextInt(2));

            if (meatAmount > 0) {
                if (this.isOnFire()) {
                    // ĐÃ SỬA: Gói vào ItemStack để xuất ra đúng số lượng
                    this.dropStack(new ItemStack(Items.COOKED_MUTTON, meatAmount));
                } else {
                    this.dropStack(new ItemStack(Items.MUTTON, meatAmount));
                }
            }

            // Toán học chuẩn của bạn: Phải CHƯA bị cạo lông VÀ KHÔNG bị chết cháy
            if (!this.isSheared() && !this.isOnFire()) {
                // Đực rơi 0-1 lông, Cái rơi 2-3 lông
                int woolAmount = this.isMale() ? this.random.nextInt(2) : (2 + this.random.nextInt(2));

                if (woolAmount > 0) {
                    // ĐÃ SỬA TƯƠNG TỰ
                    this.dropStack(new ItemStack(Items.WHITE_WOOL, woolAmount));
                }
            }
        }
    }

    // ---------------------------------------------
    // CHẶN RỚT ĐỒ TỪ VANILLA
    // ---------------------------------------------
    @Override
    protected void dropLoot(DamageSource damageSource, boolean causedByPlayer) {
        // Giữ trống hoàn toàn. Cú pháp này của bạn đã chặn đứng Vanilla thành công ngay từ đầu!
    }
    // --- GECKOLIB ANIMATION ---
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {

        // 1. Controller mặc định cho Đi bộ / Đứng im
        controllers.add(new AnimationController<>(this, "movement", 5, state -> {
            if (state.isMoving()) {
                state.getController().setAnimation(RawAnimation.begin().thenLoop("walk"));
                return PlayState.CONTINUE;
            }
            state.getController().setAnimation(RawAnimation.begin().thenLoop("idle"));
            return PlayState.CONTINUE;
        }));

        // 2. Controller xử lý hành động tức thời (Ăn cỏ)
        // Controller này sẽ ghi đè lên Controller đi bộ khi được gọi
        controllers.add(new AnimationController<>(this, "action", 5, state -> PlayState.STOP)
                .triggerableAnim("eat", RawAnimation.begin().thenPlay("eat")));
    }
    // --- BẮT TÍN HIỆU ĂN CỎ CỦA VANILLA ---
    @Override
    public void handleStatus(byte status) {
        // Vanilla gửi mã số 10 (status == 10) khi cừu bắt đầu ăn cỏ
        if (status == 10) {
            // Kích hoạt animation "eat" ở trong controller "action"
            this.triggerAnim("action", "eat");
        } else {
            super.handleStatus(status);
        }
    }
    // ---------------------------------------------
    // TƯƠNG TÁC CỦA NGƯỜI CHƠI (CHẶN NHUỘM MÀU)
    // ---------------------------------------------
    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
        ItemStack itemStack = player.getStackInHand(hand);

        // Kiểm tra xem món đồ người chơi đang cầm có phải là Thuốc nhuộm không
        if (itemStack.getItem() instanceof DyeItem) {

            // Trả về PASS để game coi như tương tác này không có tác dụng
            // Người chơi click vào sẽ không có hiện tượng gì xảy ra, cũng không mất thuốc nhuộm
            return ActionResult.PASS;
        }

        // Nếu không phải thuốc nhuộm (ví dụ: Kéo cắt lông, Lúa để nhân giống)
        // Thì vẫn cho phép Vanilla xử lý bình thường
        return super.interactMob(player, hand);
    }
    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return this.cache; }


}