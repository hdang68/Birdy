package birdy.entity.client.landmob.rat;

import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;

public class MouseRenderer extends GeoEntityRenderer<MouseEntity> {
    public MouseRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new MouseModel());
        this.shadowRadius = 0.2f;

        // ================= THÊM LAYER HIỂN THỊ VẬT PHẨM =================
        this.addRenderLayer(new BlockAndItemGeoLayer<>(this) {
            @Override
            protected ItemStack getStackForBone(GeoBone bone, MouseEntity animatable) {
                // Sửa 1: Dùng equalsIgnoreCase để không bị lỗi viết hoa/thường
                if (bone.getName().equalsIgnoreCase("head")) {
                    return animatable.getMainHandStack();
                }
                // Sửa 2: Nên trả về ItemStack.EMPTY thay vì null để tránh lỗi ở bản Fabric mới
                return ItemStack.EMPTY;
            }

            @Override
            protected ModelTransformationMode getTransformTypeForStack(GeoBone bone, ItemStack stack, MouseEntity animatable) {
                return ModelTransformationMode.GROUND;
            }

            @Override
            protected void renderStackForBone(MatrixStack poseStack, GeoBone bone, ItemStack stack, MouseEntity animatable, VertexConsumerProvider bufferSource, float partialTick, int packedLight, int packedOverlay) {
                // Đảm bảo không render nếu tay trống
                if (stack == null || stack.isEmpty()) return;

                poseStack.push();

                // 1. Dịch chuyển vật phẩm nhô ra ngoài mõm chuột (X, Y, Z)
                // Bạn có thể cần tăng giảm các số này (0.1, 0.2...) để khớp với mô hình của bạn
                // X: sang trái/phải | Y: lên/xuống | Z: tiến/lùi
                poseStack.translate(0.0, 0.0, -0.45);

                // 2. Thu nhỏ vật phẩm
                poseStack.scale(0.8f, 0.8f, 0.8f);

                // 3. Xoay ngang vật phẩm
                poseStack.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_X.rotationDegrees(90f));

                super.renderStackForBone(poseStack, bone, stack, animatable, bufferSource, partialTick, packedLight, packedOverlay);
                poseStack.pop();
            }
        });
    }

    // ================= THU NHỎ MÔ HÌNH CHUỘT (70%) =================
    @Override
    public void render(MouseEntity entity, float entityYaw, float partialTick, MatrixStack poseStack, VertexConsumerProvider bufferSource, int packedLight) {
        poseStack.push();

        // Thu nhỏ mô hình hiển thị trên màn hình xuống còn 70% (0.7) ở cả 3 trục X, Y, Z
        poseStack.scale(0.7f, 0.7f, 0.7f);

        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        poseStack.pop();
    }
}