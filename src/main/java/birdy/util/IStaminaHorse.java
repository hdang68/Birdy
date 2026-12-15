package birdy.util;

public interface IStaminaHorse {
    int getStamina();
    int getMaxStamina();
    void setStamina(int stamina);
    boolean isHorseSprinting();
    void setHorseSprinting(boolean sprinting);
}
