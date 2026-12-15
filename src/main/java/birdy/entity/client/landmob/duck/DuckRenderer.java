package birdy.entity.client.landmob.duck;

import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class DuckRenderer extends GeoEntityRenderer<DuckEntity> {

    public DuckRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new DuckModel());
        this.shadowRadius = 0.3f;
    }
}
