package birdy.entity.client.landmob.rat;
import net.minecraft.block.BlockState;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.entity.ai.goal.FleeEntityGoal;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import net.minecraft.sound.SoundEvent;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.passive.CatEntity;
import net.minecraft.entity.passive.OcelotEntity;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.util.math.random.Random;

public class MouseEntity extends PathAwareEntity implements GeoEntity {

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private static final TrackedData<Integer> VARIANT = DataTracker.registerData(MouseEntity.class, TrackedDataHandlerRegistry.INTEGER);
    public MouseEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
    }
    // Biến lưu trữ thời gian ngậm đồ (tính bằng tick, 20 ticks = 1 giây)
    private int itemHoldTimer = 0;
    public static DefaultAttributeContainer.Builder createMouseAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 6.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.25); // Chuột chạy rất nhanh
    }
    // Quản lý số lần trộm
    public int stealCount = 0;
    private boolean wasDayTime = false;
    @Override
    public void mobTick() {
        super.mobTick();

        // 1. Reset số lần ăn trộm khi trời sáng
        boolean isDayTime = this.getWorld().isDay();
        if (isDayTime && !this.wasDayTime) {
            this.stealCount = 0;
        }
        this.wasDayTime = isDayTime;

        // 2. Logic đếm ngược ngậm đồ và phát âm thanh
        if (this.itemHoldTimer > 0) {
            this.itemHoldTimer--;

            // Khi vừa hết thời gian ngậm
            if (this.itemHoldTimer == 0) {
                // Tắt vật phẩm trên tay
                this.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, net.minecraft.item.ItemStack.EMPTY);

                // Phát tiếng nhai đồ (SoundEvents.ENTITY_GENERIC_EAT)
                this.getWorld().playSound(null, this.getBlockPos(), net.minecraft.sound.SoundEvents.ENTITY_GENERIC_EAT, net.minecraft.sound.SoundCategory.NEUTRAL, 0.7f, 1.5f);
            }
        }
    }
    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        // Mặc định là 0 (Chuột Đen)
        builder.add(VARIANT, 0);
    }

    public int getVariant() {
        return this.dataTracker.get(VARIANT);
    }

    public void setVariant(int variant) {
        this.dataTracker.set(VARIANT, variant);
    }
    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("Variant", this.getVariant());
        nbt.putInt("ItemHoldTimer", this.itemHoldTimer);
        nbt.putInt("StealCount", this.stealCount); // Lưu số lần trộm
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.setVariant(nbt.getInt("Variant"));
        this.itemHoldTimer = nbt.getInt("ItemHoldTimer");
        this.stealCount = nbt.getInt("StealCount"); // Đọc lại số lần trộm
    }
    @Nullable
    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason spawnReason, @Nullable EntityData entityData) {
        // Chỉ đổ xí ngầu đúng 1 lần
        float randomColor = this.random.nextFloat();

        if (randomColor < 0.02f) {
            this.setVariant(1); // Từ 0% đến 2% -> Trắng
        } else if (randomColor < 0.51f) {
            this.setVariant(2); // Từ 2% đến 51% (chiếm 49%) -> Xám
        } else {
            this.setVariant(0); // Từ 51% đến 100% (chiếm 49%) -> Đen
        }

        return super.initialize(world, difficulty, spawnReason, entityData);
    }
    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(1, new EscapeDangerGoal(this, 1.5));
        this.goalSelector.add(2, new FleeEntityGoal<>(this, PlayerEntity.class, 8.0f, 1.2, 1.7));


        this.goalSelector.add(2, new FleeEntityGoal<>(this, CatEntity.class, 4.3f, 1.2, 1.7));
        this.goalSelector.add(2, new FleeEntityGoal<>(this, OcelotEntity.class, 4.3f, 1.2, 1.7));

        // Sợ Chó/Sói (bán kính 16 block)
        this.goalSelector.add(2, new FleeEntityGoal<>(this, WolfEntity.class, 7.0f, 1.2, 1.6));
        this.goalSelector.add(2, new FleeEntityGoal<>(this, PlayerEntity.class, 7.0f, 1.2, 1.6));
        // 1. Trộm rương ban đêm (Ưu tiên cao nhất khi trời tối)
        this.goalSelector.add(2, new StealFromChestGoal(this, 1.2, 16));

        // 2. Phá ruộng (Ưu tiên thứ hai)
        this.goalSelector.add(3, new DestroyFarmlandGoal(this, 1.1, 16));

        // 3. Ưu tiên đi men theo tường, chui vào góc (Ưu tiên thứ ba)
        this.goalSelector.add(4, new HideInCornerGoal(this, 1.0));

        // Mục tiêu đi dạo ngẫu nhiên (Lười biếng ban ngày, năng động ban đêm)
        this.goalSelector.add(6, new WanderAroundFarGoal(this, 0.8, 40) {
            @Override
            public boolean canStart() {
                // Nếu là ban ngày: Hạn chế đi lảng vảng ngoài đường (90% thời gian sẽ từ chối đi dạo)
                if (MouseEntity.this.getWorld().isDay() && MouseEntity.this.getRandom().nextFloat() < 0.9f) {
                    return false;
                }

                // Nếu là ban đêm (hoặc lọt vào 10% ban ngày): Cho phép đi dạo bình thường
                return super.canStart();
            }
        });
    }
    // Luật Spawn tùy chỉnh: Ánh sáng trung bình trở xuống (<= 8)
    public static boolean canMouseSpawn(EntityType<? extends MobEntity> type, ServerWorldAccess world, SpawnReason spawnReason, BlockPos pos, Random random) {
        // Lấy tổng hợp độ sáng tại vị trí đó (cả ánh sáng mặt trời + block phát sáng)
        // Độ sáng tối đa là 15. Mức 8 trở xuống là hơi tối/trung bình.
        boolean isDarkEnough = world.getLightLevel(pos) <= 8;

        // Trả về true nếu đủ tối VÀ thỏa mãn các điều kiện vật lý cơ bản của Mob (không kẹt trong tường)
        return isDarkEnough && MobEntity.canMobSpawn(type, world, spawnReason, pos, random);
    }
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", 0, event -> {
            if (event.isMoving()) {
                return event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
            }
            return event.setAndContinue(RawAnimation.begin().thenLoop("idle"));
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    // ================= TÍNH NĂNG 1: AI TRỘM RƯƠNG VÀ THÙNG BAN ĐÊM =================
    static class StealFromChestGoal extends MoveToTargetPosGoal {
        private final MouseEntity mouse;
        private boolean hasStolen = false;

        public StealFromChestGoal(MouseEntity mouse, double speed, int range) {
            super(mouse, speed, range, 1);
            this.mouse = mouse;
        }

        @Override
        public boolean canStart() {
            // Đã trộm đủ 3 lần thì không kích hoạt Goal này nữa
            if (this.mouse.stealCount >= 2) {
                return false;
            }
            if (!this.mouse.getWorld().isDay() && this.mouse.getMainHandStack().isEmpty()) {
                return super.canStart();
            }
            return false;
        }

        // Reset lại trạng thái mỗi khi bắt đầu một chuyến đi trộm mới
        @Override
        public void start() {
            super.start();
            this.hasStolen = false;
        }

        // Báo cho game biết: Chỉ tiếp tục đứng ở rương nếu CHƯA ăn trộm.
        // Nếu đã ăn trộm xong (hasStolen = true) thì lập tức ngắt Goal này!
        @Override
        public boolean shouldContinue() {
            return !this.hasStolen && super.shouldContinue();
        }

        // CẬP NHẬT: Cho phép mục tiêu là Chest hoặc Barrel
        @Override
        protected boolean isTargetPos(WorldView world, BlockPos pos) {
            BlockState state = world.getBlockState(pos);
            return state.isOf(Blocks.CHEST) || state.isOf(Blocks.BARREL);
        }

        @Override
        public void tick() {
            super.tick();
            // Nếu đã chạy đến gần rương/thùng và chưa ăn trộm
            if (this.hasReached() && !this.hasStolen) {
                World world = this.mouse.getWorld();
                BlockPos targetPos = this.targetPos;
                BlockEntity blockEntity = world.getBlockEntity(targetPos);
                BlockState state = world.getBlockState(targetPos);

                if (blockEntity instanceof Inventory inventory) {
                    // Quét từng ô trong rương/thùng
                    for (int i = 0; i < inventory.size(); i++) {
                        ItemStack stack = inventory.getStack(i);
                        if (!stack.isEmpty()) {
                            // 1. Lấy 1 món đồ từ slot này
                            ItemStack stolenItem = inventory.removeStack(i, 1);
                            this.mouse.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, stolenItem);

                            // 2. Đặt tỉ lệ rớt đồ 100% nếu con chuột chết
                            this.mouse.setEquipmentDropChance(net.minecraft.entity.EquipmentSlot.MAINHAND, 1.0f);

                            // 3. Đặt thời gian ngậm đồ là 60 giây (1200 ticks)
                            this.mouse.itemHoldTimer = 1200;

                            // 4. Phát ra tiếng động tương ứng với khối bị trộm
                            if (state.isOf(Blocks.BARREL)) {
                                world.playSound(null, targetPos, SoundEvents.BLOCK_BARREL_OPEN, SoundCategory.BLOCKS, 0.5f, 1.0f);
                            } else {
                                world.playSound(null, targetPos, SoundEvents.BLOCK_CHEST_OPEN, SoundCategory.BLOCKS, 0.5f, 1.5f);
                            }

                            // Tăng số lần đã trộm lên 1
                            this.mouse.stealCount++;
                            this.hasStolen = true;
                            break; // Lấy 1 món rồi chuồn ngay
                        }
                    }
                }
            }
        }
    }

    // ================= TÍNH NĂNG 2: AI PHÁ RUỘNG =================
    static class DestroyFarmlandGoal extends MoveToTargetPosGoal {
        private final MouseEntity mouse;

        public DestroyFarmlandGoal(MouseEntity mouse, double speed, int range) {
            super(mouse, speed, range, 1);
            this.mouse = mouse;
        }

        @Override
        public boolean canStart() {
            return this.mouse.getRandom().nextInt(5) == 0 && super.canStart();
        }

        @Override
        protected boolean isTargetPos(WorldView world, BlockPos pos) {
            return world.getBlockState(pos).getBlock() instanceof FarmlandBlock;
        }

        @Override
        public void tick() {
            super.tick();
            if (this.hasReached()) {
                World world = this.mouse.getWorld();

                // Phá khối đất ruộng thành đất thường
                world.setBlockState(this.targetPos, Blocks.DIRT.getDefaultState());
                world.playSound(null, this.targetPos, SoundEvents.BLOCK_CROP_BREAK, SoundCategory.BLOCKS, 1.0f, 1.0f);

                // SỬA LỖI KẸT LÚN: Nhấc con chuột lên trên mặt khối đất mới (Y + 1.05)
                this.mouse.setPosition(this.mouse.getX(), this.targetPos.getY() + 1.05, this.mouse.getZ());

                // Hoàn thành mục tiêu để tìm khối khác
                this.targetPos = BlockPos.ORIGIN;
            }
        }
    }
    // ================= TÍNH NĂNG 3: AI TÌM GÓC HẸP =================
    static class HideInCornerGoal extends WanderAroundGoal {
        private final MouseEntity mouse;

        public HideInCornerGoal(MouseEntity mouse, double speed) {
            super(mouse, speed, 10);
            this.mouse = mouse;
        }

        @Override
        public boolean canStart() {
            if (!this.mouse.getWorld().isDay()) {
                return false;
            }

            // 2. BAN NGÀY: Có 80% cơ hội kích hoạt nấp góc (20% còn lại lơ là)
            if (this.mouse.getRandom().nextFloat() > 0.8f) {
                return false;
            }

            return super.canStart();
        }

        @Override
        protected net.minecraft.util.math.Vec3d getWanderTarget() {
            BlockPos currentPos = this.mouse.getBlockPos();
            World world = this.mouse.getWorld();

            // Tối ưu hóa: Quét hình xoắn ốc từ vị trí con chuột lan dần ra xung quanh
            // Bán kính: ngang 8 block, dọc 2 block (quét khu vực nhỏ để tránh lag)
            for (BlockPos pos : BlockPos.iterateOutwards(currentPos, 8, 2, 8)) {

                // ĐIỀU KIỆN TIÊN QUYẾT: Vị trí đó là không khí (để chui vào) VÀ bên dưới là khối rắn (để có thể đứng)
                if (world.getBlockState(pos).isAir() && world.getBlockState(pos.down()).isSolidBlock(world, pos.down())) {

                    int solidWalls = 0;
                    // Đếm số bức tường chặn quanh vị trí này (4 hướng ngang)
                    for (Direction dir : Direction.Type.HORIZONTAL) {
                        // Dùng isOpaqueFullCube để chắc chắn đó là một bức tường đặc
                        if (world.getBlockState(pos.offset(dir)).isOpaqueFullCube(world, pos.offset(dir))) {
                            solidWalls++;
                        }
                    }

                    // Nếu có 2 bức tường trở lên (tạo thành góc hoặc ngõ cụt) -> Chạy ngay tới đó
                    if (solidWalls >= 3) {
                        return net.minecraft.util.math.Vec3d.ofBottomCenter(pos);
                    }
                }
            }

            // Nếu quanh đó thực sự trống trải không có cái góc nào, đành đi dạo bình thường
            return super.getWanderTarget();
        }
    }
    // ================= ÂM THANH (SOUNDS) =================

    // Tiếng kêu ngẫu nhiên khi chuột đang đi lảng vảng
    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        // Mượn tiếng dơi vì nó the thé khá giống chuột
        return SoundEvents.ENTITY_BAT_AMBIENT;
    }

    // Tiếng kêu khi bị người chơi hoặc mob khác đánh trúng
    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_BAT_HURT;
    }

    // Tiếng kêu khi chuột "bay màu"
    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_BAT_DEATH;
    }

    // ================= TÙY CHỈNH ÂM ĐỘ (PITCH) =================
    @Override
    public float getSoundPitch() {
        // Mặc định pitch là 1.0. Chúng ta đẩy lên 1.5 - 1.8 để tiếng kêu ré lên, nhỏ xíu và giống chuột hơn.
        return (this.random.nextFloat() - this.random.nextFloat()) * 0.2f + 1.6f;
    }

    // (Tùy chọn) Chỉnh âm lượng nhỏ lại một chút để không bị ồn ào khi có nhiều chuột
    @Override
    protected float getSoundVolume() {
        return 0.3f; // Âm lượng 30% so với mob bình thường
    }
}