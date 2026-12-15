package birdy.mixin;

import birdy.entity.client.landmob.croc.CrocodileEntity;
import birdy.network.CrocodileEscapePayload;
import birdy.network.HorseSprintPayload;
import birdy.util.IStaminaHorse;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.passive.AbstractHorseEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {

    @Inject(method = "canSprint", at = @At("HEAD"), cancellable = true)
    private void birdy$canSprintOnHorse(CallbackInfoReturnable<Boolean> cir) {
        ClientPlayerEntity player = (ClientPlayerEntity) (Object) this;
        if (player.hasVehicle() && player.getVehicle() instanceof AbstractHorseEntity horse) {
            if (horse instanceof IStaminaHorse staminaHorse && staminaHorse.getStamina() > 0) {
                cir.setReturnValue(player.input != null && player.input.hasForwardMovement() && !player.hasStatusEffect(StatusEffects.BLINDNESS));
            } else {
                cir.setReturnValue(false);
            }
        }
    }

    @Inject(method = "tickMovement", at = @At("TAIL"))
    private void birdy$handleHorseSprintInput(CallbackInfo ci) {
        ClientPlayerEntity player = (ClientPlayerEntity) (Object) this;
        if (player.hasVehicle() && player.getVehicle() instanceof AbstractHorseEntity horse) {
            if (horse instanceof IStaminaHorse staminaHorse) {
                boolean sprintKeyPressed = MinecraftClient.getInstance().options.sprintKey.isPressed();
                boolean canMoveForward = player.input != null && player.input.hasForwardMovement();
                
                boolean shouldSprint = (sprintKeyPressed || player.isSprinting()) && canMoveForward && staminaHorse.getStamina() > 0 && !player.hasStatusEffect(StatusEffects.BLINDNESS);

                if (shouldSprint) {
                    if (!player.isSprinting()) {
                        player.setSprinting(true);
                    }
                } else {
                    if (player.isSprinting()) {
                        player.setSprinting(false);
                    }
                }

                if (shouldSprint != staminaHorse.isHorseSprinting()) {
                    staminaHorse.setHorseSprinting(shouldSprint);
                    ClientPlayNetworking.send(new HorseSprintPayload(shouldSprint));
                }
            }
        }

        // Thoát đòn xoay của cá sấu bằng cách spam nhảy
        if (player.hasVehicle() && player.getVehicle() instanceof CrocodileEntity croc && croc.isSpinning()) {
            if (MinecraftClient.getInstance().options.jumpKey.wasPressed()) {
                ClientPlayNetworking.send(new CrocodileEscapePayload());
            }
        }
    }
}
