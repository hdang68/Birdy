package birdy.entity.client.bird.eagle;

import birdy.sound.ModSounds;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.control.FlightMoveControl;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.ai.pathing.BirdNavigation;
import net.minecraft.entity.ai.pathing.EntityNavigation;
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

public class EagleEntity extends AnimalEntity implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private static final TrackedData<Boolean> SWOOPING = DataTracker.registerData(EagleEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    public LivingEntity provokedTarget = null;

    // BIẾN COOLDOWN: Quản lý thời gian nghỉ đi săn
    private int huntCooldown = 0;

    public EagleEntity(EntityType<? extends AnimalEntity> entityType, World world) {
        super(entityType, world);
        this.moveControl = new FlightMoveControl(this, 90, true);
    }

    // --- CẬP NHẬT COOLDOWN THEO TICK ---
    @Override
    public void tick() {
        super.tick();
        if (this.huntCooldown > 0) {
            this.huntCooldown--;
        }
    }

    public int getHuntCooldown() {
        return this.huntCooldown;
    }

    public void setHuntCooldown(int cooldown) {
        this.huntCooldown = cooldown;
    }

    @Override
    protected EntityNavigation createNavigation(World world) {
        BirdNavigation birdNavigation = new BirdNavigation(this, world);
        birdNavigation.setCanPathThroughDoors(false);
        birdNavigation.setCanSwim(true);
        birdNavigation.setCanEnterOpenDoors(true);
        return birdNavigation;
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
        this.goalSelector.add(1, new EagleDiveAttackGoal(this));
        this.goalSelector.add(2, new EagleWanderGoal(this));

        this.targetSelector.add(1, new ActiveTargetGoal<>(this, LivingEntity.class, 10, false, false, target -> {
            if (target instanceof EagleEntity) return false;

            // 1. NẾU LÀ KẺ ĐỊCH GÂY SỰ TRƯỚC -> TRUY SÁT TỚI CÙNG (Bỏ qua Cooldown)
            if (this.provokedTarget != null && target == this.provokedTarget) {
                return true;
            }

            // 2. NẾU ĐANG NGHỈ NGƠI -> BỎ QUA CON MỒI
            if (this.getHuntCooldown() > 0) return false;

            // 3. KHÔNG TỰ SĂN NGƯỜI CHƠI
            if (target instanceof PlayerEntity) return false;

            // 4. CHỈ SĂN MỒI NHỎ
            float playerHitboxArea = 0.6f * 1.8f;
            float targetHitboxArea = target.getWidth() * target.getHeight();
            return targetHitboxArea < playerHitboxArea;
        }));
    }

    public static DefaultAttributeContainer.Builder setAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 18.0D)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3D)
                .add(EntityAttributes.GENERIC_FLYING_SPEED, 2.5D)
                .add(EntityAttributes.GENERIC_SCALE, 1.7D)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 6.0D)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 50.0D);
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
        return ModSounds.EAGLE_AMBIENT;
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

    private PlayState movementPredicate(AnimationState<EagleEntity> event) {
        if (this.isSwooping()) return PlayState.STOP;

        if (event.isMoving() || !this.isOnGround()) {
            if (!this.isOnGround()) {
                event.getController().setAnimation(RawAnimation.begin().thenLoop("fly"));
            } else {
                event.getController().setAnimation(RawAnimation.begin().thenLoop("walk"));
            }
            return PlayState.CONTINUE;
        }
        event.getController().setAnimation(RawAnimation.begin().thenLoop("idle"));
        return PlayState.CONTINUE;
    }

    private PlayState attackPredicate(AnimationState<EagleEntity> event) {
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
    class EagleWanderGoal extends Goal {
        private final EagleEntity eagle;
        private int updateTimer;

        public EagleWanderGoal(EagleEntity eagle) {
            this.eagle = eagle;
            this.setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            return !this.eagle.isSwooping() && this.eagle.getTarget() == null;
        }

        @Override
        public boolean shouldContinue() {
            return this.eagle.getTarget() == null;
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
                this.updateTimer = 20 + this.eagle.getRandom().nextInt(20);
            }
            Vec3d lookVec = this.eagle.getRotationVec(1.0F);
            Vec3d currentVel = this.eagle.getVelocity();
            if (currentVel.horizontalLengthSquared() < 1.5) {
                this.eagle.addVelocity(lookVec.x * 0.08, lookVec.y * 0.05, lookVec.z * 0.08);
            }
        }

        private void setNewFlightPath() {
            Vec3d pos = this.eagle.getPos();
            float yaw = this.eagle.getYaw();
            float rad = yaw * 0.017453292F;
            double forwardX = -Math.sin(rad);
            double forwardZ = Math.cos(rad);
            double angle = (this.eagle.getRandom().nextDouble() - 0.5) * (Math.PI / 2.5);
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            double dx = forwardX * cos - forwardZ * sin;
            double dz = forwardX * sin + forwardZ * cos;

            double distance = 25.0 + this.eagle.getRandom().nextDouble() * 15.0;
            double targetX = pos.x + dx * distance;
            double targetZ = pos.z + dz * distance;
            double targetY = pos.y + (this.eagle.getRandom().nextDouble() * 4 - 2);

            int surfaceY = this.eagle.getWorld().getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING, (int)targetX, (int)targetZ);
            if (targetY < surfaceY + 15) {
                targetY = surfaceY + 15 + this.eagle.getRandom().nextInt(5);
            }
            if (targetY > surfaceY + 30) {
                targetY = surfaceY + 30 - this.eagle.getRandom().nextInt(5);
            }

            this.eagle.getNavigation().startMovingTo(targetX, targetY, targetZ, 3.5D);
            this.eagle.getLookControl().lookAt(targetX, targetY, targetZ, 10.0F, 10.0F);
        }
    }

    // ==========================================
    // AI TẤN CÔNG BỔ NHÀO HIT-AND-RUN (CÓ CHECK VẬT CẢN)
    // ==========================================
    class EagleDiveAttackGoal extends Goal {
        private final EagleEntity eagle;
        private LivingEntity target;
        private int phaseTimer;
        private boolean isDiving;
        private float circleAngle;

        public EagleDiveAttackGoal(EagleEntity eagle) {
            this.eagle = eagle;
            this.setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            LivingEntity activeTarget = this.eagle.getTarget();
            return activeTarget != null && activeTarget.isAlive();
        }

        @Override
        public boolean shouldContinue() {
            LivingEntity activeTarget = this.eagle.getTarget();
            return activeTarget != null && activeTarget.isAlive();
        }

        @Override
        public void start() {
            this.target = this.eagle.getTarget();
            this.phaseTimer = 0;
            this.isDiving = false;
            this.eagle.setSwooping(false);
            this.circleAngle = this.eagle.getRandom().nextFloat() * (float) (Math.PI * 2);
        }

        @Override
        public void stop() {
            if (this.target != null && !this.target.isAlive()) {
                this.eagle.setHuntCooldown(400 + this.eagle.getRandom().nextInt(200));
                if (this.target == this.eagle.provokedTarget) {
                    this.eagle.provokedTarget = null;
                }
            }

            this.target = null;
            this.isDiving = false;
            this.eagle.setSwooping(false);
        }

        @Override
        public void tick() {
            LivingEntity currentTarget = this.eagle.getTarget();
            if (currentTarget == null || !currentTarget.isAlive()) return;

            if (currentTarget != this.target) {
                this.target = currentTarget;
            }

            this.eagle.getLookControl().lookAt(this.target, 35.0F, 35.0F);

            if (!isDiving) {
                this.phaseTimer++;

                this.circleAngle += 0.05f;
                double radius = 10.0;
                double height = 7.0;
                double targetX = this.target.getX() + Math.cos(circleAngle) * radius;
                double targetY = this.target.getY() + height;
                double targetZ = this.target.getZ() + Math.sin(circleAngle) * radius;

                this.eagle.getMoveControl().moveTo(targetX, targetY, targetZ, 1.6D);

                if (this.phaseTimer > 0) {
                    if (this.phaseTimer > 50 + this.eagle.getRandom().nextInt(20) || this.eagle.squaredDistanceTo(this.target) < 16.0) {
                        this.isDiving = true;
                        this.eagle.setSwooping(true);
                    }
                }
            } else {
                // --- KIỂM TRA VẬT CẢN TRÊN ĐƯỜNG LAO (RAYCAST / COLLISION CHECK) ---
                Vec3d currentPos = this.eagle.getPos();
                Vec3d velocity = this.eagle.getVelocity();

                // Quét trước mặt 1 đoạn bằng vận tốc của nó để xem có block rắn (MOTION_BLOCKING) không
                Vec3d checkAheadPos = currentPos.add(velocity.normalize().multiply(1.5));
                net.minecraft.world.BlockView world = this.eagle.getWorld();
                net.minecraft.util.math.BlockPos blockPos = net.minecraft.util.math.BlockPos.ofFloored(checkAheadPos);

                boolean hitObstacle = !world.getBlockState(blockPos).isAir() &&
                        world.getBlockState(blockPos).isOpaqueFullCube(world, blockPos);

                // Nếu đâm vào vật cản hoặc chạm đất trước khi kịp cắn trúng mục tiêu -> Hủy đòn lao, bốc đầu né ra
                if (hitObstacle || this.eagle.isOnGround() || this.phaseTimer > 100) {
                    this.isDiving = false;
                    this.eagle.setSwooping(false);
                    this.phaseTimer = -20; // Cho nghỉ và bay vọt lên né vật cản
                    this.eagle.addVelocity(0, 0.5D, 0); // Bốc đầu bay lên
                    return;
                }

                // --- TIẾP TỤC ĐƯỜNG LAO TỚI MỤC TIÊU ---
                Vec3d targetCenter = this.target.getPos().add(0, this.target.getHeight() * 0.5, 0);
                Vec3d dir = targetCenter.subtract(currentPos);
                double dist = dir.length();

                this.eagle.getMoveControl().moveTo(targetCenter.x, targetCenter.y, targetCenter.z, 3.5D);

                if (dist > 1.2) {
                    Vec3d diveVelocity = dir.normalize().multiply(1.2D);
                    this.eagle.setVelocity(diveVelocity.x, diveVelocity.y, diveVelocity.z);
                }

                if (this.eagle.getBoundingBox().expand(0.8).intersects(this.target.getBoundingBox()) || dist < 1.4) {
                    if (this.eagle.tryAttack(this.target)) {
                        Vec3d currentVel = this.eagle.getVelocity();
                        this.eagle.setVelocity(currentVel.x * 0.5, 0.2D, currentVel.z * 0.5);

                        this.isDiving = false;
                        this.eagle.setSwooping(false);
                        this.phaseTimer = -20; // Cắn trúng -> lùi ra xa
                    }
                }
            }
        }
    }
}