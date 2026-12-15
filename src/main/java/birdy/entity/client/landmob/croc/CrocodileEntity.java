package birdy.entity.client.landmob.croc;

import birdy.entity.ModEntities;

import birdy.entity.client.landmob.chicken.ChickEntity;
import birdy.entity.client.landmob.chicken.HenEntity;
import birdy.entity.client.landmob.chicken.RoosterEntity;
import birdy.entity.client.landmob.cow.CustomCowEntity;
import birdy.entity.client.landmob.duck.DuckEntity;
import birdy.entity.client.landmob.pig.CustomPigEntity;
import birdy.entity.client.landmob.sheep.CustomSheepEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.control.MoveControl;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.ai.pathing.AmphibiousSwimNavigation;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.FishEntity;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.entity.passive.RabbitEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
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

public class CrocodileEntity extends HostileEntity implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    // Trạng thái đòn xoay (spin) và đòn cắn (bite) đồng bộ Client-Server để chạy animation chính xác
    private static final TrackedData<Boolean> SPINNING = DataTracker.registerData(CrocodileEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> BITING = DataTracker.registerData(CrocodileEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    // Đồng bộ ID của 2 hitbox phụ (đầu và đuôi) giữa Server và Client
    private static final TrackedData<Integer> HEAD_PART_ID = DataTracker.registerData(CrocodileEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> TAIL_PART_ID = DataTracker.registerData(CrocodileEntity.class, TrackedDataHandlerRegistry.INTEGER);

    @Nullable
    public CrocodilePartEntity headPart;
    @Nullable
    public CrocodilePartEntity tailPart;

    // Khai báo sẵn các RawAnimation để tối ưu hiệu năng và so khớp trạng thái GeckoLib
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation RUN_ANIM = RawAnimation.begin().thenLoop("run");
    private static final RawAnimation SWIM_ANIM = RawAnimation.begin().thenLoop("swim");
    private static final RawAnimation ATTACK_ANIM = RawAnimation.begin().thenPlay("attack");
    private static final RawAnimation SPIN_ANIM = RawAnimation.begin().thenLoop("spin");

    // Đòn xoay (Death Roll)
    private int spinAttackTicks = 0;
    private int spinCooldown = 0;
    private int jumpEscapeCount = 0;
    @Nullable
    private LivingEntity rollingTarget = null;

    // Đòn cắn thông thường (Bite Attack): Dài 0.5s (10 ticks), gây sát thương ở 0.25s (tick 5)
    private int biteTicks = 0;
    private boolean hasDealtBiteDamage = false;
    @Nullable
    private LivingEntity biteTarget = null;

    // Giới hạn săn mồi theo ngày trong game (24000 ticks mỗi ngày)
    private int dailyHuntsCount = 0;
    private int dailyHuntLimit = 2; // 2 - 3 con mỗi ngày
    private long lastHuntDay = -1L;
    private int huntCooldown = 0;

    public CrocodileEntity(EntityType<? extends HostileEntity> entityType, World world) {
        super(entityType, world);
        this.moveControl = new CrocMoveControl(this);
        this.setPathfindingPenalty(PathNodeType.WATER, 0.0F);
        this.setPathfindingPenalty(PathNodeType.WATER_BORDER, 0.0F);
    }

    public static DefaultAttributeContainer.Builder setAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 30.0D)
                .add(EntityAttributes.GENERIC_ARMOR, 5.0D)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 7.0D)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.20D)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.3D)
                .add(EntityAttributes.GENERIC_STEP_HEIGHT, 1.0D);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(SPINNING, false);
        builder.add(BITING, false);
        builder.add(HEAD_PART_ID, -1);
        builder.add(TAIL_PART_ID, -1);
    }

    public boolean isSpinning() {
        return this.dataTracker.get(SPINNING);
    }

    public void setSpinning(boolean spinning) {
        this.dataTracker.set(SPINNING, spinning);
    }

    public boolean isBiting() {
        return this.dataTracker.get(BITING);
    }

    public void setBiting(boolean biting) {
        this.dataTracker.set(BITING, biting);
    }

    public int getSpinCooldown() {
        return this.spinCooldown;
    }

    public boolean isDailyHuntingLimitReached() {
        return this.dailyHuntsCount >= this.dailyHuntLimit || this.huntCooldown > 0;
    }

    @Nullable
    public LivingEntity getRollingTarget() {
        return this.rollingTarget;
    }

    @Override
    public boolean isInAttackRange(LivingEntity target) {
        double reach = this.getWidth() + target.getWidth() + 1.2D;
        return this.squaredDistanceTo(target) <= reach * reach;
    }

    @Override
    protected EntityNavigation createNavigation(World world) {
        return new CrocSwimNavigation(this, world);
    }

    static class CrocSwimNavigation extends AmphibiousSwimNavigation {
        public CrocSwimNavigation(CrocodileEntity croc, World world) {
            super(croc, world);
        }

        @Override
        public boolean canJumpToNext(PathNodeType nodeType) {
            return nodeType != PathNodeType.WATER_BORDER && super.canJumpToNext(nodeType);
        }
    }

    // Bộ điều khiển di chuyển mượt mà dưới nước, không làm cá sấu bị nhảy/bật lên không trung
    static class CrocMoveControl extends MoveControl {
        private final CrocodileEntity croc;

        public CrocMoveControl(CrocodileEntity croc) {
            super(croc);
            this.croc = croc;
        }

        @Override
        public void tick() {
            if (this.croc.isTouchingWater()) {
                if (this.state == State.MOVE_TO && !this.croc.getNavigation().isIdle()) {
                    double dx = this.targetX - this.croc.getX();
                    double dy = this.targetY - this.croc.getY();
                    double dz = this.targetZ - this.croc.getZ();
                    double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (dist < 1.0E-5) {
                        this.croc.setMovementSpeed(0.0F);
                        return;
                    }

                    // Quay mượt mà theo góc yaw
                    float targetYaw = (float)(MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
                    this.croc.setYaw(this.wrapDegrees(this.croc.getYaw(), targetYaw, 10.0F));
                    this.croc.bodyYaw = this.croc.getYaw();
                    this.croc.headYaw = this.croc.getYaw();

                    // Điều chỉnh góc ngẩng pitch khi bơi lặn
                    float targetPitch = (float)(-(MathHelper.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * (180.0 / Math.PI)));
                    this.croc.setPitch(this.wrapDegrees(this.croc.getPitch(), targetPitch, 10.0F));

                    // Tốc độ bơi vừa phải (x1.15 khi săn mồi, x0.8 khi đi dạo)
                    float baseSpeed = (float) this.croc.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED);
                    float speedMultiplier = this.croc.getTarget() != null ? 1.15F : 0.8F;
                    this.croc.setMovementSpeed(baseSpeed * speedMultiplier);

                    // Thay đổi độ sâu khi lặn đuổi mục tiêu
                    if (Math.abs(dy) > 0.18) {
                        this.croc.setVelocity(this.croc.getVelocity().add(0.0, Math.signum(dy) * 0.025D, 0.0));
                    }
                } else {
                    this.croc.setMovementSpeed(0.0F);
                }
            } else {
                super.tick();
            }
        }
    }

    @Override
    protected void initGoals() {
        // Tấn công cận chiến có animation cắn và đòn xoay
        this.goalSelector.add(1, new CrocodileAttackGoal(this, 1.25D, false));

        // Đi dạo chậm rãi trên cạn / bơi dạo dưới nước
        this.goalSelector.add(2, new WanderAroundFarGoal(this, 0.8D));
        this.goalSelector.add(3, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        this.goalSelector.add(4, new LookAroundGoal(this));

        // MỤC TIÊU TẤN CÔNG
        this.targetSelector.add(1, new RevengeGoal(this));
        // 1. Quái hostile tấn công người chơi
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
        // 2. Săn cừu, bò, gà, vịt, heo, thỏ (giới hạn số lượng mỗi ngày)
        this.targetSelector.add(3, new ActiveTargetGoal<>(this, AnimalEntity.class, 10, true, false, entity -> {
            if (this.isDailyHuntingLimitReached()) return false;
            if (entity instanceof CrocodileEntity) return false;
            return entity instanceof SheepEntity
                    || entity instanceof CustomSheepEntity
                    || entity instanceof CowEntity
                    || entity instanceof CustomCowEntity
                    || entity instanceof ChickenEntity
                    || entity instanceof HenEntity
                    || entity instanceof RoosterEntity
                    || entity instanceof ChickEntity
                    || entity instanceof DuckEntity
                    || entity instanceof PigEntity
                    || entity instanceof CustomPigEntity
                    || entity instanceof RabbitEntity;
        }));
        // 3. Săn các loại cá nước ngọt bơi gần (cũng chịu giới hạn săn mỗi ngày)
        this.targetSelector.add(4, new ActiveTargetGoal<>(this, FishEntity.class, 20, true, false, entity -> {
            return !this.isDailyHuntingLimitReached();
        }));
    }

    // ================= DI CHUYỂN DƯỚI NƯỚC (BƠI TỐC ĐỘ VỪA PHẢI & MƯỢT MÀ) =================
    @Override
    public void travel(Vec3d movementInput) {
        if (this.isLogicalSideForUpdatingMovement() && this.isTouchingWater()) {
            float speed = this.getTarget() != null ? 0.065F : 0.038F;

            this.updateVelocity(speed, movementInput);
            this.move(MovementType.SELF, this.getVelocity());

            Vec3d vel = this.getVelocity();

            // TRIỆT TIÊU BẬT NẢY: Khi cá sấu ở mặt nước (chạm nước nhưng không chìm ngập hoàn toàn),
            // nếu có bất kỳ lực hướng lên (vel.y > 0), lập tức triệt tiêu về 0.0 để giữ cá sấu lướt phẳng trên mặt nước!
            if (!this.isSubmergedIn(FluidTags.WATER) && vel.y > 0.0) {
                vel = new Vec3d(vel.x, 0.0, vel.z);
            }

            // Nếu chìm sâu dưới nước và không có mục tiêu đuổi theo -> từ từ nổi nhẹ lên mặt nước
            if (this.isSubmergedIn(FluidTags.WATER) && this.getTarget() == null) {
                vel = vel.add(0.0, 0.008D, 0.0);
            }

            this.setVelocity(vel.multiply(0.85D));
            this.updateLimbs(false);
        } else {
            super.travel(movementInput);
        }
    }

    @Override
    public int getNextAirUnderwater(int air) {
        return air;
    }

    @Override
    public int getMaxAir() {
        return 6000;
    }

    // ================= CƠ CHẾ ĐÒN ĐÁNH & ĐÒN XOAY (DEATH ROLL) =================

    static class CrocodileAttackGoal extends MeleeAttackGoal {
        private final CrocodileEntity croc;

        public CrocodileAttackGoal(CrocodileEntity croc, double speed, boolean pauseWhenMobIdle) {
            super(croc, speed, pauseWhenMobIdle);
            this.croc = croc;
        }

        @Override
        public boolean canStart() {
            return !this.croc.isSpinning() && !this.croc.isBiting() && super.canStart();
        }

        @Override
        public boolean shouldContinue() {
            return !this.croc.isSpinning() && super.shouldContinue();
        }

        @Override
        protected void attack(LivingEntity target) {
            if (this.canAttack(target) && !this.croc.isSpinning() && !this.croc.isBiting()) {
                this.resetCooldown();
                if (this.croc.getSpinCooldown() <= 0 && this.croc.getRandom().nextFloat() < 0.20F) {
                    this.croc.startSpinAttack(target);
                } else {
                    this.croc.startBiteAttack(target);
                }
            }
        }
    }

    @Override
    public boolean tryAttack(Entity target) {
        if (this.isSpinning() || this.isBiting()) {
            return false;
        }

        if (target instanceof LivingEntity livingTarget) {
            if (this.spinCooldown <= 0 && this.random.nextFloat() < 0.20F) {
                this.startSpinAttack(livingTarget);
                return true;
            } else {
                this.startBiteAttack(livingTarget);
                return true;
            }
        }

        return super.tryAttack(target);
    }

    // Bắt đầu đòn cắn thông thường (Dài 0.5s = 10 ticks, gây sát thương ở tick 5 = 0.25s)
    public void startBiteAttack(LivingEntity target) {
        this.biteTarget = target;
        this.biteTicks = 10;
        this.hasDealtBiteDamage = false;
        this.setBiting(true);
        this.triggerAnim("attack_spin", "attack");
        this.getLookControl().lookAt(target, 30.0F, 30.0F);
    }

    public void startSpinAttack(LivingEntity target) {
        this.rollingTarget = target;
        this.setSpinning(true);
        this.spinAttackTicks = 0;
        this.jumpEscapeCount = 0;
        this.spinCooldown = 100;

        target.startRiding(this, true);

        this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_RAVAGER_ROAR, this.getSoundCategory(), 1.0F, 1.4F);

        if (target instanceof ServerPlayerEntity player) {
            player.sendMessage(Text.literal("§c§lBỊ KHÓA ĐÒN XOAY! §eSpam [SPACE/NHẢY] để thoát! (0/5)"), true);
        }
    }

    public void onPlayerEscapeJump(ServerPlayerEntity player) {
        if (!this.isSpinning() || this.rollingTarget != player) {
            return;
        }

        this.jumpEscapeCount++;

        this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, this.getSoundCategory(), 0.8F, 1.3F);

        if (this.jumpEscapeCount >= 5) {
            this.stopSpinAttack(true);
            player.sendMessage(Text.literal("§a§lBẠN ĐÃ THOÁT KHỎI CÁ SẤU!"), true);
        } else {
            player.sendMessage(Text.literal("§e§lĐANG VÙNG VẪY! (" + this.jumpEscapeCount + "/5)"), true);
        }
    }

    public void stopSpinAttack(boolean escaped) {
        this.setSpinning(false);
        this.spinAttackTicks = 0;
        LivingEntity target = this.rollingTarget;
        this.rollingTarget = null;
        this.spinCooldown = escaped ? 120 : 60;

        if (target != null && target.getVehicle() == this) {
            target.stopRiding();
            if (escaped) {
                Vec3d push = target.getPos().subtract(this.getPos()).normalize().multiply(0.7).add(0, 0.35, 0);
                target.setVelocity(push);
                target.velocityModified = true;
            }
        }
    }

    @Override
    public void tick() {
        super.tick();

        if (this.spinCooldown > 0) {
            this.spinCooldown--;
        }
        if (this.huntCooldown > 0) {
            this.huntCooldown--;
        }

        if (!this.getWorld().isClient()) {
            // Kiểm tra chu kỳ ngày mới (24000 ticks mỗi ngày)
            long currentDay = this.getWorld().getTimeOfDay() / 24000L;
            if (currentDay != this.lastHuntDay) {
                this.lastHuntDay = currentDay;
                this.dailyHuntsCount = 0;
                this.dailyHuntLimit = 2 + this.random.nextInt(2); // 2 hoặc 3 con mỗi ngày
            }

            // Xử lý đòn cắn thông thường (Bite Attack): gây sát thương ở 0.25s (tick 5)
            if (this.isBiting()) {
                this.biteTicks--;

                if (this.biteTarget != null && this.biteTarget.isAlive()) {
                    this.getLookControl().lookAt(this.biteTarget, 30.0F, 30.0F);
                }

                // Gây sát thương tại giây thứ 0.25 (khi đếm lùi còn 5 ticks)
                if (this.biteTicks == 5 && !this.hasDealtBiteDamage) {
                    this.hasDealtBiteDamage = true;
                    if (this.biteTarget != null && this.biteTarget.isAlive() && this.isInAttackRange(this.biteTarget)) {
                        float damage = (float) this.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE);
                        boolean damaged = this.biteTarget.damage(this.getDamageSources().mobAttack(this), damage);
                        if (damaged) {
                            this.onAttacking(this.biteTarget);
                            this.biteTarget.takeKnockback(0.3D, MathHelper.sin(this.getYaw() * 0.017453292F), -MathHelper.cos(this.getYaw() * 0.017453292F));
                        }

                        // Âm thanh đớp trúng
                        this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(),
                                SoundEvents.ENTITY_FOX_BITE, this.getSoundCategory(), 1.2F, 0.8F);
                    } else {
                        // Đớp hụt
                        this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(),
                                SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, this.getSoundCategory(), 0.8F, 1.4F);
                    }
                }

                // Kết thúc animation cắn ở 0.5s (tick 0)
                if (this.biteTicks <= 0) {
                    this.setBiting(false);
                    this.biteTarget = null;
                }
            }

            // Xử lý đòn xoay tử thần (Death Roll)
            if (this.isSpinning()) {
                this.spinAttackTicks++;

                if (this.rollingTarget == null || !this.rollingTarget.isAlive() || this.rollingTarget.isRemoved()) {
                    this.stopSpinAttack(false);
                    return;
                }

                if (this.rollingTarget.getVehicle() != this) {
                    this.rollingTarget.startRiding(this, true);
                }

                this.getNavigation().stop();
                this.setVelocity(this.getVelocity().multiply(0.2D, 1.0D, 0.2D));

                // Trừ máu liên tục mỗi 10 tick (0.5s = 1 vòng xoay anim)
                if (this.spinAttackTicks % 10 == 0) {
                    this.rollingTarget.damage(this.getDamageSources().mobAttack(this), 3.5F);

                    this.getWorld().playSound(null, this.getX(), this.getY(), this.getZ(),
                            this.isTouchingWater() ? SoundEvents.ENTITY_GENERIC_SPLASH : SoundEvents.ENTITY_PLAYER_HURT,
                            this.getSoundCategory(), 1.0F, 0.8F);

                    if (this.isTouchingWater() && this.getWorld() instanceof ServerWorld serverWorld) {
                        serverWorld.spawnParticles(ParticleTypes.SPLASH, this.getX(), this.getY() + 0.3, this.getZ(),
                                15, 0.5, 0.2, 0.5, 0.1);
                    }
                }

                int maxDuration = (this.rollingTarget instanceof PlayerEntity) ? 100 : 70;
                if (this.spinAttackTicks >= maxDuration) {
                    this.stopSpinAttack(false);
                }
            }
        }

        // Cập nhật vị trí của 2 hitbox phụ (đầu và đuôi) theo thân cá sấu trên cả client & server
        this.updateParts();
    }

    private void updateParts() {
        if (!this.getWorld().isClient()) {
            if (this.headPart == null || this.headPart.isRemoved()) {
                this.headPart = new CrocodilePartEntity(ModEntities.CROCODILE_HEAD_PART, this.getWorld(), this, "head");
                this.getWorld().spawnEntity(this.headPart);
                this.dataTracker.set(HEAD_PART_ID, this.headPart.getId());
            }
            if (this.tailPart == null || this.tailPart.isRemoved()) {
                this.tailPart = new CrocodilePartEntity(ModEntities.CROCODILE_TAIL_PART, this.getWorld(), this, "tail");
                this.getWorld().spawnEntity(this.tailPart);
                this.dataTracker.set(TAIL_PART_ID, this.tailPart.getId());
            }
        } else {
            if (this.headPart == null || this.headPart.isRemoved()) {
                int id = this.dataTracker.get(HEAD_PART_ID);
                if (id > 0) {
                    Entity entity = this.getWorld().getEntityById(id);
                    if (entity instanceof CrocodilePartEntity part) {
                        this.headPart = part;
                        this.headPart.setOwner(this);
                    }
                }
            }
            if (this.tailPart == null || this.tailPart.isRemoved()) {
                int id = this.dataTracker.get(TAIL_PART_ID);
                if (id > 0) {
                    Entity entity = this.getWorld().getEntityById(id);
                    if (entity instanceof CrocodilePartEntity part) {
                        this.tailPart = part;
                        this.tailPart.setOwner(this);
                    }
                }
            }
        }

        Vec3d forward = Vec3d.fromPolar(0, this.getBodyYaw());
        if (this.headPart != null && !this.headPart.isRemoved()) {
            this.movePart(this.headPart, this.getX() + forward.x * 1.35D, this.getY(), this.getZ() + forward.z * 1.35D);
        }
        if (this.tailPart != null && !this.tailPart.isRemoved()) {
            this.movePart(this.tailPart, this.getX() - forward.x * 1.35D, this.getY(), this.getZ() - forward.z * 1.35D);
        }
    }

    private void movePart(CrocodilePartEntity part, double x, double y, double z) {
        part.lastRenderX = part.getX();
        part.lastRenderY = part.getY();
        part.lastRenderZ = part.getZ();
        part.prevX = part.getX();
        part.prevY = part.getY();
        part.prevZ = part.getZ();
        part.setPosition(x, y, z);
        part.setYaw(this.getYaw());
        part.setPitch(this.getPitch());
    }

    @Override
    public boolean isPartOf(Entity entity) {
        return this == entity || entity == this.headPart || entity == this.tailPart;
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (this.headPart != null && !this.headPart.isRemoved()) {
            this.headPart.discard();
        }
        if (this.tailPart != null && !this.tailPart.isRemoved()) {
            this.tailPart.discard();
        }
    }

    @Override
    public boolean onKilledOther(ServerWorld world, LivingEntity other) {
        boolean result = super.onKilledOther(world, other);
        if (other instanceof AnimalEntity || other instanceof FishEntity) {
            this.dailyHuntsCount++;
            // Tiêu hóa thức ăn: nghỉ săn trong khoảng 2 phút (2400 ticks)
            this.huntCooldown = 2400 + this.random.nextInt(1200);
            if (this.isDailyHuntingLimitReached()) {
                if (this.getTarget() instanceof AnimalEntity || this.getTarget() instanceof FishEntity) {
                    this.setTarget(null);
                }
            }
        }
        return result;
    }

    @Override
    protected void updatePassengerPosition(Entity passenger, PositionUpdater positionUpdater) {
        if (passenger == this.rollingTarget) {
            // Dịch con mồi về phía trước (1.55) và xuống dưới (-0.22) để nằm đúng trong hàm cá sấu
            Vec3d look = Vec3d.fromPolar(0, this.getYaw()).multiply(1.55);
            positionUpdater.accept(passenger, this.getX() + look.x, this.getY() - 0.22, this.getZ() + look.z);
        } else {
            super.updatePassengerPosition(passenger, positionUpdater);
        }
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return this.isSpinning() && passenger == this.rollingTarget;
    }

    @Override
    public void onDeath(DamageSource damageSource) {
        if (this.isSpinning()) {
            this.stopSpinAttack(true);
        }
        if (this.headPart != null && !this.headPart.isRemoved()) {
            this.headPart.discard();
        }
        if (this.tailPart != null && !this.tailPart.isRemoved()) {
            this.tailPart.discard();
        }
        super.onDeath(damageSource);

        if (!this.getWorld().isClient()) {
            int fishCount = 1 + this.random.nextInt(2);
            Item fishItem = this.isOnFire() ? Items.COOKED_COD : Items.COD;
            this.dropStack(new ItemStack(fishItem, fishCount));

            int boneCount = 1 + this.random.nextInt(3);
            this.dropStack(new ItemStack(Items.BONE, boneCount));
        }
    }

    // ================= SPAWN RULE =================
    public static boolean canCrocodileSpawn(EntityType<CrocodileEntity> type, ServerWorldAccess world, SpawnReason spawnReason, BlockPos pos, Random random) {
        BlockState state = world.getBlockState(pos);
        BlockState stateDown = world.getBlockState(pos.down());

        boolean isWater = state.isOf(Blocks.WATER) || state.getFluidState().isIn(FluidTags.WATER);
        boolean isOnValidGround = stateDown.isIn(BlockTags.ANIMALS_SPAWNABLE_ON)
                || stateDown.isOf(Blocks.MUD)
                || stateDown.isOf(Blocks.MUDDY_MANGROVE_ROOTS)
                || stateDown.isOf(Blocks.SAND)
                || stateDown.isOf(Blocks.GRAVEL)
                || stateDown.isOf(Blocks.CLAY);

        return (isWater || isOnValidGround) && world.getBaseLightLevel(pos, 0) > -1;
    }

    // ================= ANIMATION REGISTRATION =================
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // Controller 1: Di chuyển (walk, run, swim)
        controllers.add(new AnimationController<>(this, "movement", 4, state -> {
            if (this.isSpinning() || this.isBiting()) {
                return PlayState.STOP;
            }
            if (this.isTouchingWater()) {
                if (state.isMoving() || this.getVelocity().horizontalLengthSquared() > 0.001) {
                    state.getController().setAnimation(SWIM_ANIM);
                    return PlayState.CONTINUE;
                }
                return PlayState.STOP;
            }
            if (state.isMoving()) {
                if (state.getLimbSwingAmount() > 0.65F || this.isSprinting() || (this.getTarget() != null && this.getVelocity().horizontalLengthSquared() > 0.03)) {
                    state.getController().setAnimation(RUN_ANIM);
                } else {
                    state.getController().setAnimation(WALK_ANIM);
                }
                return PlayState.CONTINUE;
            }
            return PlayState.STOP;
        }));

        // Controller 2: Tấn công (attack) và Đòn xoay tử thần (spin)
        // Dùng triggerableAnim kết hợp forceAnimationReset để đảm bảo anim attack phát 100% mọi đòn cắn
        controllers.add(new AnimationController<>(this, "attack_spin", 1, state -> {
            if (this.isSpinning()) {
                state.getController().setAnimation(SPIN_ANIM);
                return PlayState.CONTINUE;
            }
            if (this.isBiting()) {
                state.getController().setAnimation(RawAnimation.begin().thenPlay("attack"));
                return PlayState.CONTINUE;
            }
            state.getController().forceAnimationReset();
            return PlayState.STOP;
        }).triggerableAnim("attack", RawAnimation.begin().thenPlay("attack")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    // ================= SOUNDS =================
    @Override
    public int getMinAmbientSoundDelay() {
        return 160;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_RAVAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_RAVAGER_DEATH;
    }

    @Override
    protected SoundEvent getSwimSound() {
        return SoundEvents.ENTITY_TURTLE_SWIM;
    }

    @Override
    public float getSoundPitch() {
        return 0.7F;
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("IsSpinning", this.isSpinning());
        nbt.putBoolean("IsBiting", this.isBiting());
        nbt.putInt("SpinCooldown", this.spinCooldown);
        nbt.putInt("DailyHuntsCount", this.dailyHuntsCount);
        nbt.putInt("DailyHuntLimit", this.dailyHuntLimit);
        nbt.putLong("LastHuntDay", this.lastHuntDay);
        nbt.putInt("HuntCooldown", this.huntCooldown);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.setSpinning(nbt.getBoolean("IsSpinning"));
        this.setBiting(nbt.getBoolean("IsBiting"));
        this.spinCooldown = nbt.getInt("SpinCooldown");
        this.dailyHuntsCount = nbt.getInt("DailyHuntsCount");
        if (nbt.contains("DailyHuntLimit")) {
            this.dailyHuntLimit = nbt.getInt("DailyHuntLimit");
        }
        this.lastHuntDay = nbt.getLong("LastHuntDay");
        this.huntCooldown = nbt.getInt("HuntCooldown");
    }
}
