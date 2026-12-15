package birdy.entity.client.landmob.cow;

import birdy.entity.ModEntities;
import birdy.util.IComfortableAnimal;
import birdy.util.IGenderedAnimal;
import birdy.util.LivestockMilkHelper;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameRules;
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
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;

public class CustomCowEntity extends CowEntity implements GeoEntity, IGenderedAnimal {

    private static final TrackedData<Boolean> IS_MALE = DataTracker.registerData(CustomCowEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    // TrackedData lÆ°u biáº¿n thá»ƒ: 1 (cow1 - Ä‘á»“ng báº±ng mÃ¡t máº»), 2 (cow2 - nhiá»‡t Ä‘á»›i), 3 (yak - nÃºi cao vÃ  láº¡nh)
    private static final TrackedData<Integer> VARIANT = DataTracker.registerData(CustomCowEntity.class, TrackedDataHandlerRegistry.INTEGER);

    // TrackedData theo dÃµi xem bÃ² cÃ¡i hiá»‡n táº¡i cÃ³ sá»¯a Ä‘á»ƒ váº¯t hay khÃ´ng (má»—i con chá»‰ Ä‘Æ°á»£c 1 láº§n/ngÃ y)
    private static final TrackedData<Boolean> HAS_MILK = DataTracker.registerData(CustomCowEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    private long lastMilkedTime = 0L;
    private long lastMilkedDay = -1L;

    private int eatGrassTimer = 0;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public CustomCowEntity(EntityType<? extends CowEntity> entityType, World world) {
        super(entityType, world);

        if (!this.getWorld().isClient()) {
            boolean male = this.random.nextFloat() < 0.50f;
            this.setMale(male);
            this.setVariant(1);
            this.setHasMilk(!male);
        }
    }

    public int getEatGrassTimer() {
        return this.eatGrassTimer;
    }

    public void setEatGrassTimer(int timer) {
        this.eatGrassTimer = timer;
    }

    @Override
    protected void initGoals() {
        super.initGoals();
        this.goalSelector.add(5, new CowEatGrassGoal(this));
    }

    @Override
    public void tickMovement() {
        super.tickMovement();
        if (this.eatGrassTimer > 0) {
            this.eatGrassTimer--;
        }
    }

    @Override
    public EntityDimensions getBaseDimensions(EntityPose pose) {
        // cow1 & cow2: Ä‘á»±c 1.25, cÃ¡i 1.2, con 0.6
        // yak (variant 3): Ä‘á»±c 1.3, cÃ¡i 1.25, con 0.7
        float scale;
        if (this.isBaby()) {
            scale = (this.getVariant() == 3) ? 0.7F : 0.6F;
        } else if (!this.isMale()) {
            scale = (this.getVariant() == 3) ? 1.25F : 1.2F;
        } else {
            scale = (this.getVariant() == 3) ? 1.3F : 1.25F;
        }
        return super.getBaseDimensions(pose).scaled(scale);
    }

    @Override
    public void setBaby(boolean baby) {
        super.setBaby(baby);
        if (baby) {
            this.setHasMilk(false);
        } else if (!this.isMale() && this.getVariant() != 2) {
            this.setHasMilk(true);
        }
        this.calculateDimensions();
    }

    @Override
    public void onTrackedDataSet(TrackedData<?> data) {
        super.onTrackedDataSet(data);
        if (IS_MALE.equals(data) || VARIANT.equals(data)) {
            this.calculateDimensions();
        }
    }

    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason spawnReason, @Nullable EntityData entityData) {
        this.setVariant(getVariantForBiome(world.getBiome(this.getBlockPos())));
        return super.initialize(world, difficulty, spawnReason, entityData);
    }

    /**
     * Sinh sáº£n: BÃª con sinh ra dÃ¹ng model mod (CustomCowEntity) scale xuá»‘ng (0.6 cho cow1/cow2, 0.7 cho yak),
     * thá»«a hÆ°á»Ÿng mÃ u cá»§a bá»‘ máº¹ (náº¿u khÃ¡c nhau thÃ¬ 50/50).
     */
    @Override
    public CustomCowEntity createChild(ServerWorld world, PassiveEntity mate) {
        CustomCowEntity baby = ModEntities.CUSTOM_COW.create(world);
        if (baby != null) {
            baby.setBaby(true);

            int parent1Var = this.getVariant();
            int parent2Var = (mate instanceof CustomCowEntity cow2) ? cow2.getVariant() : parent1Var;

            // Náº¿u bá»‘ máº¹ khÃ¡c mÃ u thÃ¬ 50/50, náº¿u cÃ¹ng mÃ u thÃ¬ 100% theo bá»‘ máº¹
            int inheritedVar = (parent1Var == parent2Var) ? parent1Var : (this.random.nextBoolean() ? parent1Var : parent2Var);

            baby.setVariant(inheritedVar);
            baby.setMale(this.random.nextFloat() < 0.50f);
        }
        return baby;
    }

    /**
     * TÆ°Æ¡ng tÃ¡c váº¯t sá»¯a:
     * - cow1: cÃ³ thá»ƒ váº¯t sá»¯a tá»« con cÃ¡i (1 láº§n / ngÃ y)
     * - cow2: khÃ´ng thá»ƒ láº¥y sá»¯a tá»« loáº¡i bÃ² nÃ y
     * - yak: cÃ³ thá»ƒ láº¥y sá»¯a tá»« con cÃ¡i (1 láº§n / ngÃ y)
     */
    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
        ItemStack itemStack = player.getStackInHand(hand);

        if (itemStack.isOf(Items.BUCKET) || LivestockMilkHelper.isWaterSkin(itemStack)) {
            boolean canProduceMilk = this.getVariant() != 2 && !this.isBaby() && !this.isMale();
            return LivestockMilkHelper.handleBucketOrWaterSkin(
                    this,
                    player,
                    hand,
                    itemStack,
                    canProduceMilk,
                    this.hasMilk(),
                    SoundEvents.ENTITY_COW_MILK,
                    SoundEvents.ENTITY_COW_AMBIENT,
                    () -> {
                        this.setHasMilk(false);
                        long timeOfDay = this.getWorld().getTimeOfDay();
                        this.lastMilkedTime = timeOfDay;
                        this.lastMilkedDay = timeOfDay / 24000L;
                    }
            );
        }

        return super.interactMob(player, hand);
    }

    /**
     * Kiá»ƒm tra há»“i sá»¯a má»—i khi sang ngÃ y má»›i trong Minecraft (24,000 tick / 1 ngÃ y game)
     */
    @Override
    protected void mobTick() {
        super.mobTick();

        if (!this.getWorld().isClient() && !this.isBaby() && !this.isMale() && this.getVariant() != 2 && !this.hasMilk()) {
            long timeOfDay = this.getWorld().getTimeOfDay();
            long currentDay = timeOfDay / 24000L;

            // Há»“i sá»¯a khi sang ngÃ y má»›i (cÃ¡ch láº§n váº¯t trÆ°á»›c Ã­t nháº¥t 6000 tick / 5 phÃºt, hoáº·c Ä‘Ã£ trÃ´i qua 24000 tick, hoáº·c thá»i gian bá»‹ chá»‰nh lÃ¹i)
            if ((currentDay > this.lastMilkedDay && timeOfDay - this.lastMilkedTime >= 6000L)
                    || timeOfDay < this.lastMilkedTime
                    || timeOfDay - this.lastMilkedTime >= 24000L) {
                this.setHasMilk(true);
            }
        }
    }

    /**
     * RÆ¡i váº­t pháº©m khi tiÃªu diá»‡t:
     * - Thá»‹t bÃ² & da thuá»™c bÃ¬nh thÆ°á»ng.
     * - RiÃªng Yak: cÃ³ thá»ƒ rÆ¡i thÃªm 1-2 len nÃ¢u (brown wool).
     */
    @Override
    public void onDeath(DamageSource damageSource) {
        super.onDeath(damageSource);

        if (!this.getWorld().isClient() && !this.isBaby()) {
            // Thá»‹t bÃ²: 1 - 3 miáº¿ng (chÃ­n náº¿u Ä‘ang chÃ¡y)
            int meatAmount = 1 + this.random.nextInt(3);
            if (meatAmount > 0) {
                if (this.isOnFire()) {
                    this.dropStack(new ItemStack(Items.COOKED_BEEF, meatAmount));
                } else {
                    this.dropStack(new ItemStack(Items.BEEF, meatAmount));
                }
            }

            // Da thuá»™c: 1 - 2 miáº¿ng
            int leatherAmount = 1 + this.random.nextInt(2);
            if (leatherAmount > 0) {
                this.dropStack(new ItemStack(Items.LEATHER, leatherAmount));
            }

            // Yak: cháº¿t cÃ³ thá»ƒ drop thÃªm len nÃ¢u
            if (this.getVariant() == 3) {
                int woolAmount = 1 + this.random.nextInt(2);
                this.dropStack(new ItemStack(Items.BROWN_WOOL, woolAmount));
            }
        }
    }

    @Override
    protected void dropLoot(DamageSource damageSource, boolean causedByPlayer) {
    }

    /**
     * PhÃ¢n loáº¡i Biome:
     * - Yak: nÃºi cao vÃ  láº¡nh
     * - cow2: vÃ¹ng nhiá»‡t Ä‘á»›i
     * - cow1: vÃ¹ng Ä‘á»“ng báº±ng mÃ¡t máº» / cÃ²n láº¡i
     */
    public static int getVariantForBiome(RegistryEntry<Biome> biome) {
        if (isMountainOrCold(biome)) {
            return 3; // yak
        } else if (isTropical(biome)) {
            return 2; // cow2
        } else {
            return 1; // cow1
        }
    }

    public static boolean isMountainOrCold(RegistryEntry<Biome> biome) {
        if (biome.matchesKey(BiomeKeys.JAGGED_PEAKS)
                || biome.matchesKey(BiomeKeys.FROZEN_PEAKS)
                || biome.matchesKey(BiomeKeys.STONY_PEAKS)
                || biome.matchesKey(BiomeKeys.SNOWY_SLOPES)
                || biome.matchesKey(BiomeKeys.GROVE)
                || biome.matchesKey(BiomeKeys.WINDSWEPT_HILLS)
                || biome.matchesKey(BiomeKeys.WINDSWEPT_GRAVELLY_HILLS)
                || biome.matchesKey(BiomeKeys.WINDSWEPT_FOREST)
                || biome.matchesKey(BiomeKeys.SNOWY_PLAINS)
                || biome.matchesKey(BiomeKeys.ICE_SPIKES)
                || biome.matchesKey(BiomeKeys.SNOWY_TAIGA)
                || biome.matchesKey(BiomeKeys.SNOWY_BEACH)
                || biome.matchesKey(BiomeKeys.FROZEN_RIVER)) {
            return true;
        }
        if (biome.isIn(BiomeTags.IS_MOUNTAIN)) {
            return true;
        }
        if (biome.isIn(BiomeTags.SPAWNS_SNOW_FOXES) || biome.isIn(BiomeTags.SPAWNS_WHITE_RABBITS)) {
            return true;
        }
        return biome.value().getTemperature() < 0.3f;
    }

    public static boolean isTropical(RegistryEntry<Biome> biome) {
        if (biome.isIn(BiomeTags.IS_SAVANNA)
                || biome.isIn(BiomeTags.IS_JUNGLE)
                || biome.isIn(BiomeTags.IS_BADLANDS)) {
            return true;
        }
        if (biome.matchesKey(BiomeKeys.DESERT)
                || biome.matchesKey(BiomeKeys.MANGROVE_SWAMP)
                || biome.matchesKey(BiomeKeys.SWAMP)) {
            return true;
        }
        return biome.value().getTemperature() >= 0.9f;
    }

    public static DefaultAttributeContainer.Builder setAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 10.0D)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.20D);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(IS_MALE, false);
        builder.add(VARIANT, 1);
        builder.add(HAS_MILK, true);
    }

    public void setMale(boolean isMale) {
        this.dataTracker.set(IS_MALE, isMale);
        if (isMale) {
            this.setHasMilk(false);
        } else if (!this.isBaby() && this.getVariant() != 2 && this.lastMilkedDay == -1L) {
            this.setHasMilk(true);
        }
        this.calculateDimensions();
    }

    @Override
    public boolean isMale() {
        return this.dataTracker.get(IS_MALE);
    }

    public void setVariant(int variant) {
        this.dataTracker.set(VARIANT, variant);
        if (variant == 2) {
            this.setHasMilk(false);
        }
        this.calculateDimensions();
    }

    public int getVariant() {
        return this.dataTracker.get(VARIANT);
    }

    public boolean hasMilk() {
        return this.dataTracker.get(HAS_MILK);
    }

    public void setHasMilk(boolean hasMilk) {
        this.dataTracker.set(HAS_MILK, hasMilk);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("IsMale", this.isMale());
        nbt.putInt("Variant", this.getVariant());
        nbt.putBoolean("HasMilk", this.hasMilk());
        nbt.putLong("LastMilkedTime", this.lastMilkedTime);
        nbt.putLong("LastMilkedDay", this.lastMilkedDay);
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

        if (nbt.contains("HasMilk")) {
            this.setHasMilk(nbt.getBoolean("HasMilk"));
        }
        this.lastMilkedTime = nbt.getLong("LastMilkedTime");
        if (nbt.contains("LastMilkedDay")) {
            this.lastMilkedDay = nbt.getLong("LastMilkedDay");
        }
    }

    @Override
    public Class<? extends AnimalEntity> getSpeciesClass() {
        return CowEntity.class;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 5, state -> {
            if (state.isMoving()) {
                state.getController().setAnimation(RawAnimation.begin().thenLoop("walk"));
                return PlayState.CONTINUE;
            }
            return PlayState.STOP;
        }));

        // Controller xử lý hành động ăn cỏ với anim yak_eat riêng cho Yak và cow_eat cho 2 biến thể bò còn lại
        controllers.add(new AnimationController<>(this, "action", 5, state -> PlayState.STOP)
                .triggerableAnim("yak_eat", RawAnimation.begin().thenPlay("yak_eat").thenPlay("yak_eat"))
                .triggerableAnim("cow_eat", RawAnimation.begin().thenPlay("cow_eat").thenPlay("cow_eat")));
    }

    @Override
    public void handleStatus(byte status) {
        if (status == 10) {
            this.eatGrassTimer = 25;
            if (this.getVariant() == 3) {
                this.triggerAnim("action", "yak_eat");
            } else {
                this.triggerAnim("action", "cow_eat");
            }
        } else {
            super.handleStatus(status);
        }
    }

    @Override
    public void onEatingGrass() {
        super.onEatingGrass();

        // Cập nhật điểm hạnh phúc và reset thời gian không có cỏ
        if (this instanceof IComfortableAnimal comfortable) {
            comfortable.onAteGrass();
        }

        // Hồi máu khi ăn cỏ
        this.heal(1.0F);

        // Bê con ăn cỏ lớn nhanh hơn 60 ticks
        if (this.isBaby()) {
            this.growUp(60);
        }

        // Bò cái có 25% cơ hội hồi sữa sớm khi ăn cỏ
        if (!this.getWorld().isClient() && !this.isBaby() && !this.isMale() && this.getVariant() != 2 && !this.hasMilk()) {
            if (this.random.nextFloat() < 0.25F) {
                this.setHasMilk(true);
            }
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public float getSoundPitch() {
        if (this.isBaby()) {
            return super.getSoundPitch();
        }
        if (this.getVariant() == 3) {
            return this.isMale() ? 0.65F : 0.72F;
        }
        if (this.isMale()) {
            return 0.85F;
        }
        return super.getSoundPitch();
    }

    // ================= AI: BÒ ĂN CỎ (GRASS VÀ GRASS BLOCK) =================
    static class CowEatGrassGoal extends Goal {
        private final CustomCowEntity cow;
        private final World world;
        private int timer;

        public CowEatGrassGoal(CustomCowEntity cow) {
            this.cow = cow;
            this.world = cow.getWorld();
            this.setControls(EnumSet.of(Goal.Control.MOVE, Goal.Control.LOOK, Goal.Control.JUMP));
        }

        @Override
        public boolean canStart() {
            if (this.cow.getEatGrassTimer() > 0) {
                return false;
            }

            int ticksWithoutGrass = ((IComfortableAnimal) this.cow).getTicksSinceLastGrass();
            int chance;
            if (this.cow.isBaby()) {
                chance = 50;
            } else if (ticksWithoutGrass > 2400) {
                chance = 40; // Rất đói cỏ -> ăn nhanh
            } else if (ticksWithoutGrass > 1200) {
                chance = 100; // Đói cỏ
            } else {
                chance = 300; // Bình thường, thong thả gặm cỏ
            }

            if (this.cow.getRandom().nextInt(chance) != 0) {
                return false;
            }

            BlockPos pos = this.cow.getBlockPos();
            if (isEatGrassPlant(this.world.getBlockState(pos))) {
                return true;
            }
            if (this.world.getBlockState(pos.down()).isOf(Blocks.GRASS_BLOCK)) {
                return true;
            }
            BlockPos inFront = pos.offset(this.cow.getHorizontalFacing());
            return isEatGrassPlant(this.world.getBlockState(inFront));
        }

        @Override
        public void start() {
            this.timer = 25;
            this.cow.setEatGrassTimer(25);
            this.world.sendEntityStatus(this.cow, (byte) 10);
            this.cow.getNavigation().stop();
        }

        @Override
        public void stop() {
            this.timer = 0;
        }

        @Override
        public boolean shouldContinue() {
            return this.timer > 0;
        }

        @Override
        public void tick() {
            this.timer = Math.max(0, this.timer - 1);
            if (this.timer == 4) {
                BlockPos pos = this.cow.getBlockPos();
                BlockPos inFront = pos.offset(this.cow.getHorizontalFacing());
                boolean griefing = this.world.getGameRules().getBoolean(GameRules.DO_MOB_GRIEFING);

                if (isEatGrassPlant(this.world.getBlockState(pos))) {
                    if (griefing) {
                        this.world.breakBlock(pos, false);
                    }
                    this.cow.onEatingGrass();
                } else if (isEatGrassPlant(this.world.getBlockState(inFront))) {
                    if (griefing) {
                        this.world.breakBlock(inFront, false);
                    }
                    this.cow.onEatingGrass();
                } else {
                    BlockPos down = pos.down();
                    if (this.world.getBlockState(down).isOf(Blocks.GRASS_BLOCK)) {
                        if (griefing) {
                            this.world.syncWorldEvent(2001, down, Block.getRawIdFromState(Blocks.GRASS_BLOCK.getDefaultState()));
                            this.world.setBlockState(down, Blocks.DIRT.getDefaultState(), 2);
                        }
                        this.cow.onEatingGrass();
                    }
                }
            }
        }

        private static boolean isEatGrassPlant(BlockState state) {
            return state.isOf(Blocks.SHORT_GRASS)
                    || state.isOf(Blocks.TALL_GRASS)
                    || state.isOf(Blocks.FERN)
                    || state.isOf(Blocks.LARGE_FERN);
        }
    }
}
