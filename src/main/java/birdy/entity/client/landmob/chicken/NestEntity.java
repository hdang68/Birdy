package birdy.entity.client.landmob.chicken;
import birdy.block.ModBlocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.World;

public class NestEntity extends Entity {
    public NestEntity(EntityType<?> type, World world) {
        super(type, world);
    }

    @Override
    protected void initDataTracker(net.minecraft.entity.data.DataTracker.Builder builder) {}

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {}

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {}

    @Override
    public boolean canHit() {
        return true; // Bắt buộc bằng true để người chơi có thể đập vỡ nó
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (this.isInvulnerableTo(source)) return false;

        // Khi bị đập, rớt ra item và biến mất
        if (!this.getWorld().isClient && !this.isRemoved()) {
            this.dropItem(ModBlocks.NEST_ITEM);
            this.discard();
        }
        return true;
    }

    // Đã xóa hàm createSpawnPacket() vì không còn cần thiết ở các phiên bản mới
}