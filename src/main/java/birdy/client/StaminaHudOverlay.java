package birdy.client;

import birdy.util.IStaminaHorse;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.AbstractHorseEntity;

public class StaminaHudOverlay implements HudRenderCallback {

    @Override
    public void onHudRender(DrawContext drawContext, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null)
            return;

        Entity vehicle = client.player.getVehicle();
        if (vehicle instanceof AbstractHorseEntity && vehicle instanceof IStaminaHorse staminaHorse) {
            int maxStamina = staminaHorse.getMaxStamina();
            int currentStamina = staminaHorse.getStamina();

            if (maxStamina > 0) {
                int width = client.getWindow().getScaledWidth();
                int height = client.getWindow().getScaledHeight();

                // Chiều rộng 182px và tọa độ x căn giữa khớp hoàn toàn với Jump Bar của
                int barWidth = 180;
                int x = width / 2 - 90;
                // Đặt sát ngay mép trên của Jump Bar (Jump Bar bắt đầu từ height - 29)
                int y = height - 31;

                int filledWidth = Math.max(0,
                        Math.min(barWidth, (int) ((currentStamina / (float) maxStamina) * barWidth)));

                // 1. Rãnh nền tối mỏng viền 2px (hòa trộn với nền đen mờ của GUI Minecraft)
                drawContext.fill(x - 1, y - 1, x + barWidth + 1, y + 2, 0x99000000);

                // 2. Màu sắc thể lực đổ bóng 2 tầng pixel (Pixel Shading)
                boolean isLow = currentStamina < maxStamina * 0.25f;
                // Vàng hổ phách sáng / Đỏ sáng
                int highlightColor = isLow ? 0xFFFF5555 : 0xFFFFD042;
                // Vàng cam đổ bóng / Đỏ sẫm
                int shadowColor = isLow ? 0xFFA81B1B : 0xFFD48B12;

                if (filledWidth > 0) {
                    // Tầng trên (highlight 1px)
                    drawContext.fill(x, y, x + filledWidth, y + 1, highlightColor);
                    // Tầng dưới (shadow 1px) tạo độ sâu 3D như thanh EXP
                    drawContext.fill(x, y + 1, x + filledWidth, y + 2, shadowColor);
                }
            }
        }
    }
}
