package birdy.entity.client.landmob.chicken;

import birdy.block.ChickenEggBlock;
import birdy.block.ModBlocks;
import birdy.util.IComfortableAnimal;
import birdy.util.IGenderedAnimal;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import net.minecraft.entity.ai.goal.Goal;

import java.util.EnumSet;

public class HenEntity extends ChickenEntity implements GeoEntity, IGenderedAnimal {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private static final TrackedData<Integer> VARIANT = DataTracker.registerData(HenEntity.class, TrackedDataHandlerRegistry.INTEGER);

    // ĐỒNG HỒ SINH HỌC ĐỘC LẬP (Tách biệt hoàn toàn khỏi Vanilla)
    public int customEggLayTime = this.random.nextInt(8000) + 8000;
    protected BlockPos targetNestPos = null;
    private boolean isCarryingFertilizedEgg = false;

    // Quản lý số trứng đẻ theo ngày và độ hạnh phúc (tối đa 2 trứng/ngày)
    private long lastEggDay = -1L;
    private int dailyEggsLaid = 0;

    public HenEntity(EntityType<? extends ChickenEntity> entityType, World world) {
        super(entityType, world);
        this.setVariant(this.random.nextInt(4));
    }

    public static DefaultAttributeContainer.Builder setAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 4.0D)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.25D);
    }

    @Override
    protected void initGoals() {
        super.initGoals();
        // Ưu tiên tuyệt đối (0) để vô hiệu hóa việc đi dạo khi đang mắc đẻ
        this.goalSelector.add(0, new LayEggInNestGoal(this, 1.2D));
    }

    @Nullable
    @Override
    public ChickenEntity createChild(ServerWorld serverWorld, PassiveEntity passiveEntity) {
        return null;
    }

    // ---------------------------------------------
    // QUẢN LÝ ĐẺ TRỨNG TÁCH BIỆT VỚI VANILLA
    // ---------------------------------------------
    @Override
    public void tickMovement() {
        // KHÓA CHẶT TÍNH NĂNG ĐẺ CỦA GÀ VANILLA GỐC
        this.eggLayTime = 999999;

        if (!this.getWorld().isClient() && this.isAlive() && !this.isBaby()) {
            // Cập nhật chu kỳ ngày mới (1 ngày Minecraft = 24000 ticks)
            long currentDay = this.getWorld().getTimeOfDay() / 24000L;
            if (currentDay != this.lastEggDay) {
                this.lastEggDay = currentDay;
                this.dailyEggsLaid = 0;
            }

            int comfort = this instanceof IComfortableAnimal comfortable ? comfortable.getComfortScore() : 100;
            // Tối đa 2 trứng/ngày tùy theo độ hạnh phúc (>= 80: 2 trứng, >= 60: 1 trứng, < 60: 0 trứng)
            int maxDailyEggs = comfort >= 80 ? 2 : (comfort >= 60 ? 1 : 0);

            // Chạy đồng hồ độc lập
            if (this.customEggLayTime > 0) {
                this.customEggLayTime--;
            }

            // Khi đến lúc rặn đẻ
            if (this.customEggLayTime == 0) {
                if (comfort < 60 || (this.dailyEggsLaid >= maxDailyEggs && !this.isCarryingFertilizedEgg)) {
                    // Chưa đủ thoải mái hoặc đã đạt giới hạn trứng trong ngày -> hoãn lại kiểm tra sau 10 giây (200 ticks)
                    this.customEggLayTime = 200;
                } else {
                    this.targetNestPos = findValidNestPos(10);

                    // Nếu không có ổ gà nào quanh đây -> Rặn đẻ luôn ra đất
                    if (this.targetNestPos == null) {
                        layEggAt(this.getBlockPos());
                    }
                    // Nếu có ổ, biến customEggLayTime vẫn giữ bằng 0 để Goal tự động tiếp quản!
                }
            }
        }

        // Bây giờ gọi super sẽ hoàn toàn vô hại vì eggLayTime là 999999
        super.tickMovement();
    }

    protected void layEggAt(BlockPos pos) {
        long currentDay = this.getWorld().getTimeOfDay() / 24000L;
        if (currentDay != this.lastEggDay) {
            this.lastEggDay = currentDay;
            this.dailyEggsLaid = 0;
        }

        int comfort = this instanceof IComfortableAnimal comfortable ? comfortable.getComfortScore() : 100;
        int maxDailyEggs = comfort >= 80 ? 2 : (comfort >= 60 ? 1 : 0);

        if (comfort < 60 || (this.dailyEggsLaid >= maxDailyEggs && !this.isCarryingFertilizedEgg)) {
            this.customEggLayTime = 200;
            return;
        }

        this.playSound(SoundEvents.ENTITY_CHICKEN_EGG, 1.0F, (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F);

        BlockState currentState = this.getWorld().getBlockState(pos);
        BlockState eggToLay = ModBlocks.CHICKEN_EGG_BLOCK.getDefaultState().with(ChickenEggBlock.FERTILIZED, this.isCarryingFertilizedEgg);

        if (currentState.isOf(ModBlocks.CHICKEN_EGG_BLOCK) && currentState.get(ChickenEggBlock.EGGS) < 3) {
            this.getWorld().setBlockState(pos, currentState.with(ChickenEggBlock.EGGS, currentState.get(ChickenEggBlock.EGGS) + 1), 3);
        }
        else if (eggToLay.canPlaceAt(this.getWorld(), pos)) {
            // Nếu có cỏ dại, phá cỏ đi trước khi đẻ
            if (!currentState.isAir()) this.getWorld().breakBlock(pos, true);
            this.getWorld().setBlockState(pos, eggToLay, 3);
        }
        else if (eggToLay.canPlaceAt(this.getWorld(), pos.up())) {
            if (!this.getWorld().getBlockState(pos.up()).isAir()) this.getWorld().breakBlock(pos.up(), true);
            this.getWorld().setBlockState(pos.up(), eggToLay, 3);
        }
        else {
            this.dropItem(Items.EGG);
        }

        // Tăng số lượng trứng đã đẻ trong ngày
        this.dailyEggsLaid++;

        // RESET ĐỒNG HỒ VỚI NHỊP ĐỘ CHẬM HƠN (9000 - 13000 ticks ~ 7.5 - 11 phút)
        this.customEggLayTime = 9000 + this.random.nextInt(4000);
        this.targetNestPos = null;
        this.isCarryingFertilizedEgg = false;
    }

    // ---------------------------------------------
    // HÀM QUÉT Ổ GÀ AN TOÀN
    // ---------------------------------------------
    protected BlockPos findValidNestPos(int radius) {
        net.minecraft.util.math.Box searchBox = new net.minecraft.util.math.Box(this.getBlockPos()).expand(radius, 2.0, radius);
        java.util.List<Entity> allEntities = this.getWorld().getOtherEntities(this, searchBox);

        BlockPos bestPos = null;
        double minDistance = Double.MAX_VALUE;

        for (Entity entity : allEntities) {
            // Nhận diện theo tên gốc để tránh lỗi khác thư mục
            if (entity.getClass().getSimpleName().equals("NestEntity")) {
                BlockPos nestPos = entity.getBlockPos();
                BlockState stateAtNest = this.getWorld().getBlockState(nestPos);

                if (!stateAtNest.isOf(ModBlocks.CHICKEN_EGG_BLOCK) || stateAtNest.get(ChickenEggBlock.EGGS) < 3) {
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

    // ---------------------------------------------
    // LOGIC GIAO PHỐI
    // ---------------------------------------------
    @Override
    public void breed(ServerWorld world, AnimalEntity other) {
        this.isCarryingFertilizedEgg = true;

        // KÍCH HOẠT NHIỆM VỤ ĐẺ TRỨNG CHO ĐỒNG HỒ CỦA CHÚNG TA
        this.customEggLayTime = 0;

        this.setBreedingAge(6000);
        other.setBreedingAge(6000);
        this.setLoveTicks(0);
        other.setLoveTicks(0);

        if (world.getGameRules().getBoolean(GameRules.DO_MOB_LOOT)) {
            world.spawnEntity(new ExperienceOrbEntity(world, this.getX(), this.getY(), this.getZ(), this.getRandom().nextInt(7) + 1));
        }
    }

    // ---------------------------------------------
    // CLASS AI: TÌM ĐƯỜNG ĐẾN Ổ
    // ---------------------------------------------
    // CLASS AI: TÌM ĐƯỜNG ĐẾN TÂM CỦA Ổ
    // CLASS AI: ÉP BUỘC PHẢI VÀO ĐÚNG TÂM Ổ
    class LayEggInNestGoal extends Goal {
        private final HenEntity hen;
        private final double speed;
        private int pathingTimer = 0;

        public LayEggInNestGoal(HenEntity hen, double speed) {
            this.hen = hen;
            this.speed = speed;
            this.setControls(EnumSet.of(Goal.Control.MOVE));
        }

        @Override
        public boolean canStart() {
            return hen.customEggLayTime == 0 && hen.targetNestPos != null;
        }

        @Override
        public void start() {
            hen.getNavigation().startMovingTo(
                    hen.targetNestPos.getX() + 0.5,
                    hen.targetNestPos.getY(),
                    hen.targetNestPos.getZ() + 0.5,
                    this.speed
            );
            this.pathingTimer = 0;
        }

        @Override
        public boolean shouldContinue() {
            // Tăng thời gian chờ lên 300 tick (15 giây) để nó có đủ thời gian lết hẳn vào giữa
            return hen.customEggLayTime == 0 && hen.targetNestPos != null && this.pathingTimer < 300;
        }

        @Override
        public void tick() {
            this.pathingTimer++;

            double targetX = hen.targetNestPos.getX() + 0.5;
            double targetY = hen.targetNestPos.getY();
            double targetZ = hen.targetNestPos.getZ() + 0.5;

            // Đo khoảng cách tuyệt đối đến CHÍNH GIỮA TÂM Ổ
            double dist = hen.squaredDistanceTo(targetX, targetY, targetZ);

            // Kỷ luật thép: Khoảng cách bình phương < 0.15 (tức cách tâm chưa tới 0.38 block).
            // Con gà BẮT BUỘC phải lọt thỏm trong ổ thì hàm layEggAt mới được gọi.
            if (dist < 0.15) {
                hen.layEggAt(hen.targetNestPos);
            }
            else {
                // Khi bộ tìm đường của game lười biếng và cho gà dừng lại (isIdle) ở mép ổ...
                if (hen.getNavigation().isIdle()) {
                    // ...ta dùng MoveControl cưỡng chế đẩy nó lết tiếp vào đúng tâm tọa độ.
                    hen.getMoveControl().moveTo(targetX, targetY, targetZ, this.speed);
                }
                else if (this.pathingTimer % 20 == 0) {
                    hen.getNavigation().startMovingTo(targetX, targetY, targetZ, this.speed);
                }
            }
        }

        @Override
        public void stop() {
            if (hen.targetNestPos != null && hen.customEggLayTime == 0) {
                hen.layEggAt(hen.targetNestPos);
            }
            hen.targetNestPos = null;
        }
    }

    // ---------------------------------------------
    // NBT & ANIMATION (LƯU LẠI ĐỒNG HỒ ĐỂ KHÔNG BỊ MẤT KHI THOÁT GAME)
    // ---------------------------------------------
    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(VARIANT, 0);
    }

    public int getVariant() { return this.dataTracker.get(VARIANT); }
    public void setVariant(int variant) { this.dataTracker.set(VARIANT, variant); }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("Variant", this.getVariant());
        nbt.putBoolean("IsCarryingFertilizedEgg", this.isCarryingFertilizedEgg);
        nbt.putInt("CustomEggLayTime", this.customEggLayTime);
        nbt.putLong("LastEggDay", this.lastEggDay);
        nbt.putInt("DailyEggsLaid", this.dailyEggsLaid);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.setVariant(nbt.getInt("Variant"));
        this.isCarryingFertilizedEgg = nbt.getBoolean("IsCarryingFertilizedEgg");
        if (nbt.contains("CustomEggLayTime")) {
            this.customEggLayTime = nbt.getInt("CustomEggLayTime");
        }
        if (nbt.contains("LastEggDay")) {
            this.lastEggDay = nbt.getLong("LastEggDay");
        }
        if (nbt.contains("DailyEggsLaid")) {
            this.dailyEggsLaid = nbt.getInt("DailyEggsLaid");
        }
    }

    @Override
    public boolean isMale() { return false; }

    @Override
    public Class<? extends AnimalEntity> getSpeciesClass() { return ChickenEntity.class; }

    @Override
    public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
        return false;
    }

    @Override
    public void onDeath(DamageSource damageSource) {
        super.onDeath(damageSource);
        if (!this.getWorld().isClient()) {
            if (this.isOnFire()) {
                this.dropItem(Items.COOKED_CHICKEN, 1);
            } else {
                this.dropItem(Items.CHICKEN, 1);
            }

            int featherAmount = this.random.nextInt(3);
            if (featherAmount > 0) {
                this.dropItem(Items.FEATHER, featherAmount);
            }
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 5, state -> {
            if (!this.isOnGround()) {
                state.getController().setAnimation(RawAnimation.begin().thenLoop("flap"));
                return PlayState.CONTINUE;
            }
            if (state.isMoving()) {
                state.getController().setAnimation(RawAnimation.begin().thenLoop("walk"));
                return PlayState.CONTINUE;
            }
            state.getController().setAnimation(RawAnimation.begin().thenLoop("idle"));
            return PlayState.CONTINUE;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return this.cache; }
}