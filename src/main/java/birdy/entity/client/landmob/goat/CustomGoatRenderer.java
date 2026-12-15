package birdy.entity.client.landmob.goat;

import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class CustomGoatRenderer extends GeoEntityRenderer<CustomGoatEntity> {

    public CustomGoatRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new CustomGoatModel());

        // Kích thước bóng râm dưới chân con Dê
        this.shadowRadius = 0.5f;
    }
}