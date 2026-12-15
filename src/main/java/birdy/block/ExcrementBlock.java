package birdy.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

public class ExcrementBlock extends Block {

    // Tùy chỉnh kích thước Hitbox (Thu nhỏ lại thành một đống bẹp dưới đất)
    // Cú pháp: createCuboidShape(X_min, Y_min, Z_min, X_max, Y_max, Z_max) (Tối đa là 16)
    private static final VoxelShape SHAPE = Block.createCuboidShape(4.0, 0.0, 4.0, 12.0, 2.0, 12.0);

    public ExcrementBlock(Settings settings) {
        super(settings);
    }

    // Ghi đè hàm này để game áp dụng Hitbox nhỏ ở trên
    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }
    // --- HỆ THỐNG PHÂN HỦY SINH HỌC ---
    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        super.randomTick(state, world, pos, random);

        // Minecraft gửi Random Tick trung bình 68 giây / 1 lần cho mỗi khối.
        // Tung xúc xắc tỉ lệ 1/3 (khoảng 33%) để xóa khối.
        // Kết quả: Khối phân sẽ tồn tại trung bình khoảng 3 đến 4 phút dưới đất!
        if (random.nextInt(3) == 0) {

            // Xóa khối phân khỏi thế giới (False = không rớt ra Item)
            world.removeBlock(pos, false);

            // Bốc một chút khói đen mờ (Tạo cảm giác phân bón phân hủy)
            world.spawnParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, 3, 0.1, 0.1, 0.1, 0.01);
        }
    }
}