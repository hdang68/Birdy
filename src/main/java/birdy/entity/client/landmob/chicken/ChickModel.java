package birdy.entity.client.landmob.chicken;

import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class ChickModel extends GeoModel<ChickEntity> {

    @Override
    public Identifier getModelResource(ChickEntity object) {
        return Identifier.of("birdy", "geo/chick.geo.json");
    }

    @Override
    public Identifier getTextureResource(ChickEntity object) {
        // Trỏ thẳng tới 1 file ảnh duy nhất
        return Identifier.of("birdy", "textures/entity/chick.png");
    }

    @Override
    public Identifier getAnimationResource(ChickEntity animatable) {
        return Identifier.of("birdy", "animations/chick.animation.json");
    }
}