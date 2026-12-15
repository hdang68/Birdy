package birdy.entity.ai;

import birdy.util.IModdedPet;
import net.minecraft.entity.ai.NoPenaltyTargeting;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

public class PetWanderAroundAnchorGoal extends WanderAroundFarGoal {
    private final TameableEntity pet;
    private final int radius = 15; // Bán kính tối đa cho phép đi dạo

    public PetWanderAroundAnchorGoal(TameableEntity pet, double speed) {
        // Thêm tham số interval = 20 (hoặc 10).
        // Thay vì 120 tick như vanilla, giờ đây AI sẽ check việc đi dạo thường xuyên hơn (1 giây 1 lần),
        // giúp thú cưng không bị đơ sau khi vừa chuyển trạng thái.
        super(pet, speed, 20);
        this.pet = pet;
    }

    @Override
    public boolean canStart() {
        IModdedPet moddedPet = (IModdedPet) this.pet;

        // Chỉ kích hoạt khi: Đã thuần hóa + Đang KHÔNG ngồi + Đang bật chế độ Wandering + Đã có tọa độ tâm
        if (this.pet.isTamed() && !this.pet.isInSittingPose() && moddedPet.isWanderingMode() && moddedPet.getWanderCenter() != null) {
            return super.canStart();
        }
        return false;
    }

    @Nullable
    @Override
    protected Vec3d getWanderTarget() {
        BlockPos center = ((IModdedPet) this.pet).getWanderCenter();

        // Kiểm tra khoảng cách hiện tại so với tâm
        if (center != null && this.pet.getBlockPos().getSquaredDistance(center) > radius * radius) {
            // Nếu đi quá xa (> 25 ô), ép tìm đường đi hướng ngược về phía tâm (Anchor)
            return NoPenaltyTargeting.findTo(this.pet, 10, 7, Vec3d.ofBottomCenter(center), 1.5707963267948966);
        }

        // Nếu vẫn trong bán kính an toàn, đi dạo ngẫu nhiên bình thường
        return super.getWanderTarget();
    }
}