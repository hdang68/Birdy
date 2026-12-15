package birdy.entity.client.landmob.cow;

import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class CustomCowModel extends GeoModel<CustomCowEntity> {

    @Override
    public Identifier getModelResource(CustomCowEntity object) {
        // Biến thể 3 (Yak) dùng model riêng: yak.geo.json
        if (object.getVariant() == 3) {
            return Identifier.of("birdy", "geo/yak.geo.json");
        }
        // Biến thể 1 (cow1) và 2 (cow2) dùng chung cow.geo.json
        return Identifier.of("birdy", "geo/cow.geo.json");
    }

    @Override
    public Identifier getTextureResource(CustomCowEntity object) {
        int variant = object.getVariant();
        String gender = object.isMale() ? "male" : "female";

        if (variant == 3) {
            return Identifier.of("birdy", "textures/entity/yak" + gender + ".png");
        } else if (variant == 2) {
            return Identifier.of("birdy", "textures/entity/cow2" + gender + ".png");
        } else {
            return Identifier.of("birdy", "textures/entity/cow1" + gender + ".png");
        }
    }

    @Override
    public Identifier getAnimationResource(CustomCowEntity animatable) {
        // Cả 3 biến thể dùng chung animation cow.animation.json
        return Identifier.of("birdy", "animations/cow.animation.json");
    }

    @Override
    public void setCustomAnimations(CustomCowEntity animatable, long instanceId, AnimationState<CustomCowEntity> animationState) {
        super.setCustomAnimations(animatable, instanceId, animationState);

        GeoBone head = getAnimationProcessor().getBone("head");
        if (head != null && animatable.getEatGrassTimer() <= 0) {
            EntityModelData entityData = animationState.getData(DataTickets.ENTITY_MODEL_DATA);
            head.setRotX(entityData.headPitch() * MathHelper.RADIANS_PER_DEGREE);
            head.setRotY(entityData.netHeadYaw() * MathHelper.RADIANS_PER_DEGREE);
        }
    }
}
