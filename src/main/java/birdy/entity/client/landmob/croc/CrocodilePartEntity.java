package birdy.entity.client.landmob.croc;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * Hitbox phụ (multipart) cho đầu và đuôi cá sấu.
 * Khi bị tấn công bởi người chơi, vũ khí hoặc mũi tên, sát thương sẽ được chuyển trực tiếp vào cá sấu chính.
 */
public class CrocodilePartEntity extends Entity {
    @Nullable
    private CrocodileEntity owner;
    private final String partName;

    public CrocodilePartEntity(EntityType<CrocodilePartEntity> entityType, World world) {
        super(entityType, world);
        this.partName = "part";
        this.noClip = true;
    }

    public CrocodilePartEntity(EntityType<?> entityType, World world, CrocodileEntity owner, String partName) {
        super(entityType, world);
        this.owner = owner;
        this.partName = partName;
        this.noClip = true;
    }

    @Nullable
    public CrocodileEntity getOwner() {
        return this.owner;
    }

    public void setOwner(@Nullable CrocodileEntity owner) {
        this.owner = owner;
    }

    public String getPartName() {
        return this.partName;
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
    }

    @Override
    public boolean canHit() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isCollidable() {
        return false;
    }

    @Override
    public void pushAwayFrom(Entity entity) {
        // Không bị đẩy bởi mob khác
    }

    @Override
    public void setVelocity(Vec3d velocity) {
        // Không nhận velocity độc lập để luôn bám sát theo vị trí cá sấu
    }

    @Override
    public void addVelocity(double deltaX, double deltaY, double deltaZ) {
        // Không nhận velocity độc lập
    }

    @Override
    public boolean isPartOf(Entity entity) {
        return this == entity || (this.owner != null && this.owner == entity);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (this.owner != null) {
            if (source.getAttacker() == this.owner || source.getSource() == this.owner) {
                return true;
            }
            return this.owner.isInvulnerableTo(source);
        }
        return super.isInvulnerableTo(source);
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (this.isInvulnerableTo(source)) {
            return false;
        }
        if (this.owner != null && !this.owner.isRemoved()) {
            return this.owner.damage(source, amount);
        }
        return false;
    }

    @Override
    public ItemStack getPickBlockStack() {
        return this.owner != null ? this.owner.getPickBlockStack() : ItemStack.EMPTY;
    }

    @Override
    public boolean shouldSave() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.getWorld().isClient()) {
            if (this.owner == null || this.owner.isRemoved()) {
                this.discard();
            }
        }
    }
}
