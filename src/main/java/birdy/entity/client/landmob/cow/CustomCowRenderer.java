package birdy.entity.client.landmob.cow;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class CustomCowRenderer extends GeoEntityRenderer<CustomCowEntity> {

    public CustomCowRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new CustomCowModel());
        this.shadowRadius = 0.7f;
    }

    @Override
    public void preRender(MatrixStack poseStack, CustomCowEntity animatable, BakedGeoModel model, VertexConsumerProvider bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {

        int variant = animatable.getVariant();

        if (variant == 3) {
            // Yak: đực 1.3, cái 1.25, con 0.7
            if (animatable.isBaby()) {
                poseStack.scale(0.7f, 0.7f, 0.7f);
                this.shadowRadius = 0.49f;
            } else if (!animatable.isMale()) {
                poseStack.scale(1.2f, 1.2f, 1.2f);
                this.shadowRadius = 0.875f;
            } else {
                poseStack.scale(1.25f, 1.25f, 1.25f);
                this.shadowRadius = 0.91f;
            }
        } else {
            // cow1 & cow2: đực 1.25, cái 1.2, con 0.6
            if (animatable.isBaby()) {
                poseStack.scale(0.6f, 0.6f, 0.6f);
                this.shadowRadius = 0.42f;
            } else if (!animatable.isMale()) {
                poseStack.scale(1.15f, 1.15f, 1.15f);
                this.shadowRadius = 0.84f;
            } else {
                poseStack.scale(1.2f, 1.2f, 1.2f);
                this.shadowRadius = 0.875f;
            }
        }

        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
    }
}
