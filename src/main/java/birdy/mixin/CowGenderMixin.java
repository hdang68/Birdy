package birdy.mixin;

import birdy.entity.client.landmob.cow.CustomCowEntity;
import birdy.util.IGenderedAnimal;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.CowEntity;
import org.spongepowered.asm.mixin.Mixin;

// Bắt buộc CowEntity phải implement cái khung IGenderedAnimal
@Mixin(CowEntity.class)
public abstract class CowGenderMixin implements IGenderedAnimal {

    @Override
    public boolean isMale() {
        if ((Object) this instanceof CustomCowEntity customCow) {
            return customCow.isMale();
        }
        return false;
    }

    @Override
    public Class<? extends AnimalEntity> getSpeciesClass() {
        return CowEntity.class;
    }
}
