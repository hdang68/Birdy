package birdy.util;

import net.minecraft.entity.passive.AnimalEntity;

public interface IGenderedAnimal {
    // 1. Dùng để xác định xem con vật này là Đực (true) hay Cái (false)
    boolean isMale();

    // 2. Dùng để xác định "Loài gốc" (Tránh tình trạng Heo đực đòi phối giống với Bò cái)
    Class<? extends AnimalEntity> getSpeciesClass();
}