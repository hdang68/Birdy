package birdy.entity.client.bird;

import birdy.entity.ModEntities;
import birdy.entity.client.nonanimal.ScarecrowEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.control.FlightMoveControl;
import net.minecraft.entity.ai.goal.EscapeDangerGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.pathing.BirdNavigation;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import birdy.sound.ModSounds;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.block.Blocks;
import net.minecraft.world.Heightmap;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.entity.SpawnReason;
import net.minecraft.util.math.random.Random;
public class BirdEntity extends AnimalEntity implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private static final TrackedData<Boolean> PECKING = DataTracker.registerData(BirdEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    private boolean isFlyingState = false;
    private int stateTimer = 0;
    private int peckTimer = 0;

    // Variables for Phantom-like circling
    private BlockPos circleCenter;
    private float orbitRadius = 8.0f;
    private float orbitAngle = 0.0f;

    public BirdEntity(EntityType<? extends AnimalEntity> entityType, World world) {
        super(entityType, world);
        this.moveControl = new FlightMoveControl(this, 20, true);
    }
    public static boolean canBirdSpawn(EntityType<? extends AnimalEntity> type, ServerWorldAccess world, SpawnReason reason, BlockPos pos, Random random) {
        // world.isSkyVisible(pos): Đảm bảo tọa độ đó hoàn toàn lộ thiên, không bị block chặn trên đầu
        return world.isSkyVisible(pos) && AnimalEntity.isValidNaturalSpawn(type, world, reason, pos, random);
    }
    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(1, new EscapeDangerGoal(this, 1.5));
    }
    @Override
    public void onDeath(DamageSource damageSource) {
        super.onDeath(damageSource);
        if (!this.getWorld().isClient()) {
            // Rớt ngẫu nhiên từ 1 đến 2 chiếc lông vũ
            int featherAmount =  this.random.nextInt(2);
            this.dropStack(new ItemStack(Items.FEATHER, featherAmount));
        }
    }
    @Override
    protected EntityNavigation createNavigation(World world) {
        BirdNavigation birdNavigation = new BirdNavigation(this, world);
        birdNavigation.setCanPathThroughDoors(false);
        birdNavigation.setCanSwim(true);
        birdNavigation.setCanEnterOpenDoors(true);
        return birdNavigation;
    }

    public static DefaultAttributeContainer.Builder createBirdAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 6.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.25)
                .add(EntityAttributes.GENERIC_FLYING_SPEED, 0.8); // Giảm tốc độ bay để lượn mượt hơn
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(PECKING, false);
    }

    public boolean isPecking() {
        return this.dataTracker.get(PECKING);
    }

    public void setPecking(boolean pecking) {
        this.dataTracker.set(PECKING, pecking);
    }

    @Override
    public int getMinAmbientSoundDelay() {
        return 500;
    }

    @Override
    public void mobTick() {
        super.mobTick();

        // ================= 0. HOẢNG SỢ KHI NGƯỜI CHƠI ĐẾN GẦN =================
        if (!this.getWorld().isClient()) {
            // Quét tìm người chơi xung quanh trong bán kính 8 ô (Tham khảo từ Griffin)
            java.util.List<net.minecraft.entity.player.PlayerEntity> nearbyPlayers = this.getWorld().getEntitiesByClass(
                    net.minecraft.entity.player.PlayerEntity.class,
                    this.getBoundingBox().expand(8.0, 5.0, 8.0),
                    player -> !player.isSpectator() && !player.isCreative()
            );

            for (net.minecraft.entity.player.PlayerEntity player : nearbyPlayers) {
                double distance = this.squaredDistanceTo(player);

                // Mẹo nhỏ: Nếu người chơi đi rón rén (Sneaking/Shift), chim chỉ giật mình khi tới rất gần (4 ô)
                // Nếu đi bộ bình thường, chim giật mình từ khoảng cách 8 ô
                double fearDistance = player.isSneaking() ? 16.0 : 64.0;

                if (distance < fearDistance) {
                    // 1. Cắt ngang hành động mổ dưới đất ngay lập tức
                    if (this.isPecking()) {
                        this.setPecking(false);
                        this.peckTimer = 0;
                    }

                    // 2. Ép buộc chuyển sang trạng thái bay (Cất cánh vút lên)
                    if (!this.isFlyingState) {
                        this.isFlyingState = true;
                        this.stateTimer = 400 + this.random.nextInt(200); // Kéo dài thời gian bay vì đang sợ

                        // Tính toán vector hướng đối diện với người chơi để bay vọt ra xa
                        net.minecraft.util.math.Vec3d fleeDir = this.getPos().subtract(player.getPos()).normalize();

                        // Đặt tâm bay lượn ra xa 15 block và bốc thẳng lên cao 8-12 block
                        this.circleCenter = BlockPos.ofFloored(
                                this.getX() + fleeDir.x * 15.0,
                                this.getY() + 8.0 + this.random.nextInt(5),
                                this.getZ() + fleeDir.z * 15.0
                        );
                        this.orbitRadius = 5.0f + this.random.nextFloat() * 3.0f;
                    }

                    // Chim đã phát hiện 1 người và bỏ chạy, không cần kiểm tra những người khác nữa
                    break;
                }
            }
        }

        // ================= 1. CHUYỂN ĐỔI TRẠNG THÁI NGẪU NHIÊN =================
        // (Giữ nguyên toàn bộ phần code chuyển đổi bay/đậu ở đây)
        if (this.stateTimer <= 0) {
            boolean wantsToFly = this.random.nextFloat() < 0.6f;
            BlockPos surfacePos = this.getWorld().getTopPosition(Heightmap.Type.MOTION_BLOCKING, this.getBlockPos());
            BlockState surfaceState = this.getWorld().getBlockState(surfacePos.down());

            // Sợ bù nhìn thì bắt buộc bay
            net.minecraft.util.math.Box searchBox = this.getBoundingBox().expand(20.0, 25.0, 20.0);
            boolean isNearScarecrow = !this.getWorld().getEntitiesByClass(
                    ScarecrowEntity.class,
                    searchBox,
                    entity -> entity.isAlive()
            ).isEmpty();

            if (isNearScarecrow) {
                wantsToFly = true;
            } else {
                if (this.getType() == ModEntities.RAVEN || this.getType() == ModEntities.SPARROW || this.getType() == ModEntities.SWALLOW) {
                    if (surfaceState.getBlock() instanceof FarmlandBlock) {
                        wantsToFly = this.random.nextFloat() < 0.1f;
                    }
                }
            }

            if (!wantsToFly && this.getType() != ModEntities.KINGFISHER) {
                if (surfaceState.isOf(Blocks.WATER)) {
                    wantsToFly = this.random.nextFloat() < 0.7f;
                }
            }

            if (wantsToFly) {
                this.isFlyingState = true;
                this.stateTimer = 400 + this.random.nextInt(400); // Bay lâu hơn

                // Chọn tâm để bay vòng tròn quanh (cao hơn mặt đất 8-15 block)
                this.circleCenter = surfacePos.up(8 + this.random.nextInt(7));
                this.orbitRadius = 5.0f + this.random.nextFloat() * 8.0f;
                this.orbitAngle = this.random.nextFloat() * (float)Math.PI * 2.0f;

            } else {
                this.isFlyingState = false;
                this.stateTimer = 300 + this.random.nextInt(200);
            }
        }
        this.stateTimer--;

        // --- CƠ CHẾ DI CHUYỂN ---
        if (this.isFlyingState) {
            this.setNoGravity(true);

            if (this.circleCenter != null) {
                // Tăng góc để quay tròn
                this.orbitAngle += 0.05f;

                // Tính tọa độ mục tiêu trên quỹ đạo đường tròn
                double targetX = this.circleCenter.getX() + MathHelper.cos(this.orbitAngle) * this.orbitRadius;
                double targetY = this.circleCenter.getY() + MathHelper.sin(this.orbitAngle * 0.5f) * 2.0; // Lượn lên lượn xuống nhẹ
                double targetZ = this.circleCenter.getZ() + MathHelper.sin(this.orbitAngle) * this.orbitRadius;

                // Thay vì pathfinding phức tạp, kéo vận tốc trực tiếp hướng tới điểm đích (giống Phantom)
                Vec3d targetVec = new Vec3d(targetX - this.getX(), targetY - this.getY(), targetZ - this.getZ());
                if (targetVec.lengthSquared() > 1.0) {
                    targetVec = targetVec.normalize();
                }

                Vec3d currentVel = this.getVelocity();
                // Nội suy vận tốc để đổi hướng mượt mà, không bị giật lùi
                this.setVelocity(currentVel.add(targetVec.multiply(0.05)).multiply(0.9));

                // Chỉnh đầu quay theo hướng bay
                this.setYaw((float)(MathHelper.atan2(this.getVelocity().z, this.getVelocity().x) * (180F / Math.PI)) - 90.0F);
                this.bodyYaw = this.getYaw();
            }

        } else {
            this.setNoGravity(false);

            // ĐÁP ĐẤT MƯỢT (Glide): Nếu đang ở trên cao, lướt xéo xuống đất
            if (!this.isOnGround() && this.getVelocity().y < 0) {
                Vec3d vel = this.getVelocity();
                // Rơi chậm lại và lướt tới trước mặt
                this.setVelocity(vel.x * 0.98, Math.max(vel.y, -0.1), vel.z * 0.98);
            }

            // Đã chạm đất -> Đi bộ dạo
            else if (this.isOnGround() && !this.getNavigation().isFollowingPath() && this.random.nextInt(30) == 0) {
                double targetX = this.getX() + (this.random.nextDouble() * 10 - 5);
                double targetZ = this.getZ() + (this.random.nextDouble() * 10 - 5);
                this.getNavigation().startMovingTo(targetX, this.getY(), targetZ, 1.0);
            }
        }

        // --- CƠ CHẾ MỔ ĐẤT ---
        if (!this.isFlyingState && this.isOnGround() && !this.getNavigation().isFollowingPath() && this.getVelocity().lengthSquared() < 0.01) {
            if (this.peckTimer <= 0 && this.random.nextInt(60) == 0) {
                this.setNoGravity(false);
                this.getNavigation().stop();
                this.setPecking(true);
                this.peckTimer = 20;
            }
        }

        if (this.peckTimer > 0) {
            this.peckTimer--;
            if (this.peckTimer == 0) {
                this.setPecking(false);

                if ((this.getType() == ModEntities.RAVEN ||
                this.getType() == ModEntities.SPARROW ||
                this.getType() == ModEntities.SWALLOW)
                        && this.random.nextFloat() < 0.7f) {
                    BlockPos currentPos = this.getBlockPos();
                    BlockPos targetPos = null;
                    if (this.getWorld().getBlockState(currentPos).getBlock() instanceof FarmlandBlock) {
                        targetPos = currentPos;
                    } else if (this.getWorld().getBlockState(currentPos.down()).getBlock() instanceof FarmlandBlock) {
                        targetPos = currentPos.down();
                    }
                    if (targetPos != null) {
                        this.getWorld().setBlockState(targetPos, Blocks.DIRT.getDefaultState());
                        this.playSound(net.minecraft.sound.SoundEvents.BLOCK_CROP_BREAK, 0.7f, 1.2f);
                        this.setPosition(this.getX(), targetPos.getY() + 1.01, this.getZ());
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
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return !this.hasCustomName();
    }

    // ÉP BUỘC GHI ĐÈ TÍNH CHẤT KHÔNG BIẾN MẤT CỦA ĐỘNG VẬT
    @Override
    public boolean cannotDespawn() {
        return this.hasCustomName(); // Chỉ không biến mất nếu đã được người chơi đặt tên
    }
    @Override
    protected void fall(double heightDifference, boolean onGround, BlockState state, BlockPos landedPosition) {
    }

    // ================= GECKOLIB ANIMATION =================
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", 5, event -> {

            // Ưu tiên 1: Animation Mổ (Chỉ khi đang trên mặt đất và không bay)
            if (this.isPecking()) {
                return event.setAndContinue(RawAnimation.begin().thenPlay("peck"));
            }

            // Ưu tiên 2: Animation Bay (Kể cả khi lướt xuống cũng đập cánh)
            if (!this.isOnGround() || this.isFlyingState) {
                return event.setAndContinue(RawAnimation.begin().thenLoop("fly"));
            }

            // Ưu tiên 3: Animation Đi bộ (Nếu đang di chuyển ngang trên đất)
            if (event.isMoving()) {
                return event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
            }

            // Mặc định: Idle đứng yên nhìn ngó
            return event.setAndContinue(RawAnimation.begin().thenLoop("idle"));
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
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
        if (this.getType() == ModEntities.KINGFISHER) return ModSounds.KINGFISHER_AMBIENT;
        if (this.getType() == ModEntities.PIGEON) return ModSounds.PIGEON_AMBIENT;
        if (this.getType() == ModEntities.RAVEN) return ModSounds.RAVEN_AMBIENT;
        if (this.getType() == ModEntities.SWALLOW || this.getType() == ModEntities.SPARROW) {
            return ModSounds.SPARROW_AMBIENT;
        }
        return null;
    }

    @Override
    protected float getSoundVolume() {
        return 0.5f;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_PARROT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_PARROT_DEATH;
    }
}