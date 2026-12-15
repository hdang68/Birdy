package birdy.entity.client.bird;

import birdy.BirdyMod;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class BirdModel extends GeoModel<BirdEntity> {

    private String getBirdName(BirdEntity animatable) {
        return Registries.ENTITY_TYPE.getId(animatable.getType()).getPath();
    }

    @Override
    public Identifier getModelResource(BirdEntity animatable) {
        return Identifier.of(BirdyMod.MOD_ID, "geo/bird/" + getBirdName(animatable) + ".geo.json");
    }

    @Override
    public Identifier getTextureResource(BirdEntity animatable) {
        return Identifier.of(BirdyMod.MOD_ID, "textures/entity/bird/" + getBirdName(animatable) + ".png");
    }

    @Override
    public Identifier getAnimationResource(BirdEntity animatable) {
        return Identifier.of(BirdyMod.MOD_ID, "animations/bird/" + getBirdName(animatable) + ".animation.json");
    }
}