package birdy.entity.client.watermob.shellfish;

import birdy.BirdyMod;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class ShellfishModel extends GeoModel<ShellfishEntity> {

    @Override
    public Identifier getModelResource(ShellfishEntity animatable) {
        // Tự động lấy tên đăng ký (ví dụ: "king_crab", "shrimp")
        String name = Registries.ENTITY_TYPE.getId(animatable.getType()).getPath();
        return Identifier.of(BirdyMod.MOD_ID, "geo/" + name + ".geo.json");
    }

    @Override
    public Identifier getTextureResource(ShellfishEntity animatable) {
        String name = Registries.ENTITY_TYPE.getId(animatable.getType()).getPath();
        return Identifier.of(BirdyMod.MOD_ID, "textures/entity/" + name + ".png");
    }

    @Override
    public Identifier getAnimationResource(ShellfishEntity animatable) {
        String name = Registries.ENTITY_TYPE.getId(animatable.getType()).getPath();
        return Identifier.of(BirdyMod.MOD_ID, "animations/" + name + ".animation.json");
    }
}