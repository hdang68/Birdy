package birdy.entity.client.landmob.grizzly;

import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class GrizzlyBearRenderer extends GeoEntityRenderer<GrizzlyBearEntity> {
    public GrizzlyBearRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new GrizzlyBearModel());
        this.shadowRadius = 0.6f;
    }
}