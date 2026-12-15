package birdy.entity.ai;

import birdy.entity.client.landmob.duck.DuckEntity;
import birdy.util.IModdedPet;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.*;
import net.minecraft.util.math.BlockPos;

public class PetDefendLivestockGoal extends ActiveTargetGoal<MobEntity> {
    private final TameableEntity pet;

    public PetDefendLivestockGoal(TameableEntity pet) {
        // Tham số mục tiêu: MobEntity (các sinh vật do AI điều khiển).
        // Lambda xử lý logic: Chỉ nhắm vào kẻ địch nếu con mồi của kẻ địch là gia súc/gia cầm.
        super(pet, MobEntity.class, 10, true, false, target -> {
            if (target instanceof MobEntity attacker) {
                LivingEntity prey = attacker.getTarget();

                // Nếu kẻ địch đang có ý định tấn công gia súc, gia cầm (gồm cả vịt & dê)
                if (prey instanceof SheepEntity || prey instanceof CowEntity || prey instanceof ChickenEntity
                        || prey instanceof PigEntity || prey instanceof DuckEntity || prey instanceof GoatEntity) {

                    IModdedPet modPet = (IModdedPet) pet;
                    BlockPos center = modPet.getWanderCenter();

                    if (center != null) {
                        // 625 là 25 bình phương. Kẻ địch phải nằm trong bán kính 25 ô từ tâm (Anchor)
                        return target.getBlockPos().getSquaredDistance(center) <= 250;
                    }
                }
            }
            return false;
        });
        this.pet = pet;
    }

    @Override
    public boolean canStart() {
        IModdedPet modPet = (IModdedPet) this.pet;
        if (this.pet.isTamed() && modPet.isWanderingMode() && modPet.getWanderCenter() != null) {
            return super.canStart();
        }
        return false;
    }
}