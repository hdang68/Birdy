package birdy.entity.client.landmob.lion;

import birdy.entity.client.landmob.elephant.ElephantEntity;
import birdy.entity.client.landmob.grizzly.GrizzlyBearEntity;
import birdy.entity.client.landmob.tiger.TigerEntity;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.block.BlockState;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class LionEntity extends AnimalEntity implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    // Tạo biến lưu trữ giới tính (True = Đực, False = Cái)
    private static final TrackedData<Boolean> IS_MALE = DataTracker.registerData(LionEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    public LionEntity(EntityType<? extends AnimalEntity> entityType, World world) {
        super(entityType, world);
    }


    public static DefaultAttributeContainer.Builder setAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 25.0D)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 6.0D)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.18f)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.2f)
                .add(EntityAttributes.GENERIC_SCALE, 1.38D);
    }

    // --- PHẦN QUẢN LÝ GIỚI TÍNH VÀ LƯU TRỮ ---
    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(IS_MALE, true); // Mặc định là đực
    }

    public boolean isMale() {
        return this.dataTracker.get(IS_MALE);
    }

    public void setMale(boolean isMale) {
        this.dataTracker.set(IS_MALE, isMale);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("IsMale", this.isMale());
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.setMale(nbt.getBoolean("IsMale"));
    }

    // Cơ chế đảm bảo Spawn theo cặp 1 Đực - 1 Cái
    @Nullable
    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason spawnReason, @Nullable EntityData entityData) {
        if (entityData instanceof LionGroupData groupData) {
            // Nếu con trước đó là Đực, con này sẽ là Cái (và ngược lại)
            this.setMale(!groupData.firstWasMale);
        } else {
            // Lần đầu tiên spawn, random 50/50 là Đực hay Cái
            boolean isMale = this.random.nextBoolean();
            this.setMale(isMale);
            entityData = new LionGroupData(isMale);
        }
        return super.initialize(world, difficulty, spawnReason, entityData);
    }

    // Class phụ để truyền dữ liệu giữa 2 con sư tử lúc vừa được game spawn ra
    public static class LionGroupData extends PassiveEntity.PassiveData {
        public final boolean firstWasMale;
        public LionGroupData(boolean firstWasMale) {
            super(false);
            this.firstWasMale = firstWasMale;
        }
    }
    // Class phụ quản lý AI đi cùng nhau của sư tử
    public static class FollowPartnerGoal extends Goal {
        private final LionEntity lion;
        private LionEntity partner;
        private final double speed;
        private int recalculatePathCooldown;

        public FollowPartnerGoal(LionEntity lion, double speed) {
            this.lion = lion;
            this.speed = speed;
            // BẮT BUỘC bỏ comment dòng này để tránh xung đột với các AI di chuyển khác
            this.setControls(java.util.EnumSet.of(Goal.Control.MOVE, Goal.Control.LOOK));
        }

        @Override
        public boolean canStart() {
            // SỬA LỖI 1: Để tránh 2 con đâm đầu vào nhau, chỉ định 1 giới tính làm "Follower".
            // Ví dụ: Chỉ sư tử cái đi theo sư tử đực. Đực sẽ là Leader tự do đi lại.
            if (this.lion.isMale()) {
                return false;
            }

            // Nếu con sư tử hiện tại đang nhắm vào một mục tiêu (chiến đấu/đi săn), không đi theo bạn đời nữa
            if (this.lion.getTarget() != null) {
                return false;
            }

            // Tìm sư tử đực trong phạm vi 16 block xung quanh
            java.util.List<LionEntity> list = this.lion.getWorld().getEntitiesByClass(
                    LionEntity.class,
                    this.lion.getBoundingBox().expand(16.0D),
                    entity -> entity != this.lion && entity.isMale() // Tìm con đực
            );

            if (list.isEmpty()) {
                return false;
            }

            // Chọn con đầu tiên thỏa mãn điều kiện làm bạn đời để đi theo
            this.partner = list.get(0);
            return true;
        }

        @Override
        public boolean shouldContinue() {
            if (!this.partner.isAlive()) {
                return false;
            }
            // Dừng đi theo nếu đang bận chiến đấu
            if (this.lion.getTarget() != null) {
                return false;
            }

            double squaredDistance = this.lion.squaredDistanceTo(this.partner);
            // Tiếp tục đi theo nếu khoảng cách lớn hơn 25 (5 block) và nhỏ hơn 256 (16 block)
            return squaredDistance >= 25.0D && squaredDistance <= 256.0D;
        }

        @Override
        public void start() {
            this.recalculatePathCooldown = 0;
        }

        // SỬA LỖI 2: THÊM HÀM STOP
        // Khi shouldContinue trả về false (đã tới đủ gần), hàm này sẽ được gọi
        @Override
        public void stop() {
            this.partner = null;
            // Xóa đường đi hiện tại để sư tử lập tức dừng lại, không lao theo quán tính
            this.lion.getNavigation().stop();
        }

        @Override
        public void tick() {
            this.lion.getLookControl().lookAt(this.partner, 10.0F, (float)this.lion.getMaxLookPitchChange());
            if (--this.recalculatePathCooldown <= 0) {
                this.recalculatePathCooldown = 10; // Cập nhật đường đi mỗi 10 tick
                this.lion.getNavigation().startMovingTo(this.partner, this.speed);
            }
        }
    }
    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(1, new PounceAtTargetGoal(this, 0.45F));
        this.goalSelector.add(2, new MeleeAttackGoal(this, 2.1D, false));

        // Thêm Goal đi theo bạn đời vào đây (độ ưu tiên 3)
        this.goalSelector.add(3, new FollowPartnerGoal(this, 1.0D));

        this.goalSelector.add(4, new WanderAroundFarGoal(this, 1.0D));
        this.goalSelector.add(5, new LookAtEntityGoal(this, PlayerEntity.class, 6.0F));
        this.goalSelector.add(6, new LookAroundGoal(this));

        // Lãnh thổ
        this.targetSelector.add(1, new ActiveTargetGoal<>(this, PlayerEntity.class, 10, true, false, entity -> {
            return this.squaredDistanceTo(entity) <= 200.0D;
        }));
        this.targetSelector.add(2, new RevengeGoal(this));

        // Đi săn có Cooldown (Săn tất cả các loài thuộc lớp AnimalEntity)
        this.targetSelector.add(3, new ActiveTargetGoal<>(this, AnimalEntity.class, 10, true, false, entity -> {
            return !(entity instanceof LionEntity)
                    && !(entity instanceof TigerEntity)
                    && !(entity instanceof PolarBearEntity)
            && !(entity instanceof GrizzlyBearEntity)
            && !(entity instanceof ElephantEntity elephant && !elephant.isBaby());
        }) {
            private int huntCooldown = 0;
            @Override
            public boolean canStart() {
                if (this.huntCooldown > 0) {
                    this.huntCooldown--;
                    return false;
                }
                return super.canStart();
            }
            @Override
            public void start() {
                super.start();
                this.huntCooldown = 3000 + LionEntity.this.getRandom().nextInt(3000);
            }
        });
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement_controller", 5, state -> {
            if (state.isMoving()) {
                if (state.getLimbSwingAmount() > 0.75F) {
                    state.getController().setAnimation(RawAnimation.begin().thenLoop("run"));
                } else {
                    state.getController().setAnimation(RawAnimation.begin().thenLoop("walk"));
                }
                return PlayState.CONTINUE;
            }
            return PlayState.STOP;
        }));

        controllers.add(new AnimationController<>(this, "attack_controller", 5, state -> {
            if (this.handSwinging) {
                state.getController().setAnimation(RawAnimation.begin().thenPlay("attack"));
                return PlayState.CONTINUE;
            }
            return PlayState.STOP;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return stack.isOf(Items.BEEF) || stack.isOf(Items.PORKCHOP);
    }

    @Nullable
    @Override
    public PassiveEntity createChild(ServerWorld world, PassiveEntity entity) {
        return null; // Update bằng ModEntities.LION.create(world) sau khi đăng ký
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return this.getTarget() != null ? SoundEvents.ENTITY_POLAR_BEAR_WARNING : SoundEvents.ENTITY_POLAR_BEAR_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_POLAR_BEAR_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_POLAR_BEAR_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.ENTITY_POLAR_BEAR_STEP, 0.15F, 1.0F);
    }

    @Override
    public float getSoundPitch() {
        if (this.isBaby()) {
            return 1.25F;
        }
        return this.isMale() ? 0.78F : 0.88F;
    }
}