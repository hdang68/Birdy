package birdy.entity.client.landmob.lion;

import birdy.BirdyMod;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class LionModel extends GeoModel<LionEntity> {
    @Override
    public Identifier getModelResource(LionEntity object) {
        if (object.isMale()) {
            return Identifier.of(BirdyMod.MOD_ID, "geo/lion_male.geo.json");
        } else {
            return Identifier.of(BirdyMod.MOD_ID, "geo/lion_female.geo.json");
        }
    }

    @Override
    public Identifier getTextureResource(LionEntity object) {
        // Kiểm tra giới tính để đổi Texture
        if (object.isMale()) {
            return Identifier.of(BirdyMod.MOD_ID, "textures/entity/lion_male.png");
        } else {
            return Identifier.of(BirdyMod.MOD_ID, "textures/entity/lion_female.png");
        }
    }

    @Override
    public Identifier getAnimationResource(LionEntity animatable) {
        return Identifier.of(BirdyMod.MOD_ID, "animations/lion.animation.json");
    }
}