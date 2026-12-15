package birdy.entity.client.landmob.grizzly;

import birdy.BirdyMod;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class GrizzlyBearModel extends GeoModel<GrizzlyBearEntity> {
    @Override
    public Identifier getModelResource(GrizzlyBearEntity object) {
        return Identifier.of(BirdyMod.MOD_ID, "geo/grizzlybear.geo.json");
    }

    @Override
    public Identifier getTextureResource(GrizzlyBearEntity object) {
        return Identifier.of(BirdyMod.MOD_ID, "textures/entity/grizzlybear.png");
    }

    @Override
    public Identifier getAnimationResource(GrizzlyBearEntity animatable) {
        return Identifier.of(BirdyMod.MOD_ID, "animations/grizzlybear.animation.json");
    }
}