package birdy.item;

import birdy.block.DuckEggBlock;
import birdy.block.ModBlocks;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.EggEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class DuckEggItem extends Item {

    public DuckEggItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        PlayerEntity player = context.getPlayer();
        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        BlockState state = world.getBlockState(pos);

        // 1. Nếu click vào khối trứng vịt đã có sẵn và còn chỗ (< 3 quả)
        if (state.isOf(ModBlocks.DUCK_EGG_BLOCK) && state.get(DuckEggBlock.EGGS) < 3) {
            world.setBlockState(pos, state.with(DuckEggBlock.EGGS, state.get(DuckEggBlock.EGGS) + 1), 3);
            world.playSound(player, pos, SoundEvents.ENTITY_CHICKEN_EGG, SoundCategory.BLOCKS, 1.0f, 0.8f);
            if (player != null && !player.isCreative()) {
                context.getStack().decrement(1);
            }
            return ActionResult.SUCCESS;
        }

        // 2. Đặt khối trứng vịt mới xuống vị trí phù hợp
        ItemPlacementContext placementContext = new ItemPlacementContext(context);
        if (placementContext.canPlace()) {
            BlockPos placePos = placementContext.getBlockPos();
            BlockState stateToPlace = ModBlocks.DUCK_EGG_BLOCK.getPlacementState(placementContext);
            if (stateToPlace != null && stateToPlace.canPlaceAt(world, placePos)) {
                world.setBlockState(placePos, stateToPlace, 3);
                world.playSound(player, placePos, SoundEvents.ENTITY_CHICKEN_EGG, SoundCategory.BLOCKS, 1.0f, 0.8f);
                if (player != null && !player.isCreative()) {
                    context.getStack().decrement(1);
                }
                return ActionResult.SUCCESS;
            }
        }

        return super.useOnBlock(context);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack itemStack = user.getStackInHand(hand);
        world.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.ENTITY_EGG_THROW, SoundCategory.PLAYERS, 0.5F, 0.4F / (world.getRandom().nextFloat() * 0.4F + 0.8F));
        if (!world.isClient) {
            EggEntity eggEntity = new EggEntity(world, user);
            eggEntity.setItem(itemStack);
            eggEntity.setVelocity(user, user.getPitch(), user.getYaw(), 0.0F, 1.5F, 1.0F);
            world.spawnEntity(eggEntity);
        }

        user.incrementStat(Stats.USED.getOrCreateStat(this));
        if (!user.getAbilities().creativeMode) {
            itemStack.decrement(1);
        }

        return TypedActionResult.success(itemStack, world.isClient());
    }
}
