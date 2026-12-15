package birdy.entity.client.landmob.sheep;

import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class CustomSheepModel extends GeoModel<CustomSheepEntity> {

    @Override
    public Identifier getModelResource(CustomSheepEntity object) {
        // Tải Model khác nhau dựa trên việc có bị cạo lông hay không
        return object.isSheared() ?
                Identifier.of("birdy", "geo/sheep_sheared.geo.json") :
                Identifier.of("birdy", "geo/sheep_wooly.geo.json");
    }

    @Override
    public Identifier getTextureResource(CustomSheepEntity object) {
        if (object.isMale()) {
            return object.isSheared() ?
                    Identifier.of("birdy", "textures/entity/ram_sheared.png") :
                    Identifier.of("birdy", "textures/entity/ram_wooly.png");
        } else {
            return object.isSheared() ?
                    Identifier.of("birdy", "textures/entity/ewe_sheared.png") :
                    Identifier.of("birdy", "textures/entity/ewe_wooly.png");
        }
    }

    @Override
    public Identifier getAnimationResource(CustomSheepEntity animatable) {
        return Identifier.of("birdy", "animations/sheep.animation.json");
    }
}