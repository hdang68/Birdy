package birdy.entity.client.nonanimal;

import birdy.BirdyMod;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class ScarecrowModel extends GeoModel<ScarecrowEntity> {
    @Override
    public Identifier getModelResource(ScarecrowEntity object) {
        return Identifier.of(BirdyMod.MOD_ID, "geo/scarecrow.geo.json");
    }

    @Override
    public Identifier getTextureResource(ScarecrowEntity object) {
        return Identifier.of(BirdyMod.MOD_ID, "textures/entity/scarecrow.png");
    }

    @Override
    public Identifier getAnimationResource(ScarecrowEntity animatable) {
        return Identifier.of(BirdyMod.MOD_ID, "animations/scarecrow.animation.json");
    }
}