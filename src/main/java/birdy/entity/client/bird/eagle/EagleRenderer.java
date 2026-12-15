package birdy.entity.client.bird.eagle;

import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class EagleRenderer extends GeoEntityRenderer<EagleEntity> {
    public EagleRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new EagleModel());
        this.shadowRadius = 0.5f; // Đổ bóng
    }
}