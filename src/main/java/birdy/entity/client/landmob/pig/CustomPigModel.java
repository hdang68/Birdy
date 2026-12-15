package birdy.entity.client.landmob.pig;

import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class CustomPigModel extends GeoModel<CustomPigEntity> {

    @Override
    public Identifier getModelResource(CustomPigEntity object) {
        return Identifier.of("birdy", "geo/pig.geo.json");
    }

    @Override
    public Identifier getTextureResource(CustomPigEntity object) {
        int variant = object.getVariant();
        if (variant < 1 || variant > 3) {
            variant = 1;
        }
        String gender = object.isMale() ? "male" : "female";
        return Identifier.of("birdy", "textures/entity/pig" + variant + gender + ".png");
    }

    @Override
    public Identifier getAnimationResource(CustomPigEntity animatable) {
        return Identifier.of("birdy", "animations/pig.animation.json");
    }

    @Override
    public void setCustomAnimations(CustomPigEntity animatable, long instanceId, AnimationState<CustomPigEntity> animationState) {
        super.setCustomAnimations(animatable, instanceId, animationState);

        GeoBone head = getAnimationProcessor().getBone("head");

        if (head != null) {
            EntityModelData entityData = animationState.getData(DataTickets.ENTITY_MODEL_DATA);

            // Ép xương quay theo tọa độ của Entity
            head.setRotX(entityData.headPitch() * MathHelper.RADIANS_PER_DEGREE);
            head.setRotY(entityData.netHeadYaw() * MathHelper.RADIANS_PER_DEGREE);
        }
    }
}
