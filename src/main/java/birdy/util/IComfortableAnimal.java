package birdy.util;

public interface IComfortableAnimal {
    int getComfortScore();
    void setComfortScore(int score);
    int getTicksSinceLastGrass();
    void setTicksSinceLastGrass(int ticks);
    void onAteGrass();
}
