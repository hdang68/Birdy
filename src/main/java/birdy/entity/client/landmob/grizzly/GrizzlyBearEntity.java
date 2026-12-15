package birdy.entity.client.landmob.grizzly;

import birdy.entity.client.landmob.elephant.ElephantEntity;
import birdy.entity.client.landmob.lion.LionEntity;
import birdy.entity.client.landmob.tiger.TigerEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import net.minecraft.block.BlockState;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class GrizzlyBearEntity extends AnimalEntity implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public GrizzlyBearEntity(EntityType<? extends AnimalEntity> entityType, World world) {
        super(entityType, world);
    }

    // Set 30 HP và 7 Damage
    public static DefaultAttributeContainer.Builder setAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 30.0D)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 8.0D)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.20f)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.4f)
        .add(EntityAttributes.GENERIC_SCALE, 1.32D);
    }
    @Override
    public boolean isBreedingItem(ItemStack stack) {

        return stack.isOf(Items.HONEY_BLOCK);
    }
    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        // Goal tấn công cận chiến
        this.goalSelector.add(1, new MeleeAttackGoal(this, 1.4D, false));
        this.goalSelector.add(2, new WanderAroundFarGoal(this, 1.0D));
        this.goalSelector.add(3, new LookAtEntityGoal(this, PlayerEntity.class, 6.0F));
        this.goalSelector.add(4, new LookAroundGoal(this));


        // Custom AI: Tấn công người chơi nếu đứng quá gần (<= 5 block)
        this.targetSelector.add(1, new ActiveTargetGoal<>(this, PlayerEntity.class, 10, true, false, entity -> {
            // 5 block bình phương = 25.0
            return this.squaredDistanceTo(entity) <= 25.0D;
        }));

        // Tấn công lại nếu bị đánh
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
                this.huntCooldown = 3000 + GrizzlyBearEntity.this.getRandom().nextInt(3000);
            }
        });
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {

        // ----------------------------------------------------
        // CONTROLLER 1: Chuyên quản lý Đôi Chân (Đi bộ & Đứng im)
        // ----------------------------------------------------
        controllers.add(new AnimationController<>(this, "movement_controller", 5, state -> {
            if (state.isMoving()) {
                if (state.getLimbSwingAmount() > 0.6F) {
                    state.getController().setAnimation(RawAnimation.begin().thenLoop("run"));
                } else {
                    state.getController().setAnimation(RawAnimation.begin().thenLoop("walk"));
                }
                return PlayState.CONTINUE;
            }
            return PlayState.STOP;
        }));

        // ----------------------------------------------------
        // CONTROLLER 2: Chuyên quản lý Tay và Đầu (Tấn công)
        // ----------------------------------------------------
        controllers.add(new AnimationController<>(this, "attack_controller", 5, state -> {
            if (this.handSwinging) {
                state.getController().setAnimation(RawAnimation.begin().thenPlay("attack"));
                return PlayState.CONTINUE;
            }

            // Khi vung tay xong, dừng animation attack để tay trở về bình thường
            return PlayState.STOP;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Nullable
    @Override
    public PassiveEntity createChild(ServerWorld world, PassiveEntity entity) {
        return null; // Trả về entity con nếu bạn muốn hỗ trợ sinh sản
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
        return this.isBaby() ? 1.2F : 0.85F;
    }
}