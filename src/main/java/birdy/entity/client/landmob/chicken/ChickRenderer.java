package birdy.entity.client.landmob.chicken;

import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ChickRenderer extends GeoEntityRenderer<ChickEntity> {

    public ChickRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new ChickModel());

        // Gà con rất nhỏ nên cái bóng cũng phải thu nhỏ lại
        this.shadowRadius = 0.2f;
    }
}