package birdy.mixin;

import birdy.util.IModdedPet;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.entity.ai.goal.UntamedActiveTargetGoal;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.ChickenEntity;

@Mixin(WolfEntity.class)
public abstract class WolfEntityMixin extends TameableEntity {

    protected WolfEntityMixin(EntityType<? extends TameableEntity> entityType, World world) {
        super(entityType, world);
    }

    @Inject(method = "initGoals", at = @At("TAIL"))
    private void addCustomGoals(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        // AI 1: Thêm Goal dạo chơi quanh nhà (Goal Selector quản lý di chuyển)
        this.goalSelector.add(5, new birdy.entity.ai.PetWanderAroundAnchorGoal(this, 1.0));

        // AI 2: Thêm tập tính săn mồi cho SÓI HOANG (Target Selector quản lý mục tiêu)
        // Số 7 là độ ưu tiên (ngang bằng với mức ưu tiên đi săn cừu, thỏ của sói mặc định)
        this.targetSelector.add(7, new UntamedActiveTargetGoal<>(this, PigEntity.class, false, null));
        this.targetSelector.add(7, new UntamedActiveTargetGoal<>(this, CowEntity.class, false, null));
        this.targetSelector.add(7, new UntamedActiveTargetGoal<>(this, ChickenEntity.class, false, null));
        this.targetSelector.add(3, new birdy.entity.ai.PetDefendLivestockGoal(this));
    }

    // Can thiệp vào sự kiện người chơi cầm vật phẩm click chuột phải vào Sói
    @Inject(method = "interactMob", at = @At("HEAD"), cancellable = true)
    private void customTamingLogic(PlayerEntity player, Hand hand, CallbackInfoReturnable<ActionResult> cir) {
        ItemStack itemStack = player.getStackInHand(hand);

        // ==========================================================
        // KỊCH BẢN 1: Người chơi cầm Xương và Sói CHƯA được thuần hóa
        // ==========================================================
        if (itemStack.isOf(Items.BONE) && !this.isTamed()) {
            if (this.getWorld().isClient) {
                // Đã sửa thành SUCCESS để đồng bộ với Server
                cir.setReturnValue(ActionResult.SUCCESS);
                return;
            }
            IModdedPet modPet = (IModdedPet) this;
            int currentAwareness = modPet.getAwareness();

            // Lấy số ngày hiện tại trong game (1 ngày = 24000 ticks)
            long currentDay = this.getWorld().getTimeOfDay() / 24000;
            long lastFed = modPet.getLastFedDay();

            // TRƯỜNG HỢP 1: Đã cho ăn trong ngày hôm nay rồi -> Chó no, từ chối ăn tiếp
            if (currentDay == lastFed) {
                this.getWorld().sendEntityStatus(this, (byte) 6); // Khói đen
                cir.setReturnValue(ActionResult.SUCCESS);
                return;
            }

            // BẮT ĐẦU CHO ĂN
            if (!player.getAbilities().creativeMode) {
                itemStack.decrement(1);
            }

            // TRƯỜNG HỢP 2: Bỏ đói (Skip ngày)
            if (lastFed != -1 && currentDay - lastFed > 1) {
                currentAwareness = Math.min(20, currentAwareness + 2);
            }

            currentAwareness--;

            // Cập nhật lại dữ liệu
            modPet.setAwareness(currentAwareness);
            modPet.setLastFedDay(currentDay);

            // TRƯỜNG HỢP 3: Kiểm tra xem đã đủ điểm để thuần hóa chưa
            if (currentAwareness <= 0) {
                // Thuần hóa thành công
                this.setOwner(player);

                // Lưu ý: Nếu method setTamed báo lỗi ở version của bạn, hãy xóa bớt 1 chữ true (thành: this.setTamed(true);)
                this.setTamed(true, true);

                // Cập nhật đồng bộ cả AI Goal và Animation model
                this.setSitting(false);
                this.setInSittingPose(false);

                this.navigation.stop();
                this.setTarget(null);

                // Bắn tim đỏ
                this.getWorld().sendEntityStatus(this, (byte) 7);
            } else {
                // Đang tiến triển
                this.getWorld().sendEntityStatus(this, (byte) 6);
            }

            cir.setReturnValue(ActionResult.SUCCESS);
            return;
        }

        // =========================================================================
        // KỊCH BẢN 2: Người chơi Ngồi xổm (Shift) + Click chuột phải vào Sói ĐÃ thuần hóa
        // =========================================================================
        if (this.isTamed() && this.isOwner(player) && player.isSneaking()) {
            if (this.getWorld().isClient) {
                cir.setReturnValue(ActionResult.SUCCESS);
                return;
            }
            IModdedPet modPet = (IModdedPet) this;

            // Đảo ngược trạng thái Wandering
            boolean newState = !modPet.isWanderingMode();
            modPet.setWanderingMode(newState);

            if (newState) {
                // Lưu tọa độ hiện tại làm tâm
                modPet.setWanderCenter(this.getBlockPos());

                // Ép chó đứng lên, đồng thời tắt pose ngồi ở client
                this.setSitting(false);
                this.setInSittingPose(false);

                // Hiệu ứng vui vẻ
                this.getWorld().sendEntityStatus(this, (byte) 7);
            } else {
                // Xóa tọa độ tâm
                modPet.setWanderCenter(null);

                // Hiệu ứng khói đen báo tắt
                this.getWorld().sendEntityStatus(this, (byte) 6);
            }

            cir.setReturnValue(ActionResult.SUCCESS);
            return;
        }
    }
}