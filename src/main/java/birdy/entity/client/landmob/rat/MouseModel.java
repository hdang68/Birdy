package birdy.entity.client.landmob.rat;

import birdy.BirdyMod;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class MouseModel extends GeoModel<MouseEntity> {

    @Override
    public Identifier getModelResource(MouseEntity object) {
        return Identifier.of(BirdyMod.MOD_ID, "geo/mouse.geo.json");
    }

    @Override
    public Identifier getTextureResource(MouseEntity object) {
        // Tương tự cho texture (màu lông)
        if (object.getVariant() == 1) {
            return Identifier.of(BirdyMod.MOD_ID, "textures/entity/mouse_white.png");
        } else if (object.getVariant() == 2) {return Identifier.of(BirdyMod.MOD_ID, "textures/entity/mouse_gray.png");}
        return Identifier.of(BirdyMod.MOD_ID, "textures/entity/mouse_black.png");
    }

    @Override
    public Identifier getAnimationResource(MouseEntity animatable) {
        // Dùng chung 1 file animation cho cả 2 loại chuột
        return Identifier.of(BirdyMod.MOD_ID, "animations/mouse.animation.json");
    }
}