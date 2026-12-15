package birdy.entity.client.landmob.pig;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class CustomPigRenderer extends GeoEntityRenderer<CustomPigEntity> {

    public CustomPigRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new CustomPigModel());
        this.shadowRadius = 0.7f;
    }

    @Override
    public void preRender(MatrixStack poseStack, CustomPigEntity animatable, BakedGeoModel model, VertexConsumerProvider bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {

        // Scale đồ họa: lợn con 0.6, lợn cái 1.2, lợn đực 1.3
        if (animatable.isBaby()) {
            poseStack.scale(0.6f, 0.6f, 0.6f);
            this.shadowRadius = 0.42f;
        } else if (!animatable.isMale()) {
            poseStack.scale(1.2f, 1.2f, 1.2f);
            this.shadowRadius = 0.84f;
        } else {
            poseStack.scale(1.3f, 1.3f, 1.3f);
            this.shadowRadius = 0.91f;
        }

        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
    }
}
