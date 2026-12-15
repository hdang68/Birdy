package birdy.block;

import net.minecraft.block.AttachedStemBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.block.StemBlock;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

public class RichFarmlandBlock extends FarmlandBlock {

    // Số vụ mùa đất phân có thể nuôi dưỡng (mặc định 3 vụ)
    public static final IntProperty NUTRITION = IntProperty.of("nutrition", 1, 3);
    public static final int MAX_NUTRITION = 3;

    public RichFarmlandBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState()
                .with(MOISTURE, 0)
                .with(NUTRITION, MAX_NUTRITION));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(NUTRITION);
    }

    /**
     * Tiêu hao 1 vụ mùa của ô đất phân khi thu hoạch cây chín.
     * Nuôi dưỡng được 3 vụ cây (3 -> 2 -> 1 -> Farmland thường).
     */
    public static void consumeHarvest(World world, BlockPos farmlandPos) {
        if (world.isClient()) return;
        BlockState state = world.getBlockState(farmlandPos);
        if (!state.isOf(ModBlocks.RICH_FARMLAND)) return;

        int nutrition = state.contains(NUTRITION) ? state.get(NUTRITION) : 1;
        int moisture = state.contains(FarmlandBlock.MOISTURE) ? state.get(FarmlandBlock.MOISTURE) : 7;

        if (nutrition > 1) {
            // Giảm 1 tầng dinh dưỡng (vẫn còn vụ sau)
            world.setBlockState(farmlandPos, state.with(NUTRITION, nutrition - 1), Block.NOTIFY_ALL);
            if (world instanceof ServerWorld serverWorld) {
                // Hạt mùn xanh lá cây báo hiệu đất vẫn còn phân cho các vụ sau
                serverWorld.spawnParticles(ParticleTypes.COMPOSTER,
                        farmlandPos.getX() + 0.5, farmlandPos.getY() + 1.0, farmlandPos.getZ() + 0.5,
                        6, 0.2, 0.1, 0.2, 0.02);
            }
        } else {
            // Đã hết toàn bộ 3 vụ mùa -> Hoàn trả lại thành Farmland thường
            world.setBlockState(farmlandPos, Blocks.FARMLAND.getDefaultState().with(FarmlandBlock.MOISTURE, moisture), Block.NOTIFY_ALL);
            if (world instanceof ServerWorld serverWorld) {
                // Khói mờ báo hiệu phân bón đã cạn kiệt hoàn toàn
                serverWorld.spawnParticles(ParticleTypes.SMOKE,
                        farmlandPos.getX() + 0.5, farmlandPos.getY() + 0.9, farmlandPos.getZ() + 0.5,
                        4, 0.2, 0.05, 0.2, 0.01);
            }
        }
    }

    /**
     * Hoàn trả ô đất phân trực tiếp về đất thường (dùng khi đất khô cằn hoặc cần reset ngay).
     */
    public static void revertToNormalFarmland(ServerWorld world, BlockPos pos, BlockState state) {
        if (!state.isOf(ModBlocks.RICH_FARMLAND)) return;
        int moisture = state.contains(FarmlandBlock.MOISTURE) ? state.get(FarmlandBlock.MOISTURE) : 7;
        world.setBlockState(pos, Blocks.FARMLAND.getDefaultState().with(FarmlandBlock.MOISTURE, moisture), Block.NOTIFY_ALL);
        world.spawnParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 4, 0.2, 0.05, 0.2, 0.01);
    }

    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        // Vẫn giữ logic độ ẩm và biến thành đất cằn cỗi của Farmland mặc định nếu mất nước
        super.randomTick(state, world, pos, random);

        if (!world.getBlockState(pos).isOf(this)) {
            return;
        }

        BlockPos upPos = pos.up();
        BlockState upState = world.getBlockState(upPos);

        // 1. Ô đất bỏ trống không có cây: phân bón sẽ bay hơi / hao hụt dần theo thời gian
        if (upState.isAir()) {
            if (random.nextInt(16) == 0) {
                consumeHarvest(world, pos);
            }
            return;
        }

        // 2. Cây trồng thông thường (lúa, cà rốt, khoai tây, củ dền,...)
        if (upState.getBlock() instanceof CropBlock cropBlock) {
            // Nếu cây đã chín tối đa -> Chờ người chơi thu hoạch, không cần thúc thêm
            if (cropBlock.isMature(upState)) {
                return;
            }

            // Tỉ lệ kích thích tăng trưởng vừa phải (1 trong 8 lần random tick, ~12.5%)
            if (random.nextInt(8) == 0) {
                int ageBefore = cropBlock.getAge(upState);
                upState.randomTick(world, upPos, random);
                BlockState afterState = world.getBlockState(upPos);

                if (afterState.getBlock() instanceof CropBlock afterCrop) {
                    int ageAfter = afterCrop.getAge(afterState);
                    if (ageAfter > ageBefore) {
                        // Chỉ bắn hiệu ứng hạt bột xương khi cây THỰC SỰ lớn thêm 1 bậc
                        world.syncWorldEvent(2005, upPos, 0);
                    }
                }
            }
            return;
        }

        // 3. Cuống dưa hấu / bí ngô (StemBlock)
        if (upState.getBlock() instanceof StemBlock) {
            if (random.nextInt(8) == 0) {
                int ageBefore = upState.get(StemBlock.AGE);
                upState.randomTick(world, upPos, random);
                BlockState afterState = world.getBlockState(upPos);

                if (afterState.getBlock() instanceof AttachedStemBlock) {
                    world.syncWorldEvent(2005, upPos, 0);
                    // Khi mọc quả thành công -> tiêu hao 1 vụ
                    consumeHarvest(world, pos);
                } else if (afterState.getBlock() instanceof StemBlock) {
                    int ageAfter = afterState.get(StemBlock.AGE);
                    if (ageAfter > ageBefore) {
                        world.syncWorldEvent(2005, upPos, 0);
                    }
                }
            }
        }
    }
}