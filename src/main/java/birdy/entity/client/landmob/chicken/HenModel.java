package birdy.entity.client.landmob.chicken;

import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class HenModel extends GeoModel<HenEntity> {

    @Override
    public Identifier getModelResource(HenEntity object) {
        return Identifier.of("birdy", "geo/hen.geo.json");
    }

    @Override
    public Identifier getTextureResource(HenEntity object) {
        int variant = object.getVariant() + 1;
        return Identifier.of("birdy", "textures/entity/hen" + variant + ".png");
    }

    @Override
    public Identifier getAnimationResource(HenEntity animatable) {
        return Identifier.of("birdy", "animations/rooster.animation.json");
    }
}