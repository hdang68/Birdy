package birdy.entity.client.landmob.duck;

import birdy.block.DuckEggBlock;
import birdy.block.ModBlocks;
import birdy.entity.ModEntities;
import birdy.item.ModItems;
import birdy.util.IComfortableAnimal;
import birdy.util.IGenderedAnimal;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.control.MoveControl;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.ai.pathing.AmphibiousSwimNavigation;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameRules;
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

import java.util.EnumSet;

public class DuckEntity extends AnimalEntity implements GeoEntity, IGenderedAnimal {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    // Quản lý giới tính: True = Vịt trống (duck2), False = Vịt mái (duck1)
    private static final TrackedData<Boolean> IS_MALE = DataTracker.registerData(DuckEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    public int customEggLayTime;
    public boolean isCarryingFertilizedEgg = false;
    public BlockPos targetNestPos = null;

    public DuckEntity(EntityType<? extends AnimalEntity> entityType, World world) {
        super(entityType, world);
        this.moveControl = new DuckMoveControl(this);
        this.setPathfindingPenalty(PathNodeType.WATER, 0.0F);
        this.setPathfindingPenalty(PathNodeType.WATER_BORDER, 0.0F);
        this.customEggLayTime = this.random.nextInt(6000) + 6000;
    }

    public static DefaultAttributeContainer.Builder setAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 6.0D)
                .add(EntityAttributes.GENERIC_SCALE, 1.3D)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.22D)
                .add(EntityAttributes.GENERIC_STEP_HEIGHT, 1.0D);
    }

    // ================= GIỚI TÍNH =================
    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(IS_MALE, true);
    }

    @Override
    public boolean isMale() {
        return this.dataTracker.get(IS_MALE);
    }

    public void setMale(boolean isMale) {
        this.dataTracker.set(IS_MALE, isMale);
    }

    @Override
    public Class<? extends AnimalEntity> getSpeciesClass() {
        return DuckEntity.class;
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("IsMale", this.isMale());
        nbt.putInt("EggLayTime", this.customEggLayTime);
        nbt.putBoolean("IsCarryingFertilizedEgg", this.isCarryingFertilizedEgg);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.contains("IsMale")) {
            this.setMale(nbt.getBoolean("IsMale"));
        }
        if (nbt.contains("EggLayTime")) {
            this.customEggLayTime = nbt.getInt("EggLayTime");
        }
        this.isCarryingFertilizedEgg = nbt.getBoolean("IsCarryingFertilizedEgg");
    }

    @Nullable
    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason spawnReason, @Nullable EntityData entityData) {
        if (entityData instanceof DuckGroupData groupData) {
            this.setMale(!groupData.firstWasMale);
        } else {
            boolean isMale = this.random.nextBoolean();
            this.setMale(isMale);
            entityData = new DuckGroupData(isMale);
        }
        return super.initialize(world, difficulty, spawnReason, entityData);
    }

    public static class DuckGroupData extends PassiveEntity.PassiveData {
        public final boolean firstWasMale;

        public DuckGroupData(boolean firstWasMale) {
            super(false);
            this.firstWasMale = firstWasMale;
        }
    }

    // ================= AI GOALS =================
    @Override
    protected void initGoals() {
        this.goalSelector.add(1, new EscapeDangerGoal(this, 1.4D));
        this.goalSelector.add(2, new AnimalMateGoal(this, 1.0D));
        this.goalSelector.add(3, new LayDuckEggInNestGoal(this, 1.0D));
        this.goalSelector.add(4, new TemptGoal(this, 1.0D, DuckEntity::isDuckFood, false));
        this.goalSelector.add(5, new FollowParentGoal(this, 1.1D));
        this.goalSelector.add(6, new WanderAroundFarGoal(this, 1.0D));
        this.goalSelector.add(7, new LookAtEntityGoal(this, PlayerEntity.class, 6.0F));
        this.goalSelector.add(8, new LookAroundGoal(this));
    }

    @Override
    protected EntityNavigation createNavigation(World world) {
        return new DuckSwimNavigation(this, world);
    }

    static class DuckSwimNavigation extends AmphibiousSwimNavigation {
        public DuckSwimNavigation(DuckEntity duck, World world) {
            super(duck, world);
        }

        @Override
        public boolean canJumpToNext(PathNodeType nodeType) {
            return nodeType != PathNodeType.WATER_BORDER && super.canJumpToNext(nodeType);
        }
    }

    // Bộ điều khiển di chuyển mượt mà dưới nước cho vịt: quay mượt và không kích hoạt nhảy búng làm vịt bị nhún
    static class DuckMoveControl extends MoveControl {
        private final DuckEntity duck;

        public DuckMoveControl(DuckEntity duck) {
            super(duck);
            this.duck = duck;
        }

        @Override
        public void tick() {
            if (this.duck.isTouchingWater()) {
                if (this.state == State.MOVE_TO && !this.duck.getNavigation().isIdle()) {
                    double dx = this.targetX - this.duck.getX();
                    double dz = this.targetZ - this.duck.getZ();
                    double distSq = dx * dx + dz * dz;
                    if (distSq < 2.5E-7) {
                        this.duck.setForwardSpeed(0.0F);
                        return;
                    }

                    // Quay mượt mà theo góc yaw khi bơi
                    float targetYaw = (float)(MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
                    this.duck.setYaw(this.wrapDegrees(this.duck.getYaw(), targetYaw, 10.0F));
                    this.duck.bodyYaw = this.duck.getYaw();
                    this.duck.headYaw = this.duck.getYaw();

                    float baseSpeed = (float) this.duck.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED);
                    this.duck.setMovementSpeed(baseSpeed * (float) this.speed);
                } else {
                    this.duck.setMovementSpeed(0.0F);
                    this.duck.setForwardSpeed(0.0F);
                }
            } else {
                super.tick();
            }
        }
    }

    // ================= THỨC ĂN SINH SẢN (HẠT GIỐNG HOẶC CÁ) =================
    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return isDuckFood(stack);
    }

    public static boolean isDuckFood(ItemStack stack) {
        // 1. Hạt giống
        if (stack.isIn(ItemTags.VILLAGER_PLANTABLE_SEEDS)
                || stack.isOf(Items.WHEAT_SEEDS)
                || stack.isOf(Items.BEETROOT_SEEDS)
                || stack.isOf(Items.MELON_SEEDS)
                || stack.isOf(Items.PUMPKIN_SEEDS)
                || stack.isOf(Items.TORCHFLOWER_SEEDS)
                || stack.isOf(Items.PITCHER_POD)) {
            return true;
        }
        // 2. Các loại cá Vanilla & Mod
        if (stack.isIn(ItemTags.FISHES)
                || stack.isOf(Items.COD)
                || stack.isOf(Items.SALMON)
                || stack.isOf(Items.TROPICAL_FISH)
                || stack.isOf(Items.PUFFERFISH)
                || stack.isOf(Items.COOKED_COD)
                || stack.isOf(Items.COOKED_SALMON)
                || stack.isOf(ModItems.RAW_ANCHOVY)
                || stack.isOf(ModItems.RAW_HALIBUT)
                || stack.isOf(ModItems.RAW_GROUPER)
                || stack.isOf(ModItems.RAW_CATFISH)
                || stack.isOf(ModItems.RAW_TROUT)
                || stack.isOf(ModItems.RAW_TILAPIA)
                || stack.isOf(ModItems.RAW_SNAPPER)
                || stack.isOf(ModItems.RAW_PIRANHA)
                || stack.isOf(ModItems.RAW_CRAB)
                || stack.isOf(ModItems.RAW_SHRIMP)) {
            return true;
        }
        return false;
    }

    // ================= SINH SẢN VÀ ĐẺ TRỨNG =================
    @Override
    public void breed(ServerWorld world, AnimalEntity other) {
        if (!this.isMale()) {
            this.isCarryingFertilizedEgg = true;
            this.customEggLayTime = 0;
        } else if (other instanceof DuckEntity duckOther && !duckOther.isMale()) {
            duckOther.isCarryingFertilizedEgg = true;
            duckOther.customEggLayTime = 0;
        }

        this.setBreedingAge(6000);
        other.setBreedingAge(6000);
        this.setLoveTicks(0);
        other.setLoveTicks(0);

        if (world.getGameRules().getBoolean(GameRules.DO_MOB_LOOT)) {
            world.spawnEntity(new ExperienceOrbEntity(world, this.getX(), this.getY(), this.getZ(), this.getRandom().nextInt(7) + 1));
        }
    }

    @Nullable
    @Override
    public PassiveEntity createChild(ServerWorld world, PassiveEntity entity) {
        return null;
    }

    @Override
    public void tickMovement() {
        super.tickMovement();

        // Vỗ cánh lướt rơi chậm khi ở trên không
        Vec3d vec3d = this.getVelocity();
        if (!this.isOnGround() && !this.isTouchingWater() && vec3d.y < 0.0) {
            this.setVelocity(vec3d.multiply(1.0, 0.6, 1.0));
        }

        // Logic đẻ trứng độc lập cho vịt mái trưởng thành
        if (!this.getWorld().isClient() && this.isAlive() && !this.isBaby() && !this.isMale()) {
            if (this.customEggLayTime > 0) {
                this.customEggLayTime--;
            }

            if (this.customEggLayTime == 0) {
                if (this instanceof IComfortableAnimal comfortable && comfortable.getComfortScore() < 60) {
                    // Chưa đủ thoải mái (Comfort < 60) -> hoãn đẻ trứng thêm 10 giây (200 ticks)
                    this.customEggLayTime = 200;
                } else {
                    this.targetNestPos = findValidNestPos(10);
                    if (this.targetNestPos == null) {
                        layEggAt(this.getBlockPos());
                    }
                }
            }
        }
    }

    @Override
    public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
        return false;
    }

    @Override
    public void travel(Vec3d movementInput) {
        if (this.isLogicalSideForUpdatingMovement() && this.isTouchingWater()) {
            this.updateVelocity(this.isBaby() ? 0.04F : 0.055F, movementInput);
            this.move(MovementType.SELF, this.getVelocity());
            Vec3d currentVelocity = this.getVelocity();

            // Xử lý leo bờ khi chạm vật cản phía trước
            if (this.horizontalCollision) {
                Vec3d forward = currentVelocity;
                if (forward.horizontalLengthSquared() < 1.0E-4) {
                    forward = this.getRotationVec(1.0F);
                }
                if (this.doesNotCollide(forward.x, 0.8D, forward.z) || this.doesNotCollide(forward.x, 1.0D, forward.z)) {
                    Vec3d horizDir = new Vec3d(forward.x, 0.0, forward.z).normalize();
                    double pushSpeed = this.isBaby() ? 0.08D : 0.12D;
                    this.setVelocity(horizDir.x * pushSpeed, 0.38D, horizDir.z * pushSpeed);
                    this.updateLimbs(false);
                    return;
                }
            }

            // Xử lý nổi và lướt mượt mà trên mặt nước (triệt tiêu bật nảy/nhún nhún)
            Vec3d vel = currentVelocity;
            double waterHeight = this.getFluidHeight(FluidTags.WATER);
            double targetDepth = this.isBaby() ? 0.12D : 0.20D;

            if (this.isSubmergedIn(FluidTags.WATER)) {
                // Đang bị chìm ngập hoàn toàn -> tạo lực đẩy nổi lên mặt nước
                vel = vel.add(0.0, 0.05D, 0.0);
            } else if (waterHeight > targetDepth) {
                // Đang chìm sâu hơn mức nổi chuẩn một chút -> nổi nhẹ lên
                double diff = waterHeight - targetDepth;
                vel = vel.add(0.0, Math.min(diff * 0.1D, 0.025D), 0.0);
            } else if (waterHeight < 0.06D) {
                // Đang nhô cao hơn mặt nước -> kéo nhẹ xuống để tiếp nước phẳng
                vel = vel.add(0.0, -0.02D, 0.0);
            } else if (vel.y > 0.0) {
                // Khi đã ở mặt nước chuẩn: triệt tiêu toàn bộ lực nảy hướng lên để vịt lướt êm ả, không bị nhún
                vel = new Vec3d(vel.x, 0.0, vel.z);
            }

            this.setVelocity(vel.multiply(0.9D, 0.8D, 0.9D));
            this.updateLimbs(false);
        } else {
            super.travel(movementInput);
        }
    }

    public void layEggAt(BlockPos pos) {
        this.playSound(SoundEvents.ENTITY_CHICKEN_EGG, 1.0F, (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 0.9F);

        BlockState currentState = this.getWorld().getBlockState(pos);
        BlockState eggToLay = ModBlocks.DUCK_EGG_BLOCK.getDefaultState().with(DuckEggBlock.FERTILIZED, this.isCarryingFertilizedEgg);

        if (currentState.isOf(ModBlocks.DUCK_EGG_BLOCK) && currentState.get(DuckEggBlock.EGGS) < 3) {
            this.getWorld().setBlockState(pos, currentState.with(DuckEggBlock.EGGS, currentState.get(DuckEggBlock.EGGS) + 1), 3);
        } else if (eggToLay.canPlaceAt(this.getWorld(), pos)) {
            if (!currentState.isAir()) this.getWorld().breakBlock(pos, true);
            this.getWorld().setBlockState(pos, eggToLay, 3);
        } else if (eggToLay.canPlaceAt(this.getWorld(), pos.up())) {
            if (!this.getWorld().getBlockState(pos.up()).isAir()) this.getWorld().breakBlock(pos.up(), true);
            this.getWorld().setBlockState(pos.up(), eggToLay, 3);
        } else {
            this.dropItem(ModItems.DUCK_EGG);
        }

        this.customEggLayTime = this.random.nextInt(6000) + 6000;
        this.targetNestPos = null;
        this.isCarryingFertilizedEgg = false;
    }

    protected BlockPos findValidNestPos(int radius) {
        net.minecraft.util.math.Box searchBox = new net.minecraft.util.math.Box(this.getBlockPos()).expand(radius, 2.0, radius);
        java.util.List<Entity> allEntities = this.getWorld().getOtherEntities(this, searchBox);

        BlockPos bestPos = null;
        double minDistance = Double.MAX_VALUE;

        for (Entity entity : allEntities) {
            if (entity.getClass().getSimpleName().equals("NestEntity")) {
                BlockPos nestPos = entity.getBlockPos();
                BlockState stateAtNest = this.getWorld().getBlockState(nestPos);

                if (!stateAtNest.isOf(ModBlocks.DUCK_EGG_BLOCK) || stateAtNest.get(DuckEggBlock.EGGS) < 3) {
                    double dist = this.squaredDistanceTo(nestPos.toCenterPos());
                    if (dist < minDistance) {
                        minDistance = dist;
                        bestPos = nestPos;
                    }
                }
            }
        }
        return bestPos;
    }

    // AI: Tìm đường vào ổ đẻ trứng
    static class LayDuckEggInNestGoal extends Goal {
        private final DuckEntity duck;
        private final double speed;
        private int pathingTimer = 0;

        public LayDuckEggInNestGoal(DuckEntity duck, double speed) {
            this.duck = duck;
            this.speed = speed;
            this.setControls(EnumSet.of(Goal.Control.MOVE));
        }

        @Override
        public boolean canStart() {
            return duck.customEggLayTime == 0 && duck.targetNestPos != null;
        }

        @Override
        public void start() {
            duck.getNavigation().startMovingTo(
                    duck.targetNestPos.getX() + 0.5,
                    duck.targetNestPos.getY(),
                    duck.targetNestPos.getZ() + 0.5,
                    this.speed
            );
            this.pathingTimer = 0;
        }

        @Override
        public boolean shouldContinue() {
            return duck.customEggLayTime == 0 && duck.targetNestPos != null && this.pathingTimer < 300;
        }

        @Override
        public void tick() {
            this.pathingTimer++;

            double targetX = duck.targetNestPos.getX() + 0.5;
            double targetY = duck.targetNestPos.getY();
            double targetZ = duck.targetNestPos.getZ() + 0.5;

            double dist = duck.squaredDistanceTo(targetX, targetY, targetZ);

            if (dist < 0.15) {
                duck.layEggAt(duck.targetNestPos);
            } else {
                if (duck.getNavigation().isIdle()) {
                    duck.getMoveControl().moveTo(targetX, targetY, targetZ, this.speed);
                } else if (this.pathingTimer % 20 == 0) {
                    duck.getNavigation().startMovingTo(targetX, targetY, targetZ, this.speed);
                }
            }
        }

        @Override
        public void stop() {
            if (duck.targetNestPos != null && duck.customEggLayTime == 0) {
                duck.layEggAt(duck.targetNestPos);
            }
        }
    }

    // ================= ANIMATION =================
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 4, state -> {
            // Khi ở trên không (không chạm đất và không chạm nước): vỗ cánh (slap / flap)
            if (!this.isOnGround() && !this.isTouchingWater()) {
                if (!this.isBaby()) {
                    state.getController().setAnimation(RawAnimation.begin().thenLoop("flap"));
                    return PlayState.CONTINUE;
                }
            }

            if (state.isMoving()) {
                state.getController().setAnimation(RawAnimation.begin().thenLoop("walk"));
                return PlayState.CONTINUE;
            }

            return PlayState.STOP;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    // ================= SOUNDS =================
    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_CHICKEN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_CHICKEN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_CHICKEN_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.ENTITY_CHICKEN_STEP, 0.15F, 1.0F);
    }

    @Override
    public float getSoundPitch() {
        return this.isBaby() ? 1.35F : 0.85F;
    }

    @Override
    public void onDeath(DamageSource damageSource) {
        super.onDeath(damageSource);

        if (!this.getWorld().isClient() && !this.isBaby()) {
            // 1. Rơi thịt gà (chín nếu chết cháy, sống nếu chết thường): 1 miếng
            if (this.isOnFire()) {
                this.dropStack(new ItemStack(Items.COOKED_CHICKEN, 1));
            } else {
                this.dropStack(new ItemStack(Items.CHICKEN, 1));
            }

            // 2. Rơi từ 0 đến 2 lông gà (như gà Vanilla)
            int featherAmount = this.random.nextInt(3);
            if (featherAmount > 0) {
                this.dropStack(new ItemStack(Items.FEATHER, featherAmount));
            }
        }
    }

    @Override
    protected void dropLoot(DamageSource damageSource, boolean causedByPlayer) {
        // Toàn bộ logic rơi đồ đã được xử lý chuẩn xác trong onDeath()
    }
}
