package birdy.entity.client.landmob.chicken;

import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class RoosterModel extends GeoModel<RoosterEntity> {

    @Override
    public Identifier getModelResource(RoosterEntity object) {
        return Identifier.of("birdy", "geo/rooster.geo.json");
    }

    @Override
    public Identifier getTextureResource(RoosterEntity object) {
        // Lấy biến thể hiện tại (0 -> 3) và cộng thêm 1 để gọi đúng file ảnh (rooster1.png -> rooster4.png)
        int variant = object.getVariant() + 1;
        return Identifier.of("birdy", "textures/entity/rooster" + variant + ".png");
    }

    @Override
    public Identifier getAnimationResource(RoosterEntity animatable) {
        return Identifier.of("birdy", "animations/rooster.animation.json");
    }
}