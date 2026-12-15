package birdy.util;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;

/**
 * Shared milking helper so Birdy livestock enforces daily/gender/variant rules for both buckets and SurvivalExtend waterskins.
 */
public final class LivestockMilkHelper {
    private static final Identifier WATER_SKIN_ID = Identifier.of("survivalextend", "water_skin");
    private static final int MILK_QUALITY = 5;
    private static final int MAX_SIPS = 7;

    private LivestockMilkHelper() {}

    public static boolean isWaterSkin(ItemStack stack) {
        return !stack.isEmpty() && Registries.ITEM.getId(stack.getItem()).equals(WATER_SKIN_ID);
    }

    public static ActionResult handleBucketOrWaterSkin(
            MobEntity animal,
            PlayerEntity player,
            Hand hand,
            ItemStack itemStack,
            boolean canProduceMilk,
            boolean hasMilk,
            SoundEvent milkSound,
            SoundEvent drySound,
            Runnable onMilked
    ) {
        if (!canProduceMilk) {
            return ActionResult.PASS;
        }

        boolean isBucket = itemStack.isOf(Items.BUCKET);
        if (!isBucket) {
            NbtCompound existingNbt = itemStack.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT).copyNbt();
            if (existingNbt.getInt("WaterQuality") == MILK_QUALITY && existingNbt.getInt("Sips") >= MAX_SIPS) {
                return ActionResult.PASS;
            }
        }

        if (hasMilk) {
            player.playSound(milkSound, 1.0F, 1.0F);
            if (isBucket) {
                ItemStack milkBucket = ItemUsage.exchangeStack(itemStack, player, Items.MILK_BUCKET.getDefaultStack());
                player.setStackInHand(hand, milkBucket);
            } else if (!animal.getWorld().isClient()) {
                NbtCompound nbt = itemStack.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT).copyNbt();
                nbt.putInt("Sips", MAX_SIPS);
                nbt.putInt("WaterQuality", MILK_QUALITY);
                itemStack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
            }

            if (!animal.getWorld().isClient()) {
                onMilked.run();
            }
            return ActionResult.success(animal.getWorld().isClient());
        }

        if (!animal.getWorld().isClient() && animal.getWorld() instanceof ServerWorld serverWorld) {
            serverWorld.spawnParticles(ParticleTypes.SMOKE,
                    animal.getX(), animal.getY() + 0.6D, animal.getZ(),
                    4, 0.2D, 0.1D, 0.2D, 0.01D);
        }
        animal.playSound(drySound, 0.7F, 1.2F);
        return ActionResult.success(animal.getWorld().isClient());
    }
}
