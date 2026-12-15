package birdy.block;

import birdy.entity.ModEntities;
import birdy.entity.client.landmob.chicken.ChickEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import org.jetbrains.annotations.Nullable;

public class ChickenEggBlock extends FallingBlock {
    public static final MapCodec<ChickenEggBlock> CODEC = createCodec(ChickenEggBlock::new);

    @Override
    protected MapCodec<ChickenEggBlock> getCodec() {
        return CODEC;
    }

    // Tối đa 3 quả trứng trên 1 block
    public static final IntProperty EGGS = IntProperty.of("eggs", 1, 3);
    // Giai đoạn ấp: 0 (Mới đặt), 1 (Nứt), 2 (Sắp nở)
    public static final IntProperty HATCH = IntProperty.of("hatch", 0, 2);
    // Trứng được thụ tinh hay chưa? (True = 50% nở, False = 10% nở)
    public static final BooleanProperty FERTILIZED = BooleanProperty.of("fertilized");

    // Khung va chạm (Hitbox) thay đổi theo số lượng trứng
    private static final VoxelShape ONE_EGG_SHAPE = Block.createCuboidShape(6.0, 0.0, 6.0, 10.0, 5.0, 10.0);
    private static final VoxelShape TWO_EGGS_SHAPE = Block.createCuboidShape(3.0, 0.0, 3.0, 13.0, 5.0, 13.0);
    private static final VoxelShape THREE_EGGS_SHAPE = Block.createCuboidShape(2.0, 0.0, 2.0, 14.0, 5.0, 14.0);

    public ChickenEggBlock(Settings settings) {
        super(settings);
        // KHÔNG CÒN HAS_NEST NỮA
        this.setDefaultState(this.stateManager.getDefaultState()
                .with(EGGS, 1)
                .with(HATCH, 0)
                .with(FERTILIZED, false));
    }

    // HÀM BẮT BUỘC ĐỂ GAME NHẬN DIỆN CÁC THUỘC TÍNH (Đã được thêm lại)
    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(EGGS, HATCH, FERTILIZED);
    }

    // ---------------------------------------------
    // LOGIC RƠI VÀ VỠ TRỨNG (GRAVITY)
    // ---------------------------------------------
    @Override
    public void onLanding(World world, BlockPos pos, BlockState fallingBlockState, BlockState currentStateInPos, FallingBlockEntity fallingBlockEntity) {
        world.playSound(null, pos, SoundEvents.BLOCK_SNIFFER_EGG_CRACK, SoundCategory.BLOCKS, 1.0f, 0.9f + world.random.nextFloat() * 0.2f);
        world.breakBlock(pos, false);
    }

    @Override
    public void onDestroyedOnLanding(World world, BlockPos pos, FallingBlockEntity fallingBlockEntity) {
        world.playSound(null, pos, SoundEvents.BLOCK_SNIFFER_EGG_CRACK, SoundCategory.BLOCKS, 1.0f, 0.9f + world.random.nextFloat() * 0.2f);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return switch (state.get(EGGS)) {
            case 1 -> ONE_EGG_SHAPE;
            case 2 -> TWO_EGGS_SHAPE;
            default -> THREE_EGGS_SHAPE;
        };
    }

    @Nullable
    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockState blockState = ctx.getWorld().getBlockState(ctx.getBlockPos());
        if (blockState.isOf(this)) {
            return blockState.with(EGGS, Math.min(3, blockState.get(EGGS) + 1));
        }
        return super.getPlacementState(ctx);
    }

    @Override
    public boolean canReplace(BlockState state, ItemPlacementContext context) {
        if (context.getStack().isOf(Items.EGG) && state.get(EGGS) < 3) {
            return true;
        }
        return super.canReplace(state, context);
    }

    // ---------------------------------------------
    // ĐIỀU KIỆN TỒN TẠI: PHẢI LÀ MẶT PHẲNG HOÀN CHỈNH
    // ---------------------------------------------
    @Override
    public boolean canPlaceAt(BlockState state, WorldView worldView, BlockPos pos) {
        BlockPos downPos = pos.down();
        BlockState downState = worldView.getBlockState(downPos);

        if (downState.isSideSolidFullSquare(worldView, downPos, net.minecraft.util.math.Direction.UP)) {
            return true;
        }

        if (worldView instanceof net.minecraft.world.World world) {
            net.minecraft.util.math.Box box = new net.minecraft.util.math.Box(pos);
            return !world.getEntitiesByClass(birdy.entity.client.landmob.chicken.NestEntity.class, box, entity -> true).isEmpty();
        }

        return false;
    }

    // ---------------------------------------------
    // LOGIC ẤP TRỨNG KHI NHẬN RANDOM TICK
    // ---------------------------------------------
    @Override
    public void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (random.nextInt(5) == 0) {
            int currentHatch = state.get(HATCH);

            if (currentHatch < 2) {
                world.playSound(null, pos, SoundEvents.BLOCK_SNIFFER_EGG_CRACK, SoundCategory.BLOCKS, 0.7f, 0.9f + random.nextFloat() * 0.2f);
                world.setBlockState(pos, state.with(HATCH, currentHatch + 1), 2);
            } else {
                tryHatchEgg(state, world, pos, random);
            }
        }
    }

    private void tryHatchEgg(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        boolean isFertilized = state.get(FERTILIZED);
        int eggs = state.get(EGGS);
        int hatchChance = isFertilized ? 50 : 2;

        // 1. Chỉ xét duyệt tỉ lệ nở cho ĐÚNG 1 QUẢ TRỨNG mỗi lần
        boolean success = random.nextInt(100) < hatchChance;
        if (success) {
            world.playSound(null, pos, SoundEvents.ENTITY_CHICKEN_EGG, SoundCategory.BLOCKS, 1.0f, 1.0f);

            ChickEntity chick = ModEntities.CHICK.create(world);
            if (chick != null) {
                chick.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
                world.spawnEntity(chick);
            }
        } else {
            // Quả trứng này bị ung/xịt
            world.playSound(null, pos, SoundEvents.BLOCK_SNIFFER_EGG_CRACK, SoundCategory.BLOCKS, 1.0f, 1.0f);
        }

        // 2. XỬ LÝ CÁC QUẢ TRỨNG CÒN LẠI (TRỌNG TÂM CỦA VIỆC NỞ ĐỘC LẬP)
        if (eggs > 1) {
            // Thay vì reset HATCH về 0, ta khóa HATCH ở mức 2.
            // Nhờ vậy, quả trứng tiếp theo KHÔNG BỊ KÉO LÙI THỜI GIAN!
            // Nó sẽ tự động nở ở ngay lần Random Tick tiếp theo của game.
            world.setBlockState(pos, state.with(EGGS, eggs - 1).with(HATCH, 2), 2);
        } else {
            // Quả cuối cùng đã nở (hoặc xịt) xong thì xóa khối
            world.breakBlock(pos, false);
        }
    }
    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient() && !player.isCreative()) {
            int eggCount = state.get(EGGS);
            Block.dropStack(world, pos, new ItemStack(Items.EGG, eggCount));
        }

        // KHÔNG CÒN LỆNH TRẢ LẠI Ổ GÀ Ở ĐÂY NỮA
        return super.onBreak(world, pos, state, player);
    }
}