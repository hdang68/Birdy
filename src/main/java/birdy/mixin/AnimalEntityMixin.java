package birdy.mixin;

import birdy.entity.ai.SeekShelterGoal;
import birdy.entity.client.landmob.chicken.HenEntity;
import birdy.util.AnimalComfortHelper;
import birdy.util.AnimalTrampleHelper;
import birdy.util.IComfortableAnimal;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Target thẳng vào AnimalEntity thay vì MobEntity
@Mixin(AnimalEntity.class)
public abstract class AnimalEntityMixin extends PathAwareEntity implements IComfortableAnimal {

    @Unique
    private int comfortScore = 100;

    @Unique
    private int comfortCheckTimer = 100;

    @Unique
    private int ticksSinceLastGrass = 0;

    @Unique
    private BlockPos lastComfortPos = null;

    // Constructor ảo để file Mixin có thể kế thừa PathAwareEntity hợp lệ
    protected AnimalEntityMixin(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
    }

    @Override
    public int getComfortScore() {
        return this.comfortScore;
    }

    @Override
    public void setComfortScore(int score) {
        this.comfortScore = Math.max(0, Math.min(100, score));
    }

    @Override
    public int getTicksSinceLastGrass() {
        return this.ticksSinceLastGrass;
    }

    @Override
    public void setTicksSinceLastGrass(int ticks) {
        this.ticksSinceLastGrass = ticks;
    }

    @Override
    public void onAteGrass() {
        this.ticksSinceLastGrass = 0;
        this.setComfortScore(this.comfortScore + 6);
        if (!this.getWorld().isClient && this.getWorld() instanceof ServerWorld serverWorld) {
            AnimalEntity self = (AnimalEntity) (Object) this;
            serverWorld.spawnParticles(ParticleTypes.HAPPY_VILLAGER,
                    self.getX(), self.getY() + self.getHeight() * 0.5D, self.getZ(),
                    4, 0.3D, 0.2D, 0.3D, 0.02D);
        }
    }

    // Tiêm thẳng vào đuôi hàm khởi tạo (Sau khi các loài vật đã tự nạp AI riêng của chúng xong)
    @Inject(method = "<init>", at = @At("TAIL"))
    private void onInit(CallbackInfo ci) {
        // Chỉ thêm Goal ở phía Server để tránh lỗi bất đồng bộ
        if (!this.getWorld().isClient) {
            this.goalSelector.add(3, new SeekShelterGoal(this, 1.25D));
            this.comfortCheckTimer = 100 + this.random.nextInt(80);
        }
    }

    // Xử lý động vật giẫm nát cây trồng, kiểm tra Comfort định kỳ, và hoãn đẻ trứng gà nếu chưa đủ thoải mái
    @Inject(method = "tickMovement", at = @At("TAIL"))
    private void onTickMovement(CallbackInfo ci) {
        if (!this.getWorld().isClient) {
            AnimalEntity self = (AnimalEntity) (Object) this;
            this.ticksSinceLastGrass++;
            AnimalTrampleHelper.tryTrample(self);

            // Kiểm tra gà vanilla hoãn đẻ trứng nếu điểm thoải mái < 60
            if (self instanceof ChickenEntity chicken && !(chicken instanceof HenEntity)) {
                if (chicken.eggLayTime <= 1 && this.comfortScore < 60) {
                    chicken.eggLayTime = 200;
                }
            }

            // Đếm ngược kiểm tra Comfort định kỳ mỗi 5 - 10 giây (100 - 200 ticks)
            if (--this.comfortCheckTimer <= 0) {
                this.comfortCheckTimer = 140 + this.random.nextInt(60); // 7 - 10 giây
                this.lastComfortPos = AnimalComfortHelper.updateComfort(self, this, this.lastComfortPos);
            }
        }
    }

    // Phối giống: chỉ cho phép ăn thức ăn để vào trạng thái InLove khi Comfort >= 70
    @Inject(method = "interactMob", at = @At("HEAD"), cancellable = true)
    private void checkComfortForBreeding(PlayerEntity player, Hand hand, CallbackInfoReturnable<ActionResult> cir) {
        AnimalEntity self = (AnimalEntity) (Object) this;
        ItemStack stack = player.getStackInHand(hand);

        if (self.isBreedingItem(stack)) {
            int age = self.getBreedingAge();
            // Chỉ kiểm tra khi con vật trưởng thành và chưa vào trạng thái phát tình (loveTicks <= 0)
            if (age == 0 && !self.isInLove()) {
                if (this.comfortScore < 70) {
                    if (!self.getWorld().isClient && self.getWorld() instanceof ServerWorld serverWorld) {
                        // Hiện particle khói xám thể hiện từ chối / khó chịu
                        serverWorld.spawnParticles(ParticleTypes.SMOKE,
                                self.getX(), self.getY() + self.getHeight() * 0.7D, self.getZ(),
                                6, 0.25D, 0.2D, 0.25D, 0.05D);
                        self.playSound(SoundEvents.ENTITY_VILLAGER_NO, 0.6F, 1.2F);
                    }
                    cir.setReturnValue(ActionResult.SUCCESS);
                }
            }
        }
    }

    // Chặn hàm canEat nếu Comfort < 70 để ngăn các nguồn khác ép con vật vào trạng thái InLove
    @Inject(method = "canEat", at = @At("HEAD"), cancellable = true)
    private void checkComfortCanEat(CallbackInfoReturnable<Boolean> cir) {
        if (this.comfortScore < 70) {
            cir.setReturnValue(false);
        }
    }

    // Lưu dữ liệu Comfort vào NBT
    @Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
    private void writeComfortNbt(NbtCompound nbt, CallbackInfo ci) {
        nbt.putInt("ComfortScore", this.comfortScore);
        nbt.putInt("TicksSinceLastGrass", this.ticksSinceLastGrass);
        if (this.lastComfortPos != null) {
            nbt.putLong("LastComfortPos", this.lastComfortPos.asLong());
        }
    }

    // Đọc dữ liệu Comfort từ NBT
    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void readComfortNbt(NbtCompound nbt, CallbackInfo ci) {
        if (nbt.contains("ComfortScore")) {
            this.comfortScore = nbt.getInt("ComfortScore");
        } else {
            this.comfortScore = 100;
        }
        if (nbt.contains("TicksSinceLastGrass")) {
            this.ticksSinceLastGrass = nbt.getInt("TicksSinceLastGrass");
        }
        if (nbt.contains("LastComfortPos")) {
            this.lastComfortPos = BlockPos.fromLong(nbt.getLong("LastComfortPos"));
        }
    }
}
