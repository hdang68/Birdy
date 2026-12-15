package birdy.entity.client.landmob.elephant;

import birdy.BirdyMod;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class ElephantModel extends GeoModel<ElephantEntity> {

    @Override
    public Identifier getModelResource(ElephantEntity object) {
        return Identifier.of(BirdyMod.MOD_ID, "geo/elephant.geo.json");
    }

    @Override
    public Identifier getTextureResource(ElephantEntity object) {
        if (object.isBaby()) {
            return Identifier.of(BirdyMod.MOD_ID, "textures/entity/baby_elephant.png");
        }
        return Identifier.of(BirdyMod.MOD_ID, "textures/entity/elephant.png");
    }

    @Override
    public Identifier getAnimationResource(ElephantEntity animatable) {
        return Identifier.of(BirdyMod.MOD_ID, "animations/elephant.animation.json");
    }
}
