package birdy.entity.client.nonanimal;

import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ScarecrowRenderer extends GeoEntityRenderer<ScarecrowEntity> {
    public ScarecrowRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new ScarecrowModel());
        this.shadowRadius = 0.5f; // Đổ bóng dưới chân
    }
}