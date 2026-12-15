package birdy.entity;

import birdy.BirdyMod;
import birdy.entity.client.landmob.croc.CrocodileEntity;
import birdy.entity.client.landmob.croc.CrocodilePartEntity;
import birdy.entity.client.nonanimal.ScarecrowEntity;
import birdy.entity.client.bird.BirdEntity;
import birdy.entity.client.landmob.cow.CustomCowEntity;
import birdy.entity.client.landmob.chicken.ChickEntity;
import birdy.entity.client.landmob.chicken.HenEntity;
import birdy.entity.client.landmob.chicken.NestEntity;
import birdy.entity.client.landmob.chicken.RoosterEntity;
import birdy.entity.client.bird.eagle.EagleEntity;
import birdy.entity.client.landmob.goat.CustomGoatEntity;
import birdy.entity.client.landmob.duck.DuckEntity;
import birdy.entity.client.landmob.elephant.ElephantEntity;
import birdy.entity.client.landmob.grizzly.GrizzlyBearEntity;
import birdy.entity.client.landmob.lion.LionEntity;
import birdy.entity.client.landmob.pig.CustomPigEntity;
import birdy.entity.client.landmob.rat.MouseEntity;
import birdy.entity.client.landmob.sheep.CustomSheepEntity;
import birdy.entity.client.landmob.tiger.TigerEntity;
import birdy.entity.client.bird.vulture.VultureEntity;
import birdy.entity.client.watermob.fish.SharedFishEntity;
import birdy.entity.client.watermob.shellfish.ShellfishEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.Item;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class ModEntities {

    public static final EntityType<BirdEntity> KINGFISHER = Registry.register(
            Registries.ENTITY_TYPE, Identifier.of(BirdyMod.MOD_ID, "kingfisher"),
            EntityType.Builder.create(BirdEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.4f, 0.4f).build());

    public static final EntityType<BirdEntity> PIGEON = Registry.register(
            Registries.ENTITY_TYPE, Identifier.of(BirdyMod.MOD_ID, "pigeon"),
            EntityType.Builder.create(BirdEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.5f, 0.5f).build());

    public static final EntityType<BirdEntity> RAVEN = Registry.register(
            Registries.ENTITY_TYPE, Identifier.of(BirdyMod.MOD_ID, "raven"),
            EntityType.Builder.create(BirdEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.4f, 0.4f).build());

    public static final EntityType<BirdEntity> SWALLOW = Registry.register(
            Registries.ENTITY_TYPE, Identifier.of(BirdyMod.MOD_ID, "swallow"),
            EntityType.Builder.create(BirdEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.4f, 0.3f).build());

    public static final EntityType<BirdEntity> SPARROW = Registry.register(
            Registries.ENTITY_TYPE, Identifier.of(BirdyMod.MOD_ID, "sparrow"),
            EntityType.Builder.create(BirdEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.3f, 0.3f).build());

    public static void registerModEntities() {
        BirdyMod.LOGGER.info("Registering Bird Entities for Mod: " + BirdyMod.MOD_ID);
    }
    // 1. Đăng ký Entity
    public static final EntityType<ScarecrowEntity> SCARECROW = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of(BirdyMod.MOD_ID, "scarecrow"),
            FabricEntityTypeBuilder.create(SpawnGroup.MISC, ScarecrowEntity::new)
                    .dimensions(EntityDimensions.fixed(0.8f, 2.0f)) // Bù nhìn cao 2 block, rộng 0.8
                    .build()
    );

    // 2. (Thêm vào phần đăng ký Item nếu có) Đăng ký Trứng Spawn
    public static final Item SCARECROW_SPAWN_EGG = Registry.register(
            Registries.ITEM,
            Identifier.of(BirdyMod.MOD_ID, "scarecrow_spawn_egg"),
            new SpawnEggItem(SCARECROW, 0x8B5A2B, 0xFFE4C4, new Item.Settings()) // Màu trứng: Nâu và Be
    );
    // 1. Khai báo Entity Chuột
    public static final EntityType<MouseEntity> MOUSE = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of(BirdyMod.MOD_ID, "mouse"),
            FabricEntityTypeBuilder.create(SpawnGroup.CREATURE, MouseEntity::new)
                    .dimensions(EntityDimensions.fixed(0.4f, 0.3f)) // Kích thước hitbox nhỏ bé của chuột
                    .build()
    );


    public static final EntityType<GrizzlyBearEntity> GRIZZLY_BEAR = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of(BirdyMod.MOD_ID, "grizzly_bear"),
            EntityType.Builder.create(GrizzlyBearEntity::new, SpawnGroup.CREATURE)
                    .dimensions(1.3f, 1.2f) // Sửa lại kích thước hitbox cho phù hợp với model
                    .build("grizzly_bear")
    );

    public static void registerEntityAttributes() {
        // Yêu cầu fabric-api
        net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(GRIZZLY_BEAR, GrizzlyBearEntity.setAttributes());
    }
    public static final EntityType<TigerEntity> TIGER = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of(BirdyMod.MOD_ID, "tiger"),
            EntityType.Builder.create(TigerEntity::new, SpawnGroup.CREATURE)
                    .dimensions(1.1f, 1.1f) // Sửa lại kích thước hitbox cho phù hợp với model
                    .build("tiger")
    );
    public static final EntityType<LionEntity> LION = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of(BirdyMod.MOD_ID, "lion"),
            EntityType.Builder.create(LionEntity::new, SpawnGroup.CREATURE)
                    .dimensions(1.1f, 1.2f) // Sửa lại kích thước hitbox cho phù hợp với model
                    .build("lion")
    );
    public static final EntityType<ElephantEntity> ELEPHANT = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of(BirdyMod.MOD_ID, "elephant"),
            EntityType.Builder.create(ElephantEntity::new, SpawnGroup.CREATURE)
                    .dimensions(2f, 2.2f)
                    .build("elephant")
    );

    public static final Item ELEPHANT_SPAWN_EGG = Registry.register(
            Registries.ITEM,
            Identifier.of(BirdyMod.MOD_ID, "elephant_spawn_egg"),
            new SpawnEggItem(ELEPHANT, 0x727272, 0xD4C5A9, new Item.Settings())
    );

    public static final EntityType<CustomCowEntity> CUSTOM_COW = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of("birdy", "custom_cow"),
            EntityType.Builder.create(CustomCowEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.9f, 1.4f)
                    .build("custom_cow")
    );

    // ĐĂNG KÝ GÀ TRỐNG
    public static final EntityType<RoosterEntity> ROOSTER = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of("birdy", "rooster"),
            EntityType.Builder.create(RoosterEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.5f, 0.8f) // Gà trống to hơn một chút
                    .build("rooster")
    );

    // ĐĂNG KÝ GÀ MÁI
    public static final EntityType<HenEntity> HEN = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of("birdy", "hen"),
            EntityType.Builder.create(HenEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.4f, 0.7f) // Kích thước gà Vanilla mặc định
                    .build("hen")
    );

    // ĐĂNG KÝ GÀ CON
    public static final EntityType<ChickEntity> CHICK = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of("birdy", "chick"),
            EntityType.Builder.create(ChickEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.3f, 0.4f) // Gà con rất bé
                    .build("chick")
    );
    public static final EntityType<NestEntity> NEST_ENTITY = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of(BirdyMod.MOD_ID, "nest_entity"),
            FabricEntityTypeBuilder.<NestEntity>create(SpawnGroup.MISC, NestEntity::new)
                    .dimensions(EntityDimensions.fixed(0.7f, 0.2f)) // Hitbox mỏng để không chạm đuốc
                    .build()
    );
    public static final EntityType<CustomPigEntity> CUSTOM_PIG = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of("birdy", "custom_pig"),
            EntityType.Builder.create(CustomPigEntity::new, SpawnGroup.CREATURE)
                    .dimensions(1f, 1.1f) // Kích thước sàn của lợn Vanilla
                    .build("custom_pig")
    );
    public static final EntityType<CustomSheepEntity> CUSTOM_SHEEP = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of("birdy", "custom_sheep"),
            EntityType.Builder.create(CustomSheepEntity::new, SpawnGroup.CREATURE)
                    .dimensions(1f, 1.1f)
                    .build("custom_sheep")
    );
    public static final EntityType<CustomGoatEntity> CUSTOM_GOAT = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of("birdy", "custom_goat"),
            EntityType.Builder.create(CustomGoatEntity::new, SpawnGroup.CREATURE)

                    .dimensions(0.9f, 0.9f)
                    .build("custom_goat")
    );
    public static final EntityType<EagleEntity> EAGLE = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of(BirdyMod.MOD_ID, "eagle"),
            EntityType.Builder.create(EagleEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.7f, 0.7f) // Kích thước hitbox của đại bàng (có thể tự chỉnh)
                    .build("eagle")
    );
    // Đừng quên import birdy.entity.client.bird.vulture.VultureEntity;
    public static final EntityType<VultureEntity> VULTURE = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of(BirdyMod.MOD_ID, "vulture"),
            EntityType.Builder.create(VultureEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.5f, 0.5f) // Hitbox cho kền kền
                    .build("vulture")
    );
    // ĐĂNG KÝ NHÓM GIÁP XÁC
    public static final EntityType<ShellfishEntity> KING_CRAB = Registry.register(
            Registries.ENTITY_TYPE, Identifier.of(BirdyMod.MOD_ID, "king_crab"),
            EntityType.Builder.create(ShellfishEntity::new, SpawnGroup.WATER_AMBIENT) // SỬA Ở ĐÂY
                    .dimensions(1.0f, 0.8f).build("king_crab")
    );

    public static final EntityType<ShellfishEntity> LOBSTER = Registry.register(
            Registries.ENTITY_TYPE, Identifier.of(BirdyMod.MOD_ID, "lobster"),
            EntityType.Builder.create(ShellfishEntity::new, SpawnGroup.WATER_AMBIENT)
                    .dimensions(1.0f, 0.6f).build("lobster")
    );

    public static final EntityType<ShellfishEntity> CRAB = Registry.register(
            Registries.ENTITY_TYPE, Identifier.of(BirdyMod.MOD_ID, "crab"),
            EntityType.Builder.create(ShellfishEntity::new, SpawnGroup.WATER_AMBIENT)
                    .dimensions(0.5f, 0.3f).build("crab")
    );

    public static final EntityType<ShellfishEntity> SHRIMP = Registry.register(
            Registries.ENTITY_TYPE, Identifier.of(BirdyMod.MOD_ID, "shrimp"),
            EntityType.Builder.create(ShellfishEntity::new, SpawnGroup.WATER_AMBIENT)
                    .dimensions(0.4f, 0.2f).build("shrimp")
    );
    // --- NHÓM CÁ BIỂN ---
    public static final EntityType<SharedFishEntity> ANGLERFISH = Registry.register(
            Registries.ENTITY_TYPE, Identifier.of(BirdyMod.MOD_ID, "anglerfish"),
            EntityType.Builder.create(SharedFishEntity::new, SpawnGroup.WATER_AMBIENT)
                    .dimensions(0.6f, 0.5f).build("anglerfish")
    );
    public static final EntityType<SharedFishEntity> ANCHOVY = Registry.register(
            Registries.ENTITY_TYPE, Identifier.of(BirdyMod.MOD_ID, "anchovy"),
            EntityType.Builder.create(SharedFishEntity::new, SpawnGroup.WATER_AMBIENT)
                    .dimensions(0.3f, 0.2f).build("anchovy")
    );
    public static final EntityType<SharedFishEntity> HALIBUT = Registry.register(
            Registries.ENTITY_TYPE, Identifier.of(BirdyMod.MOD_ID, "halibut"),
            EntityType.Builder.create(SharedFishEntity::new, SpawnGroup.WATER_AMBIENT)
                    .dimensions(0.8f, 0.2f).build("halibut")
    );
    public static final EntityType<SharedFishEntity> GROUPER = Registry.register(
            Registries.ENTITY_TYPE, Identifier.of(BirdyMod.MOD_ID, "grouper"),
            EntityType.Builder.create(SharedFishEntity::new, SpawnGroup.WATER_AMBIENT)
                    .dimensions(0.9f, 0.6f).build("grouper")
    );

    // --- NHÓM CÁ NƯỚC NGỌT ---
    public static final EntityType<SharedFishEntity> CATFISH = Registry.register(
            Registries.ENTITY_TYPE, Identifier.of(BirdyMod.MOD_ID, "catfish"),
            EntityType.Builder.create(SharedFishEntity::new, SpawnGroup.WATER_AMBIENT)
                    .dimensions(0.7f, 0.4f).build("catfish")
    );
    public static final EntityType<SharedFishEntity> TROUT = Registry.register(
            Registries.ENTITY_TYPE, Identifier.of(BirdyMod.MOD_ID, "trout"),
            EntityType.Builder.create(SharedFishEntity::new, SpawnGroup.WATER_AMBIENT)
                    .dimensions(0.5f, 0.3f).build("trout")
    );
    public static final EntityType<SharedFishEntity> TILAPIA = Registry.register(
            Registries.ENTITY_TYPE, Identifier.of(BirdyMod.MOD_ID, "tilapia"),
            EntityType.Builder.create(SharedFishEntity::new, SpawnGroup.WATER_AMBIENT)
                    .dimensions(0.5f, 0.4f).build("tilapia")
    );
    public static final EntityType<SharedFishEntity> SNAPPER = Registry.register(
            Registries.ENTITY_TYPE, Identifier.of(BirdyMod.MOD_ID, "snapper"),
            EntityType.Builder.create(SharedFishEntity::new, SpawnGroup.WATER_AMBIENT)
                    .dimensions(0.5f, 0.4f).build("snapper")
    );
    public static final EntityType<SharedFishEntity> PIRANHA = Registry.register(
            Registries.ENTITY_TYPE, Identifier.of(BirdyMod.MOD_ID, "piranha"),
            EntityType.Builder.create(SharedFishEntity::new, SpawnGroup.WATER_AMBIENT)
                    .dimensions(0.4f, 0.4f).build("piranha")
    );

    public static final EntityType<DuckEntity> DUCK = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of(BirdyMod.MOD_ID, "duck"),
            EntityType.Builder.create(DuckEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.45f, 0.6f)
                    .build("duck")
    );

    public static final Item DUCK_SPAWN_EGG = Registry.register(
            Registries.ITEM,
            Identifier.of(BirdyMod.MOD_ID, "duck_spawn_egg"),
            new SpawnEggItem(DUCK, 0x1E592F, 0xDE9B35, new Item.Settings())
    );

    public static final EntityType<CrocodileEntity> CROCODILE = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of(BirdyMod.MOD_ID, "crocodile"),
            EntityType.Builder.create(CrocodileEntity::new, SpawnGroup.MONSTER)
                    .dimensions(1.3f, 0.7f)
                    .build("crocodile")
    );

    public static final EntityType<CrocodilePartEntity> CROCODILE_HEAD_PART = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of(BirdyMod.MOD_ID, "crocodile_head_part"),
            EntityType.Builder.<CrocodilePartEntity>create(CrocodilePartEntity::new, SpawnGroup.MISC)
                    .dimensions(1.0f, 0.6f)
                    .disableSaving()
                    .disableSummon()
                    .build("crocodile_head_part")
    );

    public static final EntityType<CrocodilePartEntity> CROCODILE_TAIL_PART = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of(BirdyMod.MOD_ID, "crocodile_tail_part"),
            EntityType.Builder.<CrocodilePartEntity>create(CrocodilePartEntity::new, SpawnGroup.MISC)
                    .dimensions(0.8f, 0.5f)
                    .disableSaving()
                    .disableSummon()
                    .build("crocodile_tail_part")
    );

    public static final Item CROCODILE_SPAWN_EGG = Registry.register(
            Registries.ITEM,
            Identifier.of(BirdyMod.MOD_ID, "crocodile_spawn_egg"),
            new SpawnEggItem(CROCODILE, 0x2D4C1E, 0x6E563B, new Item.Settings())
    );
}
