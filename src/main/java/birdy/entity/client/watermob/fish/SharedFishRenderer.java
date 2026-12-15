package birdy.entity.client.watermob.fish;

import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class SharedFishRenderer extends GeoEntityRenderer<SharedFishEntity> {

    public SharedFishRenderer(EntityRendererFactory.Context renderManager) {
        // Kết nối Renderer chung với Model chung vừa tạo
        super(renderManager, new SharedFishModel());

        // Tạo bóng mặc định dưới nước cho cá
        this.shadowRadius = 0.3f;
    }

    // Lưu ý: Cá Vanilla khi chết hoặc giãy trên bờ thường bị lật ngang.
    // Geckolib tự động đồng bộ vòng xoay (rotation) này khá tốt,
    // bạn không cần viết thêm MatrixStack phức tạp cho chúng.
}