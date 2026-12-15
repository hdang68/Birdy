package birdy.entity.client.landmob.tiger;


import birdy.BirdyMod;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class TigerModel extends GeoModel<TigerEntity> {
    @Override
    public Identifier getModelResource(TigerEntity object) {
        return Identifier.of(BirdyMod.MOD_ID, "geo/tiger.geo.json");
    }

    @Override
    public Identifier getTextureResource(TigerEntity object) {
        return Identifier.of(BirdyMod.MOD_ID, "textures/entity/tiger.png");
    }

    @Override
    public Identifier getAnimationResource(TigerEntity animatable) {
        return Identifier.of(BirdyMod.MOD_ID, "animations/tiger.animation.json");
    }
}