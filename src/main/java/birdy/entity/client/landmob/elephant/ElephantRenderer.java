package birdy.entity.client.landmob.elephant;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ElephantRenderer extends GeoEntityRenderer<ElephantEntity> {

    public ElephantRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new ElephantModel());
        this.shadowRadius = 1.2F;
    }

    @Override
    public void preRender(MatrixStack poseStack, ElephantEntity animatable, BakedGeoModel model, VertexConsumerProvider bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
        if (animatable.isBaby()) {
            poseStack.scale(0.4F, 0.4F, 0.4F);
            this.shadowRadius = 0.48F;
        } else {
            poseStack.scale(1.0F, 1.0F, 1.0F);
            this.shadowRadius = 1.2F;
        }
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
    }
}
