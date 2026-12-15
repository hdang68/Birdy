package birdy.entity.client.bird.vulture;

import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class VultureRenderer extends GeoEntityRenderer<VultureEntity> {
    public VultureRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new VultureModel());
        this.shadowRadius = 0.5f; // Đổ bóng cho kền kền
    }
}