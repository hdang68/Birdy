package birdy.entity.client.landmob.chicken;

import birdy.block.ModBlocks;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

public class NestEntityRenderer extends EntityRenderer<NestEntity> {

    // Tạo một biến để lưu trữ bộ vẽ Block
    private final BlockRenderManager blockRenderManager;

    public NestEntityRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
        // Lấy BlockRenderManager ngay từ Context lúc khởi tạo
        this.blockRenderManager = ctx.getBlockRenderManager();
    }

    @Override
    public void render(NestEntity entity, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        matrices.push();
        // Căn giữa mô hình block vào đúng tọa độ của Entity
        matrices.translate(-0.5, 0, -0.5);

        // Dùng bộ vẽ đã lưu để kết xuất mô hình Ổ Gà
        this.blockRenderManager.renderBlockAsEntity(
                ModBlocks.NEST_BLOCK.getDefaultState(),
                matrices, vertexConsumers, light, OverlayTexture.DEFAULT_UV
        );

        matrices.pop();
        super.render(entity, yaw, tickDelta, matrices, vertexConsumers, light);
    }

    @Override
    public Identifier getTexture(NestEntity entity) {
        // Trả về null vì chúng ta đã dùng thẳng model/texture của Block rồi
        return null;
    }
}