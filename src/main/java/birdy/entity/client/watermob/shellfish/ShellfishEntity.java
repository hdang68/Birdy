package birdy.entity.client.watermob.shellfish;

import birdy.entity.ModEntities;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.ai.pathing.AmphibiousSwimNavigation;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.block.BlockState;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import org.jetbrains.annotations.Nullable;

public class ShellfishEntity extends AnimalEntity implements GeoEntity {

    // Bộ nhớ cache cho Geckolib animation
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public ShellfishEntity(EntityType<? extends AnimalEntity> entityType, World world) {
        super(entityType, world);
        this.setPathfindingPenalty(net.minecraft.entity.ai.pathing.PathNodeType.WATER, 0.0f);
        this.setPathfindingPenalty(net.minecraft.entity.ai.pathing.PathNodeType.WATER_BORDER, 0.0f);
    }

    // ================= 1. CẤU HÌNH THUỘC TÍNH (ATTRIBUTES) =================
    public static DefaultAttributeContainer.Builder createAttributes() {
        return net.minecraft.entity.mob.MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 10.0) // Máu cơ bản (5 tim)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3f) // Tốc độ di chuyển dưới nước
                .add(EntityAttributes.GENERIC_STEP_HEIGHT, 1f)
                .add(EntityAttributes.GENERIC_ARMOR, 2.0); // Giáp xác nên có chút giáp cứng
    }

    // ================= 2. CẤU HÌNH AI (MỤC TIÊU HÀNH ĐỘNG) =================
    @Override
    protected void initGoals() {
        // Tránh nguy hiểm
        this.goalSelector.add(0, new EscapeDangerGoal(this, 1.25));
        // Sinh sản (Sẽ tùy chỉnh lại sau cho cơ chế đẻ trứng vật lý)
        this.goalSelector.add(1, new AnimalMateGoal(this, 1.0));
        // Bò/Bơi linh tinh dưới đáy nước
        this.goalSelector.add(2, new WanderAroundGoal(this, 1.0));
        // Nhìn người chơi
        this.goalSelector.add(3, new LookAtEntityGoal(this, PlayerEntity.class, 8.0f));
        // Nhìn ngẫu nhiên
        this.goalSelector.add(4, new LookAroundGoal(this));

        // (Goal ăn thực vật sẽ được thêm vào sau ở giai đoạn làm sinh sản)
    }

    // ================= ĐIỀU KIỆN SPAWN DƯỚI NƯỚC =================
    public static boolean canShellfishSpawn(EntityType<? extends AnimalEntity> type, net.minecraft.world.WorldAccess world, net.minecraft.entity.SpawnReason reason, net.minecraft.util.math.BlockPos pos, net.minecraft.util.math.random.Random random) {
        // Dùng FluidTags để bao quát tất cả trạng thái của nước (nước tĩnh, chảy, ngập nước)
        return world.getFluidState(pos).isIn(net.minecraft.registry.tag.FluidTags.WATER);
    }

    // ================= SỬA LỖI ANIMAL SỢ NƯỚC =================
    @Override
    public boolean canSpawn(net.minecraft.world.WorldView world) {
        // Mặc định AnimalEntity sẽ return false nếu chạm nước (!world.containsFluid).
        // Chúng ta ghi đè lại để cho phép chúng thoải mái spawn bên trong khối nước.
        return world.doesNotIntersectEntities(this);
    }

    @Override
    public boolean isPushedByFluids() {
        return false; // Giúp cua, tôm hùm bám sát đáy, không bị dòng nước cuốn trôi dễ dàng
    }

    // Hỗ trợ tìm đường dưới nước tốt hơn
    @Override
    protected EntityNavigation createNavigation(World world) {
        return new AmphibiousSwimNavigation(this, world);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    // ================= YÊU CẦU CỦA ANIMAL ENTITY =================
    @Override
    public boolean isBreedingItem(net.minecraft.item.ItemStack stack) {
        // Trả về false vì chúng ta dùng cơ chế tự ăn và đẻ trứng vật lý riêng
        return false;
    }

    // ================= 5. SINH SẢN (TẠM THỜI ĐỂ TRỐNG ĐỂ GAME KHÔNG BÁO LỖI) =================
    @Nullable
    @Override
    public PassiveEntity createChild(ServerWorld world, PassiveEntity entity) {
        // Tạm thời trả về null. Cơ chế nở trứng từ block sẽ thay thế phần này sau.
        return null;
    }

    // ================= XỬ LÝ TỐC ĐỘ DI CHUYỂN =================
    @Override
    public void tickMovement() {
        super.tickMovement();

        // Chỉ chạy logic thay đổi chỉ số trên Server để tránh lỗi đồng bộ (Desync)
        if (!this.getWorld().isClient) {
            if (this.isTouchingWater()) {
                // Nước có lực cản (drag) rất lớn, nên ta phải buff baseValue lên cao (0.45f)
                // để khi kết hợp với lực cản, chúng lội nước vừa phải và mượt mà.
                this.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED).setBaseValue(0.7f);
            } else {
                // Tốc độ trên cạn đẩy lên 0.15f (tương đương tốc độ rùa bò trên cạn)
                // Code cũ 0.067f là quá nhỏ, khiến AI gặp khó khăn khi lết đi.
                this.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED).setBaseValue(0.15f);
            }
        }
    }

    // 6. Đăng ký Animation Controller (Đã bỏ tính năng ăn)
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 5, state -> {
            if (state.isMoving()) {
                // Thay "walk" bằng tên animation đi bộ thực tế của bạn trong file .json
                state.getController().setAnimation(RawAnimation.begin().thenLoop("move"));
                return software.bernie.geckolib.animation.PlayState.CONTINUE;
            }
            // Thay "idle" bằng tên animation đứng yên thực tế của bạn trong file .json
            state.getController().setAnimation(RawAnimation.begin().thenLoop("idle"));
            return software.bernie.geckolib.animation.PlayState.CONTINUE;
        }));
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return this.isTouchingWater() ? null : SoundEvents.ENTITY_TURTLE_AMBIENT_LAND;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_TURTLE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_TURTLE_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.ENTITY_SPIDER_STEP, 0.15F, 1.2F);
    }

    @Override
    public float getSoundPitch() {
        if (this.getType() == ModEntities.KING_CRAB || this.getType() == ModEntities.LOBSTER) {
            return 0.9F;
        }
        if (this.getType() == ModEntities.SHRIMP) {
            return 1.4F;
        }
        return 1.1F;
    }
}
