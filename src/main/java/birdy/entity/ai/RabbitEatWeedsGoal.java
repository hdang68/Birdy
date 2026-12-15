package birdy.entity.ai;

import birdy.block.ModBlocks;
import birdy.util.IPoopingMob;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ai.goal.MoveToTargetPosGoal;
import net.minecraft.entity.passive.RabbitEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;

public class RabbitEatWeedsGoal extends MoveToTargetPosGoal {
    private final RabbitEntity rabbit;
    private int eatTick = 0;
    private boolean isEating = false;
    private int customCooldown = 0;

    public RabbitEatWeedsGoal(RabbitEntity rabbit, double speed, int range) {
        super(rabbit, speed, range, 1);
        this.rabbit = rabbit;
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
        // Tần suất chậm hơn dê (Dê là 80, thỏ 120)
        // Set cooldown sau khi ăn xong hoặc hủy để thỏ không ăn liên tục
        this.customCooldown = 120 + this.rabbit.getRandom().nextInt(120);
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
        if (this.isEating) {
            // Khóa phanh, bắt Thỏ đứng im tuyệt đối và nhìn vào ngọn cỏ
            this.rabbit.getNavigation().stop();
            this.rabbit.getLookControl().lookAt(this.targetPos.getX() + 0.5, this.targetPos.getY(), this.targetPos.getZ() + 0.5);

            if (this.eatTick > 0) {
                this.eatTick--;

                // Khi đến đúng tick số 0 -> Đớp cỏ
                if (this.eatTick == 0) {
                    World world = this.rabbit.getWorld();
                    BlockPos plantPos = this.targetPos.up();
                    BlockState plantState = world.getBlockState(plantPos);

                    if (plantState.isOf(Blocks.SHORT_GRASS) || plantState.isOf(Blocks.TALL_GRASS) || plantState.isOf(Blocks.FERN) || plantState.isOf(Blocks.LARGE_FERN) || plantState.isOf(Blocks.SWEET_BERRY_BUSH)) {
                        // 1. Phá hủy ngọn cỏ và hồi máu
                        world.breakBlock(plantPos, true);
                        this.rabbit.heal(1.0F);
                        // Dùng âm thanh cắn của thỏ (thường dùng khi ăn cà rốt)
                        world.playSound(null, plantPos, net.minecraft.sound.SoundEvents.ENTITY_RABBIT_ATTACK, net.minecraft.sound.SoundCategory.NEUTRAL, 1.0F, 1.0F);

                        // 2. Logic thải phân
                        if (!world.isClient() && this.rabbit instanceof IPoopingMob pooper) {
                            int count = pooper.getGrassEatenCount() + 1;
                            pooper.setGrassEatenCount(count);

                            // Tần suất thải phân chậm hơn dê. Dê 0.025f, Thỏ 0.01f.
                            float poopChance = count * 0.02f;

                            if (this.rabbit.getRandom().nextFloat() < poopChance) {
                                pooper.setGrassEatenCount(0);
                                BlockPos poopPos = this.rabbit.getBlockPos();

                                if (world.getBlockState(poopPos).isAir()) {
                                    world.setBlockState(poopPos, ModBlocks.EXCREMENT.getDefaultState(), 3);
                                    world.playSound(null, poopPos, net.minecraft.sound.SoundEvents.BLOCK_SLIME_BLOCK_PLACE, net.minecraft.sound.SoundCategory.NEUTRAL, 0.8F, 1.2F);
                                } else {
                                    this.rabbit.dropItem(ModBlocks.EXCREMENT.asItem());
                                }
                            }
                        }
                    }
                }
            }
        } else {
            super.tick(); // Trả quyền cho game tự dẫn đường

            if (this.hasReached()) {
                this.isEating = true;
                this.eatTick = 25; // Thời gian thực hiện animation
                this.rabbit.getNavigation().stop();
            }
        }
    }

    @Override
    public boolean shouldContinue() {
        return this.isEating ? this.eatTick > 0 : super.shouldContinue();
    }
}
