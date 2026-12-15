package birdy.entity.client.landmob.duck;

import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class DuckModel extends GeoModel<DuckEntity> {

    @Override
    public Identifier getModelResource(DuckEntity object) {
        if (object.isBaby()) {
            return Identifier.of("birdy", "geo/baby_duck.geo.json");
        }
        return Identifier.of("birdy", "geo/duck.geo.json");
    }

    @Override
    public Identifier getTextureResource(DuckEntity object) {
        if (object.isBaby()) {
            return Identifier.of("birdy", "textures/entity/baby_duck.png");
        }
        // Vịt trống dùng duck2, vịt mái dùng duck1
        return object.isMale()
                ? Identifier.of("birdy", "textures/entity/duck2.png")
                : Identifier.of("birdy", "textures/entity/duck1.png");
    }

    @Override
    public Identifier getAnimationResource(DuckEntity object) {
        if (object.isBaby()) {
            return Identifier.of("birdy", "animations/baby_duck.animation.json");
        }
        return Identifier.of("birdy", "animations/duck.animation.json");
    }

    @Override
    public void setCustomAnimations(DuckEntity animatable, long instanceId, AnimationState<DuckEntity> animationState) {
        super.setCustomAnimations(animatable, instanceId, animationState);

        if (!animatable.isBaby()) {
            GeoBone head = getAnimationProcessor().getBone("head");
            if (head != null) {
                EntityModelData entityData = animationState.getData(DataTickets.ENTITY_MODEL_DATA);
                head.setRotX(entityData.headPitch() * MathHelper.RADIANS_PER_DEGREE);
                head.setRotY(entityData.netHeadYaw() * MathHelper.RADIANS_PER_DEGREE);
            }
        }
    }
}
