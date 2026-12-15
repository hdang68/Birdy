package birdy.entity.client.landmob.pig;

import birdy.entity.ModEntities;
import birdy.util.IGenderedAnimal;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

public class CustomPigEntity extends PigEntity implements GeoEntity, IGenderedAnimal {

    private static final TrackedData<Boolean> IS_MALE = DataTracker.registerData(CustomPigEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    // TrackedData lưu biến thể texture: 1 (còn lại), 2 (đầm lầy, nóng ẩm), 3 (rừng)
    private static final TrackedData<Integer> VARIANT = DataTracker.registerData(CustomPigEntity.class, TrackedDataHandlerRegistry.INTEGER);

    private final AnimatableInstanceCache cache = new software.bernie.geckolib.animatable.instance.InstancedAnimatableInstanceCache(this);

    public CustomPigEntity(EntityType<? extends PigEntity> entityType, World world) {
        super(entityType, world);

        if (!this.getWorld().isClient()) {
            this.setMale(this.random.nextFloat() < 0.50f); // Random đực/cái 50%
            this.setVariant(1);                            // Mặc định ban đầu là 1
        }
    }

    @Override
    public EntityDimensions getBaseDimensions(EntityPose pose) {
        // Scale hitbox: lợn con 0.6, lợn cái 1.2, lợn đực 1.3
        float scale = this.isBaby() ? 0.6F : (this.isMale() ? 1.3F : 1.2F);
        return super.getBaseDimensions(pose).scaled(scale);
    }

    @Override
    public void setBaby(boolean baby) {
        super.setBaby(baby);
        this.calculateDimensions();
    }

    @Override
    public void onTrackedDataSet(TrackedData<?> data) {
        super.onTrackedDataSet(data);
        if (IS_MALE.equals(data)) {
            this.calculateDimensions();
        }
    }

    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason spawnReason, @Nullable EntityData entityData) {
        this.setVariant(getVariantForBiome(world.getBiome(this.getBlockPos())));
        return super.initialize(world, difficulty, spawnReason, entityData);
    }

    /**
     * Sinh sản: Lợn con đẻ ra dùng model mod (CustomPigEntity) scale 0.6,
     * mang màu của bố mẹ (nếu khác nhau thì 50/50).
     */
    @Override
    public CustomPigEntity createChild(ServerWorld world, PassiveEntity mate) {
        CustomPigEntity baby = ModEntities.CUSTOM_PIG.create(world);
        if (baby != null) {
            baby.setBaby(true);

            int parent1Var = this.getVariant();
            int parent2Var = (mate instanceof CustomPigEntity pig2) ? pig2.getVariant() : parent1Var;

            // Nếu màu bố mẹ khác nhau thì 50/50, nếu giống nhau thì 100% theo bố mẹ
            int inheritedVar = (parent1Var == parent2Var) ? parent1Var : (this.random.nextBoolean() ? parent1Var : parent2Var);

            baby.setVariant(inheritedVar);
            baby.setMale(this.random.nextFloat() < 0.50f);
        }
        return baby;
    }

    /**
     * Xác định biến thể lợn theo Biome:
     * - Vùng đầm lầy, vùng nóng ẩm -> 2 (pig2)
     * - Biome rừng -> 3 (pig3)
     * - Còn lại -> 1 (pig1)
     */
    public static int getVariantForBiome(RegistryEntry<Biome> biome) {
        if (isSwampOrHotHumid(biome)) {
            return 2;
        } else if (isForest(biome)) {
            return 3;
        } else {
            return 1;
        }
    }

    /**
     * Kiểm tra biome đầm lầy hoặc các vùng nóng ẩm (Jungle, Mangrove Swamp, Swamp, v.v.)
     */
    public static boolean isSwampOrHotHumid(RegistryEntry<Biome> biome) {
        if (biome.matchesKey(BiomeKeys.SWAMP) || biome.matchesKey(BiomeKeys.MANGROVE_SWAMP)) {
            return true;
        }
        if (biome.isIn(BiomeTags.IS_JUNGLE)) {
            return true;
        }
        if (biome.matchesKey(BiomeKeys.LUSH_CAVES)) {
            return true;
        }
        Biome value = biome.value();
        return value.hasPrecipitation() && value.getTemperature() > 0.85f;
    }

    /**
     * Kiểm tra biome rừng (Forest, Dark Forest, Birch Forest, Taiga, Cherry Grove, v.v.)
     */
    public static boolean isForest(RegistryEntry<Biome> biome) {
        if (biome.isIn(BiomeTags.IS_FOREST)) {
            return true;
        }
        if (biome.isIn(BiomeTags.IS_TAIGA)) {
            return true;
        }
        if (biome.matchesKey(BiomeKeys.CHERRY_GROVE)) {
            return true;
        }
        if (biome.matchesKey(BiomeKeys.WOODED_BADLANDS)) {
            return true;
        }
        if (biome.matchesKey(BiomeKeys.CRIMSON_FOREST) || biome.matchesKey(BiomeKeys.WARPED_FOREST)) {
            return true;
        }
        return false;
    }

    public static DefaultAttributeContainer.Builder setAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 10.0D)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.25D);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(IS_MALE, false);
        builder.add(VARIANT, 1);
    }

    public void setMale(boolean isMale) {
        this.dataTracker.set(IS_MALE, isMale);
        this.calculateDimensions();
    }

    @Override
    public boolean isMale() {
        return this.dataTracker.get(IS_MALE);
    }

    public void setVariant(int variant) {
        this.dataTracker.set(VARIANT, variant);
    }

    public int getVariant() {
        return this.dataTracker.get(VARIANT);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("IsMale", this.isMale());
        nbt.putInt("Variant", this.getVariant());
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.setMale(nbt.getBoolean("IsMale"));
        int var = nbt.getInt("Variant");
        if (var >= 1 && var <= 3) {
            this.setVariant(var);
        } else {
            this.setVariant(getVariantForBiome(this.getWorld().getBiome(this.getBlockPos())));
        }
    }

    @Override
    public Class<? extends AnimalEntity> getSpeciesClass() {
        return PigEntity.class;
    }

    @Override
    public void onDeath(DamageSource damageSource) {
        super.onDeath(damageSource);
        if (!this.getWorld().isClient()) {
            int meatAmount = 1 + this.random.nextInt(2);
            if (meatAmount > 0) {
                if (this.isOnFire()) {
                    this.dropStack(new ItemStack(Items.COOKED_PORKCHOP, meatAmount));
                } else {
                    this.dropStack(new ItemStack(Items.PORKCHOP, meatAmount));
                }
            }
        }
    }

    @Override
    protected void dropLoot(DamageSource damageSource, boolean causedByPlayer) {
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 5, state -> {
            if (state.isMoving()) {
                state.getController().setAnimation(RawAnimation.begin().thenLoop("walk"));
                return PlayState.CONTINUE;
            }
            state.getController().setAnimation(RawAnimation.begin().thenLoop("idle"));
            return PlayState.CONTINUE;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return this.cache; }
}
