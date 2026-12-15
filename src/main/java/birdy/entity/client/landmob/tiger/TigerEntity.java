package birdy.entity.client.landmob.tiger;

import birdy.entity.client.landmob.elephant.ElephantEntity;
import birdy.entity.client.landmob.grizzly.GrizzlyBearEntity;
import birdy.entity.client.landmob.lion.LionEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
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
import net.minecraft.entity.ai.goal.PounceAtTargetGoal;
public class TigerEntity extends AnimalEntity implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public TigerEntity(EntityType<? extends AnimalEntity> entityType, World world) {
        super(entityType, world);
    }

    // Set 24 HP và 6 Damage theo yêu cầu
    public static DefaultAttributeContainer.Builder setAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 27.0D)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 7.0D)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.18f)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.2f)
         .add(EntityAttributes.GENERIC_SCALE, 1.495D);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));

        // Thêm AI Nhảy vồ mục tiêu (0.4F là lực nhảy, bạn có thể tăng lên 0.5F nếu muốn hổ nhảy xa hơn)
        this.goalSelector.add(1, new PounceAtTargetGoal(this, 0.45F));

        // AI Cận chiến phải lùi xuống số 2 (ưu tiên sau việc nhảy vồ)
        this.goalSelector.add(2, new MeleeAttackGoal(this, 2.1D, false));

        this.goalSelector.add(3, new WanderAroundFarGoal(this, 1.0D));
        this.goalSelector.add(4, new LookAtEntityGoal(this, PlayerEntity.class, 6.0F));
        this.goalSelector.add(5, new LookAroundGoal(this));

        // CÁC GOAL TẤN CÔNG (MỤC TIÊU)

        // 1. Đánh người chơi nếu lại quá gần (bảo vệ lãnh thổ, <= 5 block)
        this.targetSelector.add(1, new ActiveTargetGoal<>(this, PlayerEntity.class, 10, true, false, entity -> {
            return this.squaredDistanceTo(entity) <= 200.0D;
        }));

        // 2. Đánh trả nếu bị ai đó tấn công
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
                this.huntCooldown = 3000 + TigerEntity.this.getRandom().nextInt(3000);
            }
        });
    }
    // Đăng ký Animation
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {

        // Controller 1: Đôi chân (Đi bộ, Chạy & Đứng im)
        controllers.add(new AnimationController<>(this, "movement_controller", 5, state -> {
            if (state.isMoving()) {
                // Đo tốc độ di chuyển hiện tại của Entity trên Client
                // Chỉ số limbSwingAmount lớn nghĩa là đang bước chân rất nhanh (chạy)
                if (state.getLimbSwingAmount() > 0.75F) {
                    state.getController().setAnimation(RawAnimation.begin().thenLoop("run"));
                } else {
                    state.getController().setAnimation(RawAnimation.begin().thenLoop("walk"));
                }
                return PlayState.CONTINUE;
            }

            // Nếu đứng im
            return PlayState.STOP;
        }));

        // Controller 2: Tấn công (Tay, Đầu) - GIỮ NGUYÊN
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

    // Vật phẩm dùng để sinh sản
    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return stack.isOf(Items.BEEF) || stack.isOf(Items.PORKCHOP);
    }

    // Sinh ra hổ con
    @Nullable
    @Override
    public PassiveEntity createChild(ServerWorld world, PassiveEntity entity) {
        // Lưu ý: Đảm bảo bạn đã khai báo TIGER trong ModEntities
        // return ModEntities.TIGER.create(world);
        return null; // Tạm thời để null nếu bạn chưa đăng ký ModEntities.TIGER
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
        return this.isBaby() ? 1.2F : 0.92F;
    }
}