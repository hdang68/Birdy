package birdy.entity.client.bird.vulture;

import birdy.sound.ModSounds;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.control.FlightMoveControl;
import net.minecraft.entity.ai.control.MoveControl;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.ai.pathing.BirdNavigation;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.ai.pathing.MobNavigation;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;

public class VultureEntity extends AnimalEntity implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private static final TrackedData<Boolean> SWOOPING = DataTracker.registerData(VultureEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    public LivingEntity provokedTarget = null;
    private int huntCooldown = 0;

    // KHAI BÁO 2 HỆ THỐNG DI CHUYỂN RIÊNG BIỆT
    private final FlightMoveControl flightMoveControl;
    private final MoveControl groundMoveControl;
    private final BirdNavigation birdNavigation;
    private final MobNavigation groundNavigation;

    public VultureEntity(EntityType<? extends AnimalEntity> entityType, World world) {
        super(entityType, world);

        // Khởi tạo các bộ điều khiển
        this.flightMoveControl = new FlightMoveControl(this, 90, true);
        this.groundMoveControl = new MoveControl(this);

        this.birdNavigation = new BirdNavigation(this, world);
        this.birdNavigation.setCanPathThroughDoors(false);
        this.birdNavigation.setCanSwim(true);
        this.birdNavigation.setCanEnterOpenDoors(true);

        // Mặc định lấy MobNavigation (đi bộ) từ hàm createNavigation
        this.groundNavigation = (MobNavigation) this.getNavigation();
    }
    @Override
    public void onDeath(DamageSource damageSource) {
        super.onDeath(damageSource);
        if (!this.getWorld().isClient()) {
            // Rớt ngẫu nhiên từ 1 đến 2 chiếc lông vũ
            int featherAmount = 1 + this.random.nextInt(2);
            this.dropStack(new ItemStack(Items.FEATHER, featherAmount));
            this.dropStack(new ItemStack(Items.CHICKEN, 1));
        }
    }
    @Override
    protected EntityNavigation createNavigation(World world) {
        // Cấp cho nó hệ thống đi bộ chuẩn của động vật trên cạn
        MobNavigation mobNavigation = new MobNavigation(this, world);
        mobNavigation.setCanPathThroughDoors(false);
        mobNavigation.setCanSwim(true);
        mobNavigation.setCanEnterOpenDoors(true);
        return mobNavigation;
    }

    public boolean shouldFly() {
        if (this.getTarget() != null || this.isSwooping()) {
            return true;
        }
        long time = this.getWorld().getTimeOfDay() % 24000;
        // Mặc định ban ngày có nhu cầu bay, ban đêm đi bộ
        return time >= 9000 && time < 18000;
    }

    @Override
    public void tick() {
        super.tick();

        if (this.huntCooldown > 0) {
            this.huntCooldown--;
        }

        boolean wantsToFly = this.shouldFly();

        if (wantsToFly) {
            if (this.navigation != this.birdNavigation) this.navigation = this.birdNavigation;
            if (this.moveControl != this.flightMoveControl) this.moveControl = this.flightMoveControl;

            // TẮT trọng lực để hệ thống bay tự do xử lý, chống hiện tượng nảy Y liên tục
            this.setNoGravity(true);
        } else {
            // BẬT lại trọng lực để rơi tự nhiên xuống đất
            this.setNoGravity(false);

            // CHỈ kích hoạt AI đi bộ khi chân đã chạm đất hoàn toàn
            if (this.isOnGround()) {
                if (this.navigation != this.groundNavigation) this.navigation = this.groundNavigation;
                if (this.moveControl != this.groundMoveControl) this.moveControl = this.groundMoveControl;
            }
        }
    }

    private PlayState movementPredicate(AnimationState<VultureEntity> event) {
        if (this.isSwooping()) return PlayState.STOP;

        // Dùng hasNoGravity() giúp hoạt ảnh bay không bị giật nháy khi lướt sát mặt đất
        if (this.hasNoGravity() || !this.isOnGround()) {
            event.getController().setAnimation(RawAnimation.begin().thenLoop("fly"));
            return PlayState.CONTINUE;
        }

        if (event.isMoving()) {
            event.getController().setAnimation(RawAnimation.begin().thenLoop("walk"));
            return PlayState.CONTINUE;
        }

        event.getController().setAnimation(RawAnimation.begin().thenLoop("idle"));
        return PlayState.CONTINUE;
    }
    public int getHuntCooldown() {
        return this.huntCooldown;
    }

    public void setHuntCooldown(int cooldown) {
        this.huntCooldown = cooldown;
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(SWOOPING, false);
    }

    public boolean isSwooping() {
        return this.dataTracker.get(SWOOPING);
    }

    public void setSwooping(boolean swooping) {
        this.dataTracker.set(SWOOPING, swooping);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));

        this.goalSelector.add(1, new VultureDiveAttackGoal(this));
        this.goalSelector.add(2, new VultureWanderGoal(this));

        // AI đi bộ dưới đất
        this.goalSelector.add(3, new WanderAroundFarGoal(this, 1.0D));
        this.goalSelector.add(4, new LookAroundGoal(this));

        this.targetSelector.add(1, new ActiveTargetGoal<>(this, LivingEntity.class, 10, false, false, target -> {
            if (target instanceof VultureEntity) return false;

            if (this.provokedTarget != null && target == this.provokedTarget) {
                return true;
            }

            if (this.getHuntCooldown() > 0) return false;
            if (target instanceof PlayerEntity) return false;

            return target.getType().isIn(net.minecraft.registry.tag.EntityTypeTags.UNDEAD);
        }));
    }

    public static DefaultAttributeContainer.Builder setAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 15.0D)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.25D)
                .add(EntityAttributes.GENERIC_FLYING_SPEED, 2D)
                .add(EntityAttributes.GENERIC_SCALE, 2D)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 5.0D)
                .add(EntityAttributes.GENERIC_STEP_HEIGHT, 1.0D)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 60.0D);
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        boolean isDamaged = super.damage(source, amount);
        if (isDamaged && source.getAttacker() instanceof LivingEntity attacker) {
            this.provokedTarget = attacker;
            this.setTarget(attacker);
        }
        return isDamaged;
    }

    @Override
    public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
        return false;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return false;
    }

    @Nullable
    @Override
    public PassiveEntity createChild(ServerWorld world, PassiveEntity entity) {
        return null;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.VULTURE_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_PARROT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_PARROT_DEATH;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 4, this::movementPredicate));
        controllers.add(new AnimationController<>(this, "attack", 2, this::attackPredicate));
    }


    private PlayState attackPredicate(AnimationState<VultureEntity> event) {
        if (this.isSwooping()) {
            event.getController().setAnimation(RawAnimation.begin().thenLoop("attack"));
            return PlayState.CONTINUE;
        }
        return PlayState.STOP;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    // ==========================================
    // AI BAY LƯỢN TỰ NHIÊN
    // ==========================================
    class VultureWanderGoal extends Goal {
        private final VultureEntity vulture;
        private int updateTimer;

        public VultureWanderGoal(VultureEntity vulture) {
            this.vulture = vulture;
            this.setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            return !this.vulture.isSwooping() && this.vulture.getTarget() == null && this.vulture.shouldFly();
        }

        @Override
        public boolean shouldContinue() {
            return this.vulture.getTarget() == null && this.vulture.shouldFly();
        }

        @Override
        public void start() {
            this.updateTimer = 0;
            this.setNewFlightPath();
        }

        @Override
        public void tick() {
            if (this.updateTimer-- <= 0) {
                this.setNewFlightPath();
                this.updateTimer = 20 + this.vulture.getRandom().nextInt(20);
            }

            // KHẮC PHỤC LỖI GIẬT: Chỉ buff tốc độ bay khi THỰC SỰ đang ở trên không
            if (!this.vulture.isOnGround()) {
                Vec3d lookVec = this.vulture.getRotationVec(1.0F);
                Vec3d currentVel = this.vulture.getVelocity();
                if (currentVel.horizontalLengthSquared() < 1.5) {
                    this.vulture.addVelocity(lookVec.x * 0.08, lookVec.y * 0.05, lookVec.z * 0.08);
                }
            } else if (!this.vulture.getNavigation().isIdle()) {
                // Đang dưới đất nhưng AI vừa tìm đường bay -> Nhún đà cất cánh
                this.vulture.addVelocity(0, 0.15D, 0);
            }
        }
        private void setNewFlightPath() {
            Vec3d pos = this.vulture.getPos();
            float yaw = this.vulture.getYaw();
            float rad = yaw * 0.017453292F;
            double forwardX = -Math.sin(rad);
            double forwardZ = Math.cos(rad);
            double angle = (this.vulture.getRandom().nextDouble() - 0.5) * (Math.PI / 2.5);
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            double dx = forwardX * cos - forwardZ * sin;
            double dz = forwardX * sin + forwardZ * cos;

            double distance = 25.0 + this.vulture.getRandom().nextDouble() * 15.0;
            double targetX = pos.x + dx * distance;
            double targetZ = pos.z + dz * distance;
            double targetY = pos.y + (this.vulture.getRandom().nextDouble() * 4 - 2);

            int surfaceY = this.vulture.getWorld().getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING, (int)targetX, (int)targetZ);
            if (targetY < surfaceY + 15) {
                targetY = surfaceY + 15 + this.vulture.getRandom().nextInt(5);
            }
            if (targetY > surfaceY + 30) {
                targetY = surfaceY + 30 - this.vulture.getRandom().nextInt(5);
            }

            this.vulture.getNavigation().startMovingTo(targetX, targetY, targetZ, 3.5D);
            this.vulture.getLookControl().lookAt(targetX, targetY, targetZ, 10.0F, 10.0F);
        }
    }

    // ==========================================
    // AI TẤN CÔNG BỔ NHÀO HIT-AND-RUN
    // ==========================================
    class VultureDiveAttackGoal extends Goal {
        private final VultureEntity vulture;
        private LivingEntity target;
        private int phaseTimer;
        private boolean isDiving;
        private float circleAngle;

        public VultureDiveAttackGoal(VultureEntity vulture) {
            this.vulture = vulture;
            this.setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            LivingEntity activeTarget = this.vulture.getTarget();
            return activeTarget != null && activeTarget.isAlive();
        }

        @Override
        public boolean shouldContinue() {
            LivingEntity activeTarget = this.vulture.getTarget();
            return activeTarget != null && activeTarget.isAlive();
        }

        @Override
        public void start() {
            this.target = this.vulture.getTarget();
            this.phaseTimer = 0;
            this.isDiving = false;
            this.vulture.setSwooping(false);
            this.circleAngle = this.vulture.getRandom().nextFloat() * (float) (Math.PI * 2);
        }

        @Override
        public void stop() {
            if (this.target != null && !this.target.isAlive()) {
                this.vulture.setHuntCooldown(400 + this.vulture.getRandom().nextInt(200));
                if (this.target == this.vulture.provokedTarget) {
                    this.vulture.provokedTarget = null;
                }
            }

            this.target = null;
            this.isDiving = false;
            this.vulture.setSwooping(false);
        }

        @Override
        public void tick() {
            LivingEntity currentTarget = this.vulture.getTarget();
            if (currentTarget == null || !currentTarget.isAlive()) return;

            if (currentTarget != this.target) {
                this.target = currentTarget;
            }

            this.vulture.getLookControl().lookAt(this.target, 35.0F, 35.0F);

            if (!isDiving) {
                this.phaseTimer++;

                this.circleAngle += 0.05f;
                double radius = 10.0;
                double height = 7.0;
                double targetX = this.target.getX() + Math.cos(circleAngle) * radius;
                double targetY = this.target.getY() + height;
                double targetZ = this.target.getZ() + Math.sin(circleAngle) * radius;

                this.vulture.getMoveControl().moveTo(targetX, targetY, targetZ, 1.6D);

                if (this.phaseTimer > 0) {
                    if (this.phaseTimer > 50 + this.vulture.getRandom().nextInt(20) || this.vulture.squaredDistanceTo(this.target) < 16.0) {
                        this.isDiving = true;
                        this.vulture.setSwooping(true);
                    }
                }
            } else {
                Vec3d targetCenter = this.target.getPos().add(0, this.target.getHeight() * 0.5, 0);
                Vec3d dir = targetCenter.subtract(this.vulture.getPos());
                double dist = dir.length();

                this.vulture.getMoveControl().moveTo(targetCenter.x, targetCenter.y, targetCenter.z, 3.5D);

                if (dist > 1.2) {
                    Vec3d diveVelocity = dir.normalize().multiply(1.2D);
                    this.vulture.setVelocity(diveVelocity.x, diveVelocity.y, diveVelocity.z);
                }

                if (this.vulture.getBoundingBox().expand(0.8).intersects(this.target.getBoundingBox()) || dist < 1.4) {
                    if (this.vulture.tryAttack(this.target)) {
                        Vec3d currentVel = this.vulture.getVelocity();
                        this.vulture.setVelocity(currentVel.x * 0.5, 0.2D, currentVel.z * 0.5);

                        this.isDiving = false;
                        this.vulture.setSwooping(false);
                        this.phaseTimer = -20;
                    }
                }

                if (this.vulture.isOnGround() || this.phaseTimer > 100) {
                    this.isDiving = false;
                    this.vulture.setSwooping(false);
                    this.phaseTimer = -20;
                }
            }
        }
    }
}