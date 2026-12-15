package birdy.entity.client.bird;

import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class BirdRenderer extends GeoEntityRenderer<BirdEntity> {
    public BirdRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new BirdModel());
    }
}