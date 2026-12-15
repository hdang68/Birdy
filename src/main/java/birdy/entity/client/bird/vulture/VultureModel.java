package birdy.entity.client.bird.vulture;

import birdy.BirdyMod;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class VultureModel extends GeoModel<VultureEntity> {
    @Override
    public Identifier getModelResource(VultureEntity object) {
        return Identifier.of(BirdyMod.MOD_ID, "geo/vulture.geo.json");
    }

    @Override
    public Identifier getTextureResource(VultureEntity object) {
        return Identifier.of(BirdyMod.MOD_ID, "textures/entity/vulture.png");
    }

    @Override
    public Identifier getAnimationResource(VultureEntity animatable) {
        return Identifier.of(BirdyMod.MOD_ID, "animations/vulture.animation.json");
    }
}