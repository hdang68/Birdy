package birdy.entity.client.landmob.lion;


import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class LionRenderer extends GeoEntityRenderer<LionEntity> {
    public LionRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new LionModel());
        this.shadowRadius = 0.6f;
    }
}