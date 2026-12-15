package birdy.entity.client.bird.eagle;

import birdy.BirdyMod;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class EagleModel extends GeoModel<EagleEntity> {
    @Override
    public Identifier getModelResource(EagleEntity object) {
        return Identifier.of(BirdyMod.MOD_ID, "geo/eagle.geo.json");
    }

    @Override
    public Identifier getTextureResource(EagleEntity object) {
        return Identifier.of(BirdyMod.MOD_ID, "textures/entity/eagle.png");
    }

    @Override
    public Identifier getAnimationResource(EagleEntity animatable) {
        return Identifier.of(BirdyMod.MOD_ID, "animations/eagle.animation.json");
    }
}