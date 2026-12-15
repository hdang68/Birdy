package birdy.entity.ai;

import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.passive.CatEntity;
import net.minecraft.entity.passive.OcelotEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.EnumSet;

public class SeekShelterGoal extends Goal {
    private final PathAwareEntity mob;
    private final double speed;
    private final World world;
    private double targetX;
    private double targetY;
    private double targetZ;

    public SeekShelterGoal(PathAwareEntity mob, double speed) {
        this.mob = mob;
        this.speed = speed;
        this.world = mob.getWorld();
        // Định nghĩa loại hành vi: Đây là hành vi Di chuyển (MOVE)
        this.setControls(EnumSet.of(Goal.Control.MOVE));
    }

    // Điều kiện để hành vi này được kích hoạt
    @Override
    public boolean canStart() {
        if (this.mob.getRandom().nextInt(20) != 0) {
            return false;
        }

        if (this.mob.canBreatheInWater()) {
            return false;
        }

        // Tách riêng điều kiện thời tiết
        boolean isRaining = this.world.isRaining();
        boolean isNight = !this.world.isDay();
        boolean needsShelter;

        // NGOẠI LỆ CHO HỌ NHÀ MÈO:
        // Kiểm tra xem con vật này có phải là Mèo hoặc Báo không
        if (this.mob instanceof CatEntity || this.mob instanceof OcelotEntity) {
            // Nếu là Mèo/Báo, chúng chỉ đi tìm chỗ trú khi trời mưa
            needsShelter = isRaining;
        } else {
            // Các con vật khác (Bò, Lợn, Gà, Chó...) thì trốn cả mưa lẫn đêm tối
            needsShelter = isRaining || isNight;
        }

        // Nếu không cần trú ẩn, hủy hành động
        if (!needsShelter) {
            return false;
        }

        if (!this.world.isSkyVisible(this.mob.getBlockPos())) {
            return false;
        }

        Vec3d target = this.findShelter();
        if (target == null) {
            return false;
        }

        this.targetX = target.x;
        this.targetY = target.y;
        this.targetZ = target.z;
        return true;
    }

    // Điều kiện để tiếp tục chạy đến mục tiêu
    @Override
    public boolean shouldContinue() {
        return !this.mob.getNavigation().isIdle();
    }

    // Hành động bắt đầu di chuyển
    @Override
    public void start() {
        this.mob.getNavigation().startMovingTo(this.targetX, this.targetY, this.targetZ, this.speed);
    }

    // Thuật toán quét tìm mái che xung quanh (Đã tối ưu hóa)
    private Vec3d findShelter() {
        BlockPos mobPos = this.mob.getBlockPos();

        // iterateOutwards: Quét theo hình xoắn ốc từ vị trí con vật lan dần ra xung quanh
        // Bán kính: ngang 10 block, dọc 4 block
        for (BlockPos pos : BlockPos.iterateOutwards(mobPos, 10, 4, 10)) {

            // Kiểm tra block này có bị khuất bầu trời (có mái che) không
            if (!this.world.isSkyVisible(pos)) {
                BlockPos down = pos.down();

                // Đảm bảo chỗ trú ẩn là đất cứng (không chui xuống nước/dung nham)
                // và có đủ không gian 2 block để đứng
                if (this.world.getBlockState(down).isSolidBlock(this.world, down)
                        && this.world.getFluidState(pos).isEmpty()
                        && this.world.getBlockState(pos).getCollisionShape(this.world, pos).isEmpty()
                        && this.world.getBlockState(pos.up()).getCollisionShape(this.world, pos.up()).isEmpty()) {

                    // Tìm thấy mái che gần nhất -> Trả về tọa độ ngay lập tức
                    return Vec3d.ofBottomCenter(pos);
                }
            }
        }
        return null;
    }
}