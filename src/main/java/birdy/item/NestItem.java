package birdy.item;

import birdy.entity.ModEntities;
import birdy.entity.client.landmob.chicken.NestEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

public class NestItem extends Item {
    public NestItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        // Lấy tọa độ khối không khí bên trên khối vừa click
        BlockPos pos = context.getBlockPos().offset(context.getSide());

        // Tránh việc người chơi spam đặt chục cái ổ gà chồng lên nhau
        if (!world.getNonSpectatingEntities(NestEntity.class, new Box(pos)).isEmpty()) {
            return ActionResult.FAIL;
        }

        if (!world.isClient) {
            NestEntity nest = ModEntities.NEST_ENTITY.create(world);
            if (nest != null) {
                // Căn chính giữa ô vuông
                nest.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
                world.spawnEntity(nest);

                // Trừ đi 1 vật phẩm trên tay nếu chơi Sinh tồn
                if (context.getPlayer() != null && !context.getPlayer().isCreative()) {
                    context.getStack().decrement(1);
                }
            }
        }
        return ActionResult.success(world.isClient);
    }
}