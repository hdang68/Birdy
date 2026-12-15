package birdy.mixin;

import birdy.entity.ai.RabbitEatWeedsGoal;
import birdy.util.IPoopingMob;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.RabbitEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RabbitEntity.class)
public abstract class RabbitEntityMixin extends AnimalEntity implements IPoopingMob {

    @Unique
    private int birdy$grassEatenCount = 0;

    protected RabbitEntityMixin(EntityType<? extends AnimalEntity> entityType, World world) {
        super(entityType, world);
    }

    @Override
    public int getGrassEatenCount() {
        return this.birdy$grassEatenCount;
    }

    @Override
    public void setGrassEatenCount(int count) {
        this.birdy$grassEatenCount = count;
    }

    @Inject(method = "initGoals", at = @At("TAIL"))
    private void birdy$addEatWeedsGoal(CallbackInfo ci) {
        if (!this.getWorld().isClient) {
            // Mức ưu tiên 3 hoặc 4
            this.goalSelector.add(4, new RabbitEatWeedsGoal((RabbitEntity)(Object)this, 1.2D, 16));
        }
    }

    @Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
    private void birdy$writeCustomDataToNbt(NbtCompound nbt, CallbackInfo ci) {
        nbt.putInt("BirdyGrassEatenCount", this.birdy$grassEatenCount);
    }

    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void birdy$readCustomDataFromNbt(NbtCompound nbt, CallbackInfo ci) {
        if (nbt.contains("BirdyGrassEatenCount")) {
            this.birdy$grassEatenCount = nbt.getInt("BirdyGrassEatenCount");
        }
    }
}
