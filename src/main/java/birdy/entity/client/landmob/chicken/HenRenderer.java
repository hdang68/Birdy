package birdy.entity.client.landmob.chicken;

import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class HenRenderer extends GeoEntityRenderer<HenEntity> {

    public HenRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new HenModel());

        // Kích thước bóng của gà mái
        this.shadowRadius = 0.35f;
    }
}