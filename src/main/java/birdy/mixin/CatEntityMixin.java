package birdy.mixin;

import birdy.util.IModdedPet;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.CatEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import birdy.entity.client.landmob.rat.MouseEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
@Mixin(CatEntity.class)
public abstract class CatEntityMixin extends TameableEntity {

    protected CatEntityMixin(EntityType<? extends TameableEntity> entityType, World world) {
        super(entityType, world);
    }

    // Can thiệp vào quá trình khởi tạo (spawn) của Mèo
    @Inject(method = "<init>", at = @At("TAIL"))
    private void initCatStats(CallbackInfo ci) {
        if (this.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_STEP_HEIGHT) != null) {
            this.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_STEP_HEIGHT).setBaseValue(2.0);
        }
        // BỔ SUNG: Xóa bỏ lệnh cấm đi qua hàng rào của AI (Đưa penalty từ -1.0 về 0.0)
        this.setPathfindingPenalty(net.minecraft.entity.ai.pathing.PathNodeType.FENCE, 0.0F);
    }

    @Inject(method = "initGoals", at = @At("TAIL"))
    private void addCustomGoals(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        // 1. Goal dạo chơi quanh nhà cho Mèo (Đã làm trước đó)
        this.goalSelector.add(5, new birdy.entity.ai.PetWanderAroundAnchorGoal(this, 1.0));

        // 2. THÊM MỚI: AI Săn chuột cho Mèo
        this.targetSelector.add(7, new ActiveTargetGoal<>(this, MouseEntity.class, 10, true, false, target -> {
            IModdedPet modPet = (IModdedPet) this;

            // Mèo sẽ đuổi giết chuột nếu thỏa mãn 1 trong 2 điều kiện:
            // - Điều kiện 1: Là mèo hoang (!this.isTamed())
            // - Điều kiện 2: Đã thuần hóa nhưng đang được thả rông (this.isTamed() && modPet.isWanderingMode())
            return !this.isTamed() || modPet.isWanderingMode();
        }));
    }

    @Inject(method = "interactMob", at = @At("HEAD"), cancellable = true)
    private void customTamingLogic(PlayerEntity player, Hand hand, CallbackInfoReturnable<ActionResult> cir) {
        ItemStack itemStack = player.getStackInHand(hand);

        // Kiểm tra xem vật phẩm trên tay có phải là thức ăn cho mèo không (Cá tuyết hoặc Cá hồi)
        boolean isCatFood = itemStack.isOf(Items.COD) || itemStack.isOf(Items.SALMON);

        // ==========================================================
        // KỊCH BẢN 1: Cho mèo hoang ăn
        // ==========================================================
        if (isCatFood && !this.isTamed()) {
            if (this.getWorld().isClient) {
                cir.setReturnValue(ActionResult.SUCCESS);
                return;
            }
            IModdedPet modPet = (IModdedPet) this;
            int currentAwareness = modPet.getAwareness();

            long currentDay = this.getWorld().getTimeOfDay() / 24000;
            long lastFed = modPet.getLastFedDay();

            // Đã ăn rồi thì chê
            if (currentDay == lastFed) {
                this.getWorld().sendEntityStatus(this, (byte) 6);
                cir.setReturnValue(ActionResult.SUCCESS);
                return;
            }

            if (!player.getAbilities().creativeMode) {
                itemStack.decrement(1);
            }

            // Bỏ đói quá 1 ngày bị phạt
            if (lastFed != -1 && currentDay - lastFed > 1) {
                currentAwareness = Math.min(20, currentAwareness + 2);
            }

            // Được ăn giảm 1 cảnh giác
            currentAwareness--;

            modPet.setAwareness(currentAwareness);
            modPet.setLastFedDay(currentDay);

            // Kiểm tra thuần hóa
            if (currentAwareness <= 0) {
                this.setOwner(player);
                this.setTamed(true, true);
                this.setSitting(false);
                this.setInSittingPose(false);
                this.navigation.stop();
                this.setTarget(null);
                this.getWorld().sendEntityStatus(this, (byte) 7);
            } else {
                this.getWorld().sendEntityStatus(this, (byte) 6);
            }

            cir.setReturnValue(ActionResult.SUCCESS);
            return;
        }

        // =========================================================================
        // KỊCH BẢN 2: Ngồi xổm (Shift) + Click chuột phải vào Mèo ĐÃ thuần hóa
        // =========================================================================
        if (this.isTamed() && this.isOwner(player) && player.isSneaking()) {
            if (this.getWorld().isClient) {
                cir.setReturnValue(ActionResult.SUCCESS);
                return;
            }
            IModdedPet modPet = (IModdedPet) this;

            boolean newState = !modPet.isWanderingMode();
            modPet.setWanderingMode(newState);

            if (newState) {
                modPet.setWanderCenter(this.getBlockPos());
                this.setSitting(false);
                this.setInSittingPose(false);
                this.getWorld().sendEntityStatus(this, (byte) 7);
            } else {
                modPet.setWanderCenter(null);
                this.getWorld().sendEntityStatus(this, (byte) 6);
            }

            cir.setReturnValue(ActionResult.SUCCESS);
            return;
        }
    }
}