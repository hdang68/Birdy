package birdy.entity.client.landmob.croc;

import birdy.BirdyMod;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class CrocodileModel extends GeoModel<CrocodileEntity> {
    @Override
    public Identifier getModelResource(CrocodileEntity animatable) {
        return Identifier.of(BirdyMod.MOD_ID, "geo/croc.geo.json");
    }

    @Override
    public Identifier getTextureResource(CrocodileEntity animatable) {
        return Identifier.of(BirdyMod.MOD_ID, "textures/entity/croc.png");
    }

    @Override
    public Identifier getAnimationResource(CrocodileEntity animatable) {
        return Identifier.of(BirdyMod.MOD_ID, "animations/croc.animation.json");
    }
}
