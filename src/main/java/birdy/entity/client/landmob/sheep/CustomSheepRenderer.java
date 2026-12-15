package birdy.entity.client.landmob.sheep;

import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class CustomSheepRenderer extends GeoEntityRenderer<CustomSheepEntity> {
    public CustomSheepRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new CustomSheepModel());
        this.shadowRadius = 0.5f;
    }
}