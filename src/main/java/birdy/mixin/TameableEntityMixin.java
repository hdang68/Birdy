package birdy.mixin;

import birdy.util.IModdedPet;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TameableEntity.class)
public abstract class TameableEntityMixin extends AnimalEntity implements IModdedPet {

    // Các biến custom chúng ta tiêm vào
    private int customAwareness = -1; // -1 nghĩa là chưa khởi tạo
    private long lastFedDay = -1;
    private boolean isWandering = false;
    private BlockPos wanderCenter = null;

    protected TameableEntityMixin(EntityType<? extends AnimalEntity> entityType, World world) {
        super(entityType, world);
    }

    // 1. Khởi tạo Awareness ngẫu nhiên khi sinh ra
    @Inject(method = "<init>", at = @At("TAIL"))
    private void initCustomStats(CallbackInfo ci) {
        if (!this.getWorld().isClient && customAwareness == -1) {
            // Độ cảnh giác ngẫu nhiên từ 5 đến 15
            this.customAwareness = 5 + this.random.nextInt(11);
        }
    }

    // 2. Logic lưu/đọc dữ liệu (NBT) để không mất khi thoát game
    @Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
    private void saveCustomData(NbtCompound nbt, CallbackInfo ci) {
        nbt.putInt("Awareness", this.customAwareness);
        nbt.putLong("LastFedDay", this.lastFedDay);
        nbt.putBoolean("IsWandering", this.isWandering);
        if (this.wanderCenter != null) {
            nbt.putLong("WanderCenter", this.wanderCenter.asLong());
        }
    }

    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void loadCustomData(NbtCompound nbt, CallbackInfo ci) {
        if (nbt.contains("Awareness")) {
            this.customAwareness = nbt.getInt("Awareness");
        }
        if (nbt.contains("LastFedDay")) {
            this.lastFedDay = nbt.getLong("LastFedDay");
        }
        if (nbt.contains("IsWandering")) {
            this.isWandering = nbt.getBoolean("IsWandering");
        }
        if (nbt.contains("WanderCenter")) {
            this.wanderCenter = BlockPos.fromLong(nbt.getLong("WanderCenter"));
        }
    }


    // Triển khai các hàm của Interface (Getter/Setter)
    @Override public int getAwareness() { return this.customAwareness; }
    @Override public void setAwareness(int awareness) { this.customAwareness = awareness; }
    @Override public long getLastFedDay() { return this.lastFedDay; }
    @Override public void setLastFedDay(long day) { this.lastFedDay = day; }
    @Override public boolean isWanderingMode() { return this.isWandering; }
    @Override public void setWanderingMode(boolean wandering) { this.isWandering = wandering; }
    @Override public BlockPos getWanderCenter() { return this.wanderCenter; }
    @Override public void setWanderCenter(BlockPos pos) { this.wanderCenter = pos; }
}