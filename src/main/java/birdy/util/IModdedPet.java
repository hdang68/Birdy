package birdy.util; // Đổi lại theo package của bạn

import net.minecraft.util.math.BlockPos;

public interface IModdedPet {
    int getAwareness();
    void setAwareness(int awareness);

    long getLastFedDay();
    void setLastFedDay(long day);

    boolean isWanderingMode();
    void setWanderingMode(boolean wandering);

    BlockPos getWanderCenter();
    void setWanderCenter(BlockPos pos);
}