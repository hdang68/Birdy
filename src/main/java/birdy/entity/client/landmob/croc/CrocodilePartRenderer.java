package birdy.entity.client.landmob.croc;

import birdy.BirdyMod;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.util.Identifier;

/**
 * Renderer tàng hình cho hitbox phụ của cá sấu.
 * Mô hình Geckolib của CrocodileEntity đã render đầy đủ phần nhìn thấy.
 * CrocodilePartRenderer chỉ phục vụ hitbox (F3+B) và tương tác va chạm/tấn công.
 */
public class CrocodilePartRenderer extends EntityRenderer<CrocodilePartEntity> {
    private static final Identifier TEXTURE = Identifier.of(BirdyMod.MOD_ID, "textures/entity/croc.png");

    public CrocodilePartRenderer(EntityRendererFactory.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
        this.shadowOpacity = 0.0F;
    }

    @Override
    public Identifier getTexture(CrocodilePartEntity entity) {
        return TEXTURE;
    }
}
