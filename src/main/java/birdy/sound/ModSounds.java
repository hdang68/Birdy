package birdy.sound;

import birdy.BirdyMod;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public class ModSounds {

    public static final SoundEvent KINGFISHER_AMBIENT = registerSoundEvent("entity.kingfisher.ambient");
    public static final SoundEvent PIGEON_AMBIENT = registerSoundEvent("entity.pigeon.ambient");
    public static final SoundEvent RAVEN_AMBIENT = registerSoundEvent("entity.raven.ambient");
    public static final SoundEvent SPARROW_AMBIENT = registerSoundEvent("entity.sparrow.ambient");
    public static final SoundEvent ROOSTER_CROW = registerSoundEvent("entity.rooster.crow");
    public static final SoundEvent EAGLE_AMBIENT = Registry.register(
            Registries.SOUND_EVENT,
            Identifier.of("birdy", "eagle_ambient"),
            SoundEvent.of(Identifier.of("birdy", "eagle_ambient"))
    );
    private static SoundEvent registerSoundEvent(String name) {
        Identifier id = Identifier.of(BirdyMod.MOD_ID, name);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }
    public static final SoundEvent VULTURE_AMBIENT = Registry.register(
            Registries.SOUND_EVENT,
            Identifier.of("birdy", "vulture_ambient"),
            SoundEvent.of(Identifier.of("birdy", "vulture_ambient"))
    );
    public static void registerSounds() {
        BirdyMod.LOGGER.info("Registering Sounds for " + BirdyMod.MOD_ID);
    }
}