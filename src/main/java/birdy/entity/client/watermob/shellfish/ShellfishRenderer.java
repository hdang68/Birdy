package birdy.entity.client.watermob.shellfish;

import birdy.entity.ModEntities;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ShellfishRenderer extends GeoEntityRenderer<ShellfishEntity> {

    public ShellfishRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new ShellfishModel());
    }

    @Override
    public void render(ShellfishEntity entity, float entityYaw, float partialTick, MatrixStack poseStack,
                       VertexConsumerProvider bufferSource, int packedLight) {

        // --- THIẾT LẬP KÍCH THƯỚC CỐ ĐỊNH ---
        // King Crab và Lobster có kích thước 1.5, các loài nhỏ hơn (Crab, Shrimp) là 0.8
        float scale = (entity.getType() == ModEntities.KING_CRAB || entity.getType() == ModEntities.LOBSTER) ? 1.5f : 0.7f;

        // Áp dụng scale vào mô hình render
        poseStack.push();
        poseStack.scale(scale, scale, scale);

        // Kích thước bóng dưới chân đồng bộ với cơ thể
        this.shadowRadius = 0.4f * scale;

        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);

        poseStack.pop();
    }
}