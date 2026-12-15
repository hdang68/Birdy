package birdy.entity.client.landmob.elephant;

import birdy.entity.ModEntities;
import birdy.entity.client.landmob.lion.LionEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.block.SugarCaneBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.AnimalMateGoal;
import net.minecraft.entity.ai.goal.EscapeDangerGoal;
import net.minecraft.entity.ai.goal.FollowParentGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.TemptGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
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

import java.util.List;

public class ElephantEntity extends AnimalEntity implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private static final Identifier BABY_HEALTH_MODIFIER_ID = Identifier.of("birdy", "baby_elephant_health");
    private static final EntityAttributeModifier BABY_HEALTH_MODIFIER = new EntityAttributeModifier(
            BABY_HEALTH_MODIFIER_ID, -50.0D, EntityAttributeModifier.Operation.ADD_VALUE
    );

    public ElephantEntity(EntityType<? extends AnimalEntity> entityType, World world) {
        super(entityType, world);
    }

    public static DefaultAttributeContainer.Builder setAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 70.0D)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 10.0D)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.22D)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.7D)
                .add(EntityAttributes.GENERIC_STEP_HEIGHT, 1.0D)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 24.0D)
                .add(EntityAttributes.GENERIC_SCALE, 1.35D);
    }

    @Override
    public EntityDimensions getBaseDimensions(EntityPose pose) {
        return super.getBaseDimensions(pose).scaled(this.isBaby() ? 0.4F : 1.0F);
    }

    @Override
    public void setBaby(boolean baby) {
        super.setBaby(baby);
        this.updateBabyAttributes(baby);
    }

    @Override
    protected void onGrowUp() {
        super.onGrowUp();
        this.updateBabyAttributes(false);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.updateBabyAttributes(this.isBaby());
    }

    private void updateBabyAttributes(boolean baby) {
        if (!this.getWorld().isClient()) {
            EntityAttributeInstance maxHealth = this.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
            if (maxHealth != null) {
                maxHealth.removeModifier(BABY_HEALTH_MODIFIER_ID);
                if (baby) {
                    maxHealth.addPersistentModifier(BABY_HEALTH_MODIFIER);
                }
                if (this.getHealth() > this.getMaxHealth()) {
                    this.setHealth(this.getMaxHealth());
                }
            }
        }
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return stack.isOf(Items.SUGAR_CANE);
    }

    @Nullable
    @Override
    public PassiveEntity createChild(ServerWorld world, PassiveEntity entity) {
        ElephantEntity child = ModEntities.ELEPHANT.create(world);
        if (child != null) {
            child.setBaby(true);
        }
        return child;
    }

    @Nullable
    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason spawnReason, @Nullable EntityData entityData) {
        entityData = super.initialize(world, difficulty, spawnReason, entityData);

        // Có tỷ lệ spawn cùng voi con khi spawn tự nhiên ngoài thế giới
        if (!this.isBaby() && (spawnReason == SpawnReason.NATURAL || spawnReason == SpawnReason.CHUNK_GENERATION)) {
            if (this.random.nextFloat() < 0.40F) {
                ElephantEntity baby = ModEntities.ELEPHANT.create(world.toServerWorld());
                if (baby != null) {
                    baby.refreshPositionAndAngles(
                            this.getX() + (this.random.nextDouble() - 0.5D) * 2.0D,
                            this.getY(),
                            this.getZ() + (this.random.nextDouble() - 0.5D) * 2.0D,
                            this.getYaw(),
                            0.0F
                    );
                    baby.setBaby(true);
                    world.spawnEntity(baby);
                }
            }
        }
        return entityData;
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        // Voi con hoảng sợ bỏ chạy khi gặp nguy hiểm (giống gấu con vanilla)
        this.goalSelector.add(1, new EscapeDangerGoal(this, 1.3D) {
            @Override
            public boolean canStart() {
                return ElephantEntity.this.isBaby() && super.canStart();
            }
        });
        // Chỉ voi lớn mới tấn công cận chiến
        this.goalSelector.add(2, new MeleeAttackGoal(this, 1.25D, false) {
            @Override
            public boolean canStart() {
                return !ElephantEntity.this.isBaby() && super.canStart();
            }

            @Override
            public boolean shouldContinue() {
                return !ElephantEntity.this.isBaby() && super.shouldContinue();
            }
        });
        this.goalSelector.add(3, new AnimalMateGoal(this, 1.0D));
        this.goalSelector.add(4, new TemptGoal(this, 1.1D, stack -> stack.isOf(Items.SUGAR_CANE), false));
        this.goalSelector.add(5, new FollowParentGoal(this, 1.1D));
        this.goalSelector.add(6, new WanderAroundFarGoal(this, 0.9D));
        this.goalSelector.add(7, new LookAtEntityGoal(this, PlayerEntity.class, 6.0F));
        this.goalSelector.add(8, new LookAroundGoal(this));

        // Target AI: Cơ chế bảo vệ con và đánh trả
        this.targetSelector.add(1, new ElephantRevengeGoal(this));
        this.targetSelector.add(2, new ProtectBabiesFromLionsGoal(this));
        this.targetSelector.add(3, new ProtectBabiesGoal(this));
    }

    @Override
    public boolean canTarget(LivingEntity target) {
        if (this.isBaby()) {
            return false;
        }
        return super.canTarget(target);
    }

    @Override
    public boolean tryAttack(Entity target) {
        if (this.isBaby()) {
            return false;
        }
        boolean bl = super.tryAttack(target);
        if (bl) {
            this.swingHand(Hand.MAIN_HAND);
        }
        return bl;
    }

    // Phần thưởng khi tiêu diệt: Voi con không rơi đồ, voi lớn rơi nhiều thịt bò, da và xương
    @Override
    public void onDeath(DamageSource damageSource) {
        super.onDeath(damageSource);

        if (!this.getWorld().isClient() && !this.isBaby()) {
            // Thịt bò: 4 - 8 miếng (chín nếu đang cháy)
            int meatAmount = 4 + this.random.nextInt(5);
            if (this.isOnFire()) {
                this.dropStack(new ItemStack(Items.COOKED_BEEF, meatAmount));
            } else {
                this.dropStack(new ItemStack(Items.BEEF, meatAmount));
            }

            // Da thuộc: 3 - 6 miếng
            int leatherAmount = 3 + this.random.nextInt(4);
            this.dropStack(new ItemStack(Items.LEATHER, leatherAmount));

            // Xương: 2 - 5 khúc
            int boneAmount = 2 + this.random.nextInt(4);
            this.dropStack(new ItemStack(Items.BONE, boneAmount));
        }
    }

    @Override
    protected void dropLoot(DamageSource damageSource, boolean causedByPlayer) {
        // Bỏ qua loot table mặc định để dùng drop tùy chỉnh trong onDeath
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_POLAR_BEAR_AMBIENT;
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
        return this.isBaby() ? super.getSoundPitch() : 0.7F;
    }

    // GECKOLIB ANIMATIONS
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // Controller quản lý bước chân (walk)
        controllers.add(new AnimationController<>(this, "movement_controller", 5, state -> {
            if (state.isMoving()) {
                state.getController().setAnimation(RawAnimation.begin().thenLoop("walk"));
                return PlayState.CONTINUE;
            }
            return PlayState.STOP;
        }));

        // Controller quản lý tấn công (attack: vung đầu và vòi)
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

    // ==========================================
    // AI PHỤ: BẢO VỆ CON KHỎI SƯ TỬ (LION)
    // ==========================================
    public static class ProtectBabiesFromLionsGoal extends ActiveTargetGoal<LionEntity> {
        private final ElephantEntity elephant;

        public ProtectBabiesFromLionsGoal(ElephantEntity elephant) {
            super(elephant, LionEntity.class, 10, true, true, null);
            this.elephant = elephant;
        }

        @Override
        public boolean canStart() {
            if (this.elephant.isBaby()) {
                return false;
            }
            if (super.canStart() && this.targetEntity != null) {
                // Nếu sư tử đang nhắm vào voi con
                if (this.targetEntity instanceof MobEntity mob && mob.getTarget() instanceof ElephantEntity targetElephant && targetElephant.isBaby()) {
                    return true;
                }

                // Tìm kiếm tất cả voi con trong phạm vi 20 block xung quanh voi lớn
                List<ElephantEntity> babies = this.elephant.getWorld().getEntitiesByClass(
                        ElephantEntity.class,
                        this.elephant.getBoundingBox().expand(20.0D, 8.0D, 20.0D),
                        ElephantEntity::isBaby
                );
                for (ElephantEntity baby : babies) {
                    // Nếu sư tử lại gần voi con trong bán kính 12 block (144.0)
                    if (this.targetEntity.squaredDistanceTo(baby) <= 144.0D) {
                        return true;
                    }
                }
            }
            return false;
        }

        @Override
        public boolean shouldContinue() {
            return !this.elephant.isBaby() && super.shouldContinue();
        }
    }

    // ==========================================
    // AI PHỤ: BẢO VỆ CON GIỐNG GẤU BẮC CỰC
    // ==========================================
    public static class ProtectBabiesGoal extends ActiveTargetGoal<PlayerEntity> {
        private final ElephantEntity elephant;

        public ProtectBabiesGoal(ElephantEntity elephant) {
            super(elephant, PlayerEntity.class, 20, true, true, null);
            this.elephant = elephant;
        }

        @Override
        public boolean canStart() {
            if (this.elephant.isBaby()) {
                return false;
            }
            if (super.canStart()) {
                List<ElephantEntity> list = this.elephant.getWorld().getNonSpectatingEntities(
                        ElephantEntity.class,
                        this.elephant.getBoundingBox().expand(8.0D, 4.0D, 8.0D)
                );
                for (ElephantEntity other : list) {
                    if (other.isBaby()) {
                        return true;
                    }
                }
            }
            return false;
        }

        @Override
        protected double getFollowRange() {
            return super.getFollowRange() * 0.5D;
        }
    }

    // ==========================================
    // AI PHỤ: ĐÁNH TRẢ KHI BỊ TẤN CÔNG (REVENGE)
    // ==========================================
    public static class ElephantRevengeGoal extends RevengeGoal {
        private final ElephantEntity elephant;

        public ElephantRevengeGoal(ElephantEntity elephant) {
            super(elephant);
            this.elephant = elephant;
        }

        @Override
        public void start() {
            super.start();
            // Nếu voi con bị đánh, nó gọi các voi lớn gần đó bảo vệ rồi dừng target
            if (this.elephant.isBaby()) {
                this.callSameTypeForRevenge();
                this.stop();
            }
        }

        @Override
        protected void setMobEntityTarget(MobEntity mob, LivingEntity target) {
            // Chỉ các voi trưởng thành mới nhận lệnh đánh trả
            if (mob instanceof ElephantEntity other && !other.isBaby()) {
                super.setMobEntityTarget(mob, target);
            }
        }
    }
}
