package birdy.entity.client.landmob.goat;

import birdy.util.IComfortableAnimal;
import birdy.util.IGenderedAnimal;
import birdy.util.LivestockMilkHelper;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.goal.MoveToTargetPosGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.GoatEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import net.minecraft.entity.ai.goal.AnimalMateGoal;
public class CustomGoatEntity extends GoatEntity implements GeoEntity, IGenderedAnimal {

    private static final TrackedData<Boolean> IS_MALE = DataTracker.registerData(CustomGoatEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> HAS_MILK = DataTracker.registerData(CustomGoatEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    private long lastMilkedTime = 0L;
    private long lastMilkedDay = -1L;
    private int grassEatenCount = 0;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public CustomGoatEntity(EntityType<? extends GoatEntity> entityType, World world) {
        super(entityType, world);
        if (!this.getWorld().isClient()) {
            boolean male = this.random.nextFloat() < 0.50f;
            this.setMale(male);
        }
    }
    // --- ĐĂNG KÝ AI TÌM VÀ ĂN CỎ DẠI ---
    @Override
    protected void initGoals() {
        super.initGoals();
// 1. Cấy AI sinh sản đời cũ vào để "vượt mặt" bộ não Brain của Vanilla
        this.goalSelector.add(2, new AnimalMateGoal(this, 1.0D));
        // Mức ưu tiên số 3 (Ưu tiên sau các hành động quan trọng như chạy trốn kẻ thù)
        // 1.2D là tốc độ chạy đến chỗ cỏ, 16 là bán kính quét tìm cỏ
        this.goalSelector.add(3, new EatWeedsGoal(this, 1.2D, 16));
    }@Override
    public boolean canBreedWith(AnimalEntity other) {
        if (other == this) {
            return false;
        }
        if (other.getClass() != this.getClass()) {
            return false;
        }

        // Kiểm tra xem cả 2 đã ăn lúa mì chưa, và giới tính có ĐỐI LẬP nhau không
        boolean isOtherMale = ((CustomGoatEntity) other).isMale();
        return this.isInLove() && other.isInLove() && (this.isMale() != isOtherMale);
    }

    // ================= TÍNH NĂNG: DÊ TÌM VÀ ĂN CỎ DẠI & THẢI PHÂN =================
    class EatWeedsGoal extends MoveToTargetPosGoal {
        private final CustomGoatEntity goat;
        private int eatTick = 0;
        private boolean isEating = false;
        private int customCooldown = 0;

        public EatWeedsGoal(CustomGoatEntity goat, double speed, int range) {
            super(goat, speed, range, 1);
            this.goat = goat;
            // Ép game giao toàn quyền Di chuyển, Nhảy và Góc nhìn cho AI này
            this.setControls(java.util.EnumSet.of(Control.MOVE, Control.LOOK, Control.JUMP));
        }

        @Override
        public boolean canStart() {
            if (this.customCooldown > 0) {
                this.customCooldown--;
                return false;
            }
            return super.canStart();
        }

        @Override
        public void start() {
            super.start();
            this.eatTick = 0;
            this.isEating = false;
        }

        @Override
        public void stop() {
            super.stop();
            this.isEating = false;
            // Set cooldown sau khi ăn xong hoặc hủy để dê không ăn liên tục
            this.customCooldown = 80 + this.goat.getRandom().nextInt(80);
        }

        @Override
        protected boolean isTargetPos(WorldView world, BlockPos pos) {
            BlockState plantState = world.getBlockState(pos.up());
            return plantState.isOf(Blocks.SHORT_GRASS)
                    || plantState.isOf(Blocks.TALL_GRASS)
                    || plantState.isOf(Blocks.FERN)
                    || plantState.isOf(Blocks.SWEET_BERRY_BUSH)
                    || plantState.isOf(Blocks.LARGE_FERN);
        }

        @Override
        public void tick() {
            // NẾU ĐANG TRONG TRẠNG THÁI ĂN
            if (this.isEating) {
                // Khóa phanh, bắt Dê đứng im tuyệt đối và nhìn vào ngọn cỏ
                this.goat.getNavigation().stop();
                this.goat.getLookControl().lookAt(this.targetPos.getX() + 0.5, this.targetPos.getY(), this.targetPos.getZ() + 0.5);

                if (this.eatTick > 0) {
                    this.eatTick--;

                    // Khi đến đúng tick số 0 -> Đớp cỏ
                    if (this.eatTick == 0) {
                        World world = this.goat.getWorld();
                        BlockPos plantPos = this.targetPos.up();
                        BlockState plantState = world.getBlockState(plantPos);

                        if (plantState.isOf(Blocks.SHORT_GRASS) || plantState.isOf(Blocks.TALL_GRASS) || plantState.isOf(Blocks.FERN) || plantState.isOf(Blocks.LARGE_FERN)) {
                            // 1. Phá hủy ngọn cỏ và hồi máu
                            world.breakBlock(plantPos, true);
                            this.goat.heal(1.0F);
                            if (this.goat instanceof IComfortableAnimal comfortable) {
                                comfortable.onAteGrass();
                            }
                            world.playSound(null, plantPos, net.minecraft.sound.SoundEvents.ENTITY_GOAT_EAT, net.minecraft.sound.SoundCategory.NEUTRAL, 1.0F, 1.0F);

                            // ==========================================
                            // 2. LOGIC THẢI PHÂN
                            // ==========================================
                            if (!world.isClient()) {
                                // Tăng số lượng cỏ đã ăn lên 1
                                this.goat.grassEatenCount++;


                                float poopChance = this.goat.grassEatenCount * 0.025f;

                                // Tung xúc xắc ngẫu nhiên
                                if (this.goat.getRandom().nextFloat() < poopChance) {

                                    // Trúng tỉ lệ -> Đưa bụng dê về trạng thái rỗng (0)
                                    this.goat.grassEatenCount = 0;

                                    // Lấy tọa độ dưới chân con Dê
                                    BlockPos poopPos = this.goat.getBlockPos();

                                    // Kiểm tra xem chỗ đứng có trống không
                                    if (world.getBlockState(poopPos).isAir()) {
                                        // Đặt khối phân 3D xuống đất
                                        world.setBlockState(poopPos, birdy.block.ModBlocks.EXCREMENT.getDefaultState(), 3);
                                        world.playSound(null, poopPos, net.minecraft.sound.SoundEvents.BLOCK_SLIME_BLOCK_PLACE, net.minecraft.sound.SoundCategory.NEUTRAL, 0.8F, 1.2F);
                                    } else {
                                        // Nếu bị kẹt, văng ra thành vật phẩm nhặt được
                                        this.goat.dropItem(birdy.block.ModBlocks.EXCREMENT.asItem());
                                    }
                                }
                            }
                            // ==========================================
                        }
                    }
                }
            }
            // NẾU CHƯA ĂN (ĐANG CHẠY TỚI)
            else {
                super.tick(); // Trả quyền cho game tự dẫn đường

                if (this.hasReached()) {
                    this.isEating = true;
                    this.eatTick = 25; // Thời gian thực hiện animation
                    this.goat.triggerAnim("action", "eat");
                    this.goat.getNavigation().stop();
                }
            }
        }

        @Override
        public boolean shouldContinue() {
            return this.isEating ? this.eatTick > 0 : super.shouldContinue();
        }
    }
    public static DefaultAttributeContainer.Builder setAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 10.0D)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.2D)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 2.0D) // Lực húc của dê
                .add(EntityAttributes.GENERIC_SCALE, 1.1D);

    }
    // --- KIỂM SOÁT HÀNH VI (CHẶN DÊ CÁI HÚC & HỒI SỮA MỖI NGÀY) ---
    @Override
    protected void mobTick() {
        super.mobTick(); // Vẫn cho phép game xử lý các hành động cơ bản khác

        if (!this.getWorld().isClient()) {
            // Nếu là Dê Cái -> Bơm vào bộ não (Brain) thời gian hồi chiêu húc là 99,999 tick!
            // Do bị cài đặt hồi chiêu liên tục, AI Vanilla sẽ không bao giờ kích hoạt lệnh húc cho con Dê này nữa.
            if (!this.isMale()) {
                this.getBrain().remember(MemoryModuleType.RAM_COOLDOWN_TICKS, 99999);
            }

            // Hồi sữa khi sang ngày mới trong Minecraft (chỉ cho dê cái trưởng thành, 1 lần/ngày)
            if (!this.isBaby() && !this.isMale() && !this.hasMilk()) {
                long timeOfDay = this.getWorld().getTimeOfDay();
                long currentDay = timeOfDay / 24000L;

                // Hồi sữa khi sang ngày mới (cách lần vắt trước ít nhất 6000 tick / 5 phút, hoặc đã trôi qua 24000 tick, hoặc thời gian bị chỉnh lùi)
                if ((currentDay > this.lastMilkedDay && timeOfDay - this.lastMilkedTime >= 6000L)
                        || timeOfDay < this.lastMilkedTime
                        || timeOfDay - this.lastMilkedTime >= 24000L) {
                    this.setHasMilk(true);
                }
            }
        }
    }

    @Override
    public void setBaby(boolean baby) {
        super.setBaby(baby);
        if (baby) {
            this.setHasMilk(false);
        } else if (!this.isMale()) {
            this.setHasMilk(true);
        }
    }

    // --- TUNG ĐỒNG XU GIỚI TÍNH 1 LẦN (SERVER) ---
    @Override
    public net.minecraft.entity.EntityData initialize(net.minecraft.world.ServerWorldAccess world, net.minecraft.world.LocalDifficulty difficulty, net.minecraft.entity.SpawnReason spawnReason, @org.jetbrains.annotations.Nullable net.minecraft.entity.EntityData entityData) {
        this.setMale(this.random.nextFloat() < 0.50f);
        return super.initialize(world, difficulty, spawnReason, entityData);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(IS_MALE, false);
        builder.add(HAS_MILK, true);
    }

    public void setMale(boolean isMale) {
        this.dataTracker.set(IS_MALE, isMale);
        if (isMale) {
            this.setHasMilk(false);
        } else if (!this.isBaby()) {
            this.setHasMilk(true);
        }
    }

    @Override
    public boolean isMale() { return this.dataTracker.get(IS_MALE); }

    public boolean hasMilk() { return this.dataTracker.get(HAS_MILK); }

    public void setHasMilk(boolean hasMilk) { this.dataTracker.set(HAS_MILK, hasMilk); }

    // KHAI BÁO BIẾN (Đặt ở trên cùng của class, dưới các dòng định nghĩa TrackedData)
    // --- LƯU TRỮ VÀ ĐỌC DỮ LIỆU NBT ---
    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("IsMale", this.isMale());
        nbt.putInt("GrassEatenCount", this.grassEatenCount);
        nbt.putBoolean("HasMilk", this.hasMilk());
        nbt.putLong("LastMilkedTime", this.lastMilkedTime);
        nbt.putLong("LastMilkedDay", this.lastMilkedDay);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.setMale(nbt.getBoolean("IsMale"));
        if (nbt.contains("GrassEatenCount")) {
            this.grassEatenCount = nbt.getInt("GrassEatenCount");
        }
        if (nbt.contains("HasMilk")) {
            this.setHasMilk(nbt.getBoolean("HasMilk"));
        }
        this.lastMilkedTime = nbt.getLong("LastMilkedTime");
        if (nbt.contains("LastMilkedDay")) {
            this.lastMilkedDay = nbt.getLong("LastMilkedDay");
        }
    }

    @Override
    public Class<? extends AnimalEntity> getSpeciesClass() {
        return GoatEntity.class;
    }

    // --- TƯƠNG TÁC (CHỈ DÊ CÁI MỚI CHO VẮT SỮA, 1 LẦN/NGÀY) ---
    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
        ItemStack itemStack = player.getStackInHand(hand);

        // Trò chơi kiểm tra xem người chơi có cầm xô hoặc túi nước không
        if (itemStack.isOf(Items.BUCKET) || LivestockMilkHelper.isWaterSkin(itemStack)) {
            boolean canProduceMilk = !this.isBaby() && !this.isMale();
            return LivestockMilkHelper.handleBucketOrWaterSkin(
                    this,
                    player,
                    hand,
                    itemStack,
                    canProduceMilk,
                    this.hasMilk(),
                    SoundEvents.ENTITY_GOAT_MILK,
                    SoundEvents.ENTITY_GOAT_AMBIENT,
                    () -> {
                        this.setHasMilk(false);
                        long timeOfDay = this.getWorld().getTimeOfDay();
                        this.lastMilkedTime = timeOfDay;
                        this.lastMilkedDay = timeOfDay / 24000L;
                    }
            );
        }

        // Cho lúa nhân giống và các tương tác khác chạy bình thường
        return super.interactMob(player, hand);
    }

    // --- RƠI VẬT PHẨM (CODE CHUẨN ĐÃ SỬA) ---
    @Override
    public void onDeath(DamageSource damageSource) {
        super.onDeath(damageSource);

        if (!this.getWorld().isClient()) {
            // Rơi Thịt (Minecraft Vanilla không có thịt Dê, nên dùng tạm Mutton của Cừu)
            int meatAmount = this.isMale() ? (this.random.nextInt(2)) : (this.random.nextInt(2));
            if (meatAmount > 0) {
                if (this.isOnFire()) {
                    this.dropStack(new ItemStack(Items.COOKED_MUTTON, meatAmount));
                } else {
                    this.dropStack(new ItemStack(Items.MUTTON, meatAmount));
                }
            }
        }
    }
    // --- KIỂM SOÁT TÍNH NĂNG RỚT SỪNG KHI HÚC VANILLA ---
    @Override
    public boolean dropHorn() {
        // Nếu là Dê Cái -> Lắc đầu bỏ đi, không rớt sừng
        if (!this.isMale()) {
            return false;
        }

        // Nếu là Dê Đực -> Cho phép hệ thống Vanilla tự xử lý việc rớt sừng và phát âm thanh gãy sừng!
        return super.dropHorn();
    }
    @Override
    protected void dropLoot(DamageSource damageSource, boolean causedByPlayer) {
    }

    // --- ANIMATION ---
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {

        controllers.add(new AnimationController<>(this, "movement", 5, state -> {
            if (!this.isOnGround() && this.getVelocity().y > 0) {
                state.getController().setAnimation(RawAnimation.begin().thenPlay("jump"));
                return PlayState.CONTINUE;
            }
            if (state.isMoving()) {
                state.getController().setAnimation(RawAnimation.begin().thenLoop("walk"));
                return PlayState.CONTINUE;
            }
            state.getController().setAnimation(RawAnimation.begin().thenLoop("idle"));
            return PlayState.CONTINUE;
        }));

        // ĐÃ THÊM: Animation EAT vào cùng nhóm Action
        controllers.add(new AnimationController<>(this, "action", 5, state -> PlayState.STOP)
                .triggerableAnim("ram", RawAnimation.begin().thenPlay("ram"))
                .triggerableAnim("eat", RawAnimation.begin().thenPlay("eat")));
    }

    // --- BẮT TÍN HIỆU HÚC CỦA VANILLA ---
    @Override
    public void handleStatus(byte status) {
        // Khi Dê Vanilla chuẩn bị húc (58) hoặc đang lao đi húc (59), game sẽ gửi mã này
        if (status == 58 || status == 59) {
            this.triggerAnim("action", "ram");
        } else {
            super.handleStatus(status);
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return this.cache; }
}