package birdy.entity.client.landmob.goat;

import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class CustomGoatModel extends GeoModel<CustomGoatEntity> {

    @Override
    public Identifier getModelResource(CustomGoatEntity object) {
        // Trỏ đúng file model tùy giới tính
        return object.isMale() ?
                Identifier.of("birdy", "geo/buck.geo.json") :
                Identifier.of("birdy", "geo/doe.geo.json");
    }

    @Override
    public Identifier getTextureResource(CustomGoatEntity object) {
        // Dê cái dùng 1 ảnh duy nhất
        if (!object.isMale()) {
            return Identifier.of("birdy", "textures/entity/doe.png");
        }
        // Dê đực check sừng để lấy ảnh tương ứng
        else {
            boolean left = object.hasLeftHorn();
            boolean right = object.hasRightHorn();

            if (left && right) {
                return Identifier.of("birdy", "textures/entity/buck.png");
            } else if (left && !right) {
                return Identifier.of("birdy", "textures/entity/buck_left_horn.png");
            } else if (!left && right) {
                return Identifier.of("birdy", "textures/entity/buck_right_horn.png");
            } else {
                return Identifier.of("birdy", "textures/entity/buck_no_horns.png");
            }
        }
    }

    @Override
    public Identifier getAnimationResource(CustomGoatEntity animatable) {
        return Identifier.of("birdy", "animations/goat.animation.json");
    }
}