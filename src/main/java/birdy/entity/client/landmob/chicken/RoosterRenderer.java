package birdy.entity.client.landmob.chicken;

import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class RoosterRenderer extends GeoEntityRenderer<RoosterEntity> {

    public RoosterRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new RoosterModel());

        // Kích thước bóng của gà trống (gà Vanilla là 0.3f, mình để 0.4f cho bệ vệ)
        this.shadowRadius = 0.4f;
    }
}