package birdy.entity.client.nonanimal;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;

public class ScarecrowEntity extends PathAwareEntity implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public ScarecrowEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
    }

    public static DefaultAttributeContainer.Builder createScarecrowAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 20.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.0) // Không cho phép đi lại
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0); // Không bị đẩy lùi
    }
    // ================= CƠ CHẾ PHÁ HỦY (BREAK) =================
    @Override
    public boolean damage(DamageSource source, float amount) {
        // Bỏ qua nếu bị sát thương bởi những thứ không ảnh hưởng (như rơi từ trên cao)
        if (this.isInvulnerableTo(source)) {
            return false;
        }

        // Kiểm tra xem ai/cái gì đang đánh bù nhìn
        if (!this.getWorld().isClient()) {
            // Nếu người đánh là Người chơi (Player)
            if (source.getAttacker() instanceof PlayerEntity player) {

                // Nếu người chơi KHÔNG ở chế độ Sáng tạo (Creative) thì mới rớt đồ
                if (!player.isCreative()) {
                    // Tùy chỉnh vật phẩm rớt ra ở dòng này.
                    // Ví dụ: Rớt ra trứng spawn mà bạn đã đăng ký
                    this.dropItem(birdy.entity.ModEntities.SCARECROW_SPAWN_EGG);

                    // Nếu ở bài trước bạn dùng BlockItem, thì đổi thành:
                    // this.dropItem(birdy.block.ModBlocks.SCARECROW.asItem());
                }

                // Phát ra âm thanh gãy vỡ (âm thanh gỗ)
                this.playSound(net.minecraft.sound.SoundEvents.BLOCK_WOOD_BREAK, 1.0f, 1.0f);

                // Xóa sổ thực thể bù nhìn ngay lập tức
                this.discard();
                return true;
            }
        }

        // Nếu bị đánh bởi mob khác (ví dụ Skeleton bắn tên trúng), vẫn tính sát thương máu như bình thường
        return super.damage(source, amount);
    }
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // Nếu bạn có animation đung đưa trong gió tên là "idle", thì gọi ở đây.
        // Nếu chưa có animation nào, bạn có thể để trống hoặc giữ nguyên đoạn này.
        controllers.add(new AnimationController<>(this, "controller", 0, event -> {
            return event.setAndContinue(RawAnimation.begin().thenLoop("idle"));
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public boolean isPushedByFluids() {
        return false; // Không bị nước cuốn trôi
    }
    // ================= CHỐNG BIẾN MẤT (DESPAWN) =================
    @Override
    public boolean cannotDespawn() {
        // Luôn luôn trả về true để nói với game rằng: "Không được tự động xóa thực thể này!"
        return true;
    }

    // (Tùy chọn thêm để chắc chắn 100%) Ghi đè hàm kiểm tra khoảng cách và để trống
    @Override
    public void checkDespawn() {
        // Không làm gì cả
    }
}