package birdy.entity.client.landmob.croc;

import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class CrocodileRenderer extends GeoEntityRenderer<CrocodileEntity> {
    public CrocodileRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new CrocodileModel());
        this.shadowRadius = 0.8f;
    }
}
