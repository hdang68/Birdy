package birdy.entity.client.watermob.fish;

import birdy.BirdyMod;
import birdy.entity.ModEntities;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class SharedFishModel extends GeoModel<SharedFishEntity> {

    @Override
    public Identifier getModelResource(SharedFishEntity animatable) {
        // 3 con này dùng chung 1 khung xương Model
        if (animatable.getType() == ModEntities.TILAPIA ||
                animatable.getType() == ModEntities.SNAPPER ||
                animatable.getType() == ModEntities.PIRANHA) {
            return Identifier.of(BirdyMod.MOD_ID, "geo/shared_fish.geo.json");
        }
        // Các con còn lại (kể cả halibut) tự động lấy model theo tên
        String name = Registries.ENTITY_TYPE.getId(animatable.getType()).getPath();
        return Identifier.of(BirdyMod.MOD_ID, "geo/" + name + ".geo.json");
    }

    @Override
    public Identifier getTextureResource(SharedFishEntity animatable) {
        // LUÔN LUÔN lấy Texture riêng theo tên từng loài
        // (tilapia.png, snapper.png, piranha.png, halibut.png, v.v...)
        String name = Registries.ENTITY_TYPE.getId(animatable.getType()).getPath();
        return Identifier.of(BirdyMod.MOD_ID, "textures/entity/" + name + ".png");
    }

    @Override
    public Identifier getAnimationResource(SharedFishEntity animatable) {
        // 3 con này dùng chung 1 file animation
        if (animatable.getType() == ModEntities.TILAPIA ||
                animatable.getType() == ModEntities.SNAPPER ||
                animatable.getType() == ModEntities.PIRANHA) {
            return Identifier.of(BirdyMod.MOD_ID, "animations/shared_fish.animation.json");
        } else
        if (
                animatable.getType() == ModEntities.TROUT||
                animatable.getType() == ModEntities.GROUPER||
                animatable.getType() == ModEntities.ANCHOVY||
                animatable.getType() == ModEntities.CATFISH) {
            return Identifier.of(BirdyMod.MOD_ID, "animations/shared_fish2.animation.json");
        }
        // Halibut và các con khác sẽ tự lấy file animation riêng theo tên
        // (vd: animations/halibut.animation.json)
        String name = Registries.ENTITY_TYPE.getId(animatable.getType()).getPath();
        return Identifier.of(BirdyMod.MOD_ID, "animations/" + name + ".animation.json");
    }
}