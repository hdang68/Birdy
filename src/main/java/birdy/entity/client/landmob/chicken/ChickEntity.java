package birdy.entity.client.landmob.chicken;

import birdy.entity.ModEntities;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.entity.passive.PassiveEntity;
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

public class ChickEntity extends ChickenEntity implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public ChickEntity(EntityType<? extends ChickenEntity> entityType, World world) {
        super(entityType, world);
        this.setBaby(true); // Ép buộc luôn là dạng nhỏ
    }

    public static DefaultAttributeContainer.Builder setAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 2.0D)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.25D);
    }

    // ---------------------------------------------
    // LOGIC DẬY THÌ KHI LỚN LÊN
    // ---------------------------------------------
    @Override
    protected void mobTick() {
        super.mobTick();

        if (!this.getWorld().isClient() && !this.isBaby()) {
            // 30% Gà Trống
            if (this.random.nextFloat() < 0.40f) {
                RoosterEntity rooster = ModEntities.ROOSTER.create(this.getWorld());
                if (rooster != null) {
                    rooster.refreshPositionAndAngles(this.getX(), this.getY(), this.getZ(), this.getYaw(), this.getPitch());
                    if (this.hasCustomName()) rooster.setCustomName(this.getCustomName());
                    this.getWorld().spawnEntity(rooster);
                }
            }
            // 70% Gà Mái
            else {
                HenEntity hen = ModEntities.HEN.create(this.getWorld());
                if (hen != null) {
                    hen.refreshPositionAndAngles(this.getX(), this.getY(), this.getZ(), this.getYaw(), this.getPitch());
                    if (this.hasCustomName()) hen.setCustomName(this.getCustomName());
                    this.getWorld().spawnEntity(hen);
                }
            }
            this.discard();
        }
    }

    // Gà con không được phép đẻ con
    @Nullable
    @Override
    public ChickenEntity createChild(ServerWorld serverWorld, PassiveEntity passiveEntity) {
        return null;
    }

    // ---------------------------------------------
    // GECKOLIB ANIMATION
    // ---------------------------------------------
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 5, state -> {
            if (state.isMoving()) {
                state.getController().setAnimation(RawAnimation.begin().thenLoop("walk"));
                return PlayState.CONTINUE;
            }
            state.getController().setAnimation(RawAnimation.begin().thenLoop("idle"));
            return PlayState.CONTINUE;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}