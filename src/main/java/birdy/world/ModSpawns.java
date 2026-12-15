package birdy.world;

import birdy.entity.ModEntities;
import birdy.entity.client.landmob.croc.CrocodileEntity;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnLocationTypes;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.mob.WaterCreatureEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.world.Heightmap;
import net.minecraft.world.biome.BiomeKeys;

public class ModSpawns {
    public static void registerSpawns() {

        // Đăng ký luật spawn dưới nước cho 9 loại cá (Đã sửa ép kiểu WaterCreatureEntity)
        EntityType<?>[] fishes = { ModEntities.ANGLERFISH, ModEntities.ANCHOVY, ModEntities.HALIBUT, ModEntities.GROUPER, ModEntities.CATFISH, ModEntities.TROUT, ModEntities.TILAPIA, ModEntities.SNAPPER, ModEntities.PIRANHA };
        for (EntityType<?> fish : fishes) {
            SpawnRestriction.register((EntityType<WaterCreatureEntity>) fish, SpawnLocationTypes.IN_WATER, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, WaterCreatureEntity::canSpawn);
        }

        // --- CÁ BIỂN ---
        var oceanBiomes = BiomeSelectors.tag(BiomeTags.IS_OCEAN);
        var deepOceanBiomes = BiomeSelectors.tag(BiomeTags.IS_DEEP_OCEAN);

        BiomeModifications.addSpawn(deepOceanBiomes, SpawnGroup.WATER_AMBIENT, ModEntities.ANGLERFISH, 15, 1, 1);
        BiomeModifications.addSpawn(oceanBiomes, SpawnGroup.WATER_AMBIENT, ModEntities.ANCHOVY, 100, 8, 15);
        BiomeModifications.addSpawn(oceanBiomes, SpawnGroup.WATER_AMBIENT, ModEntities.HALIBUT, 40, 1, 3);
        BiomeModifications.addSpawn(oceanBiomes, SpawnGroup.WATER_AMBIENT, ModEntities.GROUPER, 35, 1, 2);

        // --- CÁ NƯỚC NGỌT ---
        // Đã đổi tên biến thành fishFreshwaterBiomes để tránh xung đột với nhóm tôm/cua
        var fishFreshwaterBiomes = BiomeSelectors.tag(BiomeTags.IS_RIVER).or(BiomeSelectors.includeByKey(BiomeKeys.SWAMP));
        var jungleBiomes = BiomeSelectors.tag(BiomeTags.IS_JUNGLE);

        BiomeModifications.addSpawn(fishFreshwaterBiomes, SpawnGroup.WATER_AMBIENT, ModEntities.CATFISH, 50, 2, 4);
        BiomeModifications.addSpawn(fishFreshwaterBiomes, SpawnGroup.WATER_AMBIENT, ModEntities.TROUT, 60, 3, 6);
        BiomeModifications.addSpawn(fishFreshwaterBiomes, SpawnGroup.WATER_AMBIENT, ModEntities.TILAPIA, 70, 4, 8);
        BiomeModifications.addSpawn(fishFreshwaterBiomes, SpawnGroup.WATER_AMBIENT, ModEntities.SNAPPER, 50, 2, 4);
        BiomeModifications.addSpawn(fishFreshwaterBiomes.or(jungleBiomes), SpawnGroup.WATER_AMBIENT, ModEntities.PIRANHA, 40, 3, 5);
// ================= QUY TẮC CHO NHÓM GIÁP XÁC =================
        // BẮT BUỘC dùng MOTION_BLOCKING_NO_LEAVES cho mob hệ nước (IN_WATER)
        SpawnRestriction.register(ModEntities.KING_CRAB, SpawnLocationTypes.IN_WATER, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, birdy.entity.client.watermob.shellfish.ShellfishEntity::canShellfishSpawn);
        SpawnRestriction.register(ModEntities.LOBSTER, SpawnLocationTypes.IN_WATER, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, birdy.entity.client.watermob.shellfish.ShellfishEntity::canShellfishSpawn);
        SpawnRestriction.register(ModEntities.CRAB, SpawnLocationTypes.IN_WATER, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, birdy.entity.client.watermob.shellfish.ShellfishEntity::canShellfishSpawn);
        SpawnRestriction.register(ModEntities.SHRIMP, SpawnLocationTypes.IN_WATER, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, birdy.entity.client.watermob.shellfish.ShellfishEntity::canShellfishSpawn);
        // King Crab và Lobster: Ở Biển (Ocean)
        BiomeModifications.addSpawn(
                BiomeSelectors.tag(BiomeTags.IS_OCEAN),
                SpawnGroup.WATER_AMBIENT, ModEntities.KING_CRAB, 60, 2, 3
        );
        BiomeModifications.addSpawn(
                BiomeSelectors.tag(BiomeTags.IS_OCEAN),
                SpawnGroup.WATER_AMBIENT, ModEntities.LOBSTER, 50, 2, 3
        );

        // Crab và Shrimp: Nước ngọt (Sông, Đầm lầy)
        var freshwaterBiomes = BiomeSelectors.tag(BiomeTags.IS_RIVER)
                .or(BiomeSelectors.includeByKey(BiomeKeys.SWAMP, BiomeKeys.MANGROVE_SWAMP));

        BiomeModifications.addSpawn(
                freshwaterBiomes,
                SpawnGroup.WATER_AMBIENT, ModEntities.CRAB, 50, 2, 3
        );
        BiomeModifications.addSpawn(
                freshwaterBiomes,
                SpawnGroup.WATER_AMBIENT, ModEntities.SHRIMP, 100, 4, 6
        );

        // 2. Thêm vào các Biome (Plains, Savanna, Desert)
        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(BiomeKeys.PLAINS, BiomeKeys.SAVANNA, BiomeKeys.DESERT),
                SpawnGroup.CREATURE,
                ModEntities.VULTURE,
                15, // Trọng số xuất hiện (bạn có thể tự chỉnh)
                1,
                2
        );
        // --- 1. ĐĂNG KÝ ĐIỀU KIỆN XUẤT HIỆN CỦA ĐẠI BÀNG ---
        // Cho phép spawn trên mặt đất, trên các block có thể đi lại, dưới ánh sáng mặt trời
        SpawnRestriction.register(
                ModEntities.EAGLE,
                SpawnLocationTypes.ON_GROUND,
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                AnimalEntity::isValidNaturalSpawn
        );

        // --- 2. THÊM ĐẠI BÀNG VÀO CÁC BIOME PHÙ HỢP ---
        BiomeModifications.addSpawn(
                // Chọn biome: Tất cả Vùng núi, Rừng thông, hoặc Rừng rậm
                BiomeSelectors.tag(BiomeTags.IS_MOUNTAIN)
                        .or(BiomeSelectors.tag(BiomeTags.IS_TAIGA))
                        .or(BiomeSelectors.tag(BiomeTags.IS_FOREST)),
                SpawnGroup.CREATURE, // Thuộc nhóm sinh vật hiền lành (như heo, bò, gà)
                ModEntities.EAGLE,
                10, // Trọng số (Weight): Càng cao thì tỉ lệ gặp càng nhiều (bò/gà vanilla thường là ~10)
                1,  // Số lượng tối thiểu mỗi lần spawn
                2   // Số lượng tối đa mỗi lần spawn (đại bàng đi lẻ hoặc theo cặp)
        );
        // ================= 1. QUY TẮC MÔI TRƯỜNG CHO CHIM =================
        SpawnRestriction.register(ModEntities.KINGFISHER, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, birdy.entity.client.bird.BirdEntity::canBirdSpawn);
        SpawnRestriction.register(ModEntities.PIGEON, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, birdy.entity.client.bird.BirdEntity::canBirdSpawn);
        SpawnRestriction.register(ModEntities.RAVEN, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, birdy.entity.client.bird.BirdEntity::canBirdSpawn);
        SpawnRestriction.register(ModEntities.SWALLOW, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, birdy.entity.client.bird.BirdEntity::canBirdSpawn);
        SpawnRestriction.register(ModEntities.SPARROW, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, birdy.entity.client.bird.BirdEntity::canBirdSpawn);
        // Bói cá: Chỉ xuất hiện ở sông
        BiomeModifications.addSpawn(
                BiomeSelectors.tag(BiomeTags.IS_RIVER),
                SpawnGroup.AMBIENT,
                ModEntities.KINGFISHER,
                15, 1, 1
        );

        // Các loài chim khác: Loại trừ Sa mạc, Badlands và Đại dương (Cách viết an toàn của Fabric)
        var normalBiomes = BiomeSelectors.foundInOverworld()
                .and(BiomeSelectors.excludeByKey(BiomeKeys.DESERT, BiomeKeys.BADLANDS))
                .and(context -> !context.hasTag(BiomeTags.IS_OCEAN));

        BiomeModifications.addSpawn(normalBiomes, SpawnGroup.AMBIENT, ModEntities.PIGEON,7, 1, 1);
        BiomeModifications.addSpawn(normalBiomes, SpawnGroup.AMBIENT, ModEntities.RAVEN, 7, 1, 1);
        BiomeModifications.addSpawn(normalBiomes, SpawnGroup.AMBIENT, ModEntities.SWALLOW, 7, 1, 1);
        BiomeModifications.addSpawn(normalBiomes, SpawnGroup.AMBIENT, ModEntities.SPARROW, 7, 1, 1);

        // ================= 2. QUY TẮC CHO CHUỘT (MOUSE) =================

        SpawnRestriction.register(
                ModEntities.MOUSE,
                SpawnLocationTypes.ON_GROUND,
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                // Gọi bộ luật ánh sáng trung bình bạn vừa tạo ở bước 1
                birdy.entity.client.landmob.rat.MouseEntity::canMouseSpawn
        );

        var mouseBiomes = BiomeSelectors.foundInOverworld()
                .and(context -> !context.hasTag(BiomeTags.IS_OCEAN));

        // Vẫn giữ SpawnGroup.MONSTER để game liên tục tạo ra chuột ở các góc tối
        BiomeModifications.addSpawn(mouseBiomes, SpawnGroup.MONSTER, ModEntities.MOUSE, 50, 1, 3);

        // ================= 3. QUY TẮC CHO GẤU (GRIZZLY BEAR) =================
        SpawnRestriction.register(ModEntities.GRIZZLY_BEAR, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, AnimalEntity::isValidNaturalSpawn);

        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(BiomeKeys.FOREST),
                SpawnGroup.CREATURE, ModEntities.GRIZZLY_BEAR, 30, 1, 1);
        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(BiomeKeys.BIRCH_FOREST, BiomeKeys.OLD_GROWTH_BIRCH_FOREST),
                SpawnGroup.CREATURE, ModEntities.GRIZZLY_BEAR, 20, 1, 1);

        // ================= 4. QUY TẮC CHO HỔ (TIGER) =================
        SpawnRestriction.register(ModEntities.TIGER, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, AnimalEntity::isValidNaturalSpawn);

        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(BiomeKeys.JUNGLE, BiomeKeys.SPARSE_JUNGLE, BiomeKeys.BAMBOO_JUNGLE),
                SpawnGroup.CREATURE, ModEntities.TIGER, 30, 1, 1);
        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(BiomeKeys.SNOWY_TAIGA, BiomeKeys.GROVE),
                SpawnGroup.CREATURE, ModEntities.TIGER, 20, 1, 1);

        // ================= 5. QUY TẮC CHO SƯ TỬ (LION) =================
        SpawnRestriction.register(ModEntities.LION, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, AnimalEntity::isValidNaturalSpawn);

        // Spawn đúng 2 con cùng lúc (Đực & Cái)
        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(BiomeKeys.SAVANNA, BiomeKeys.SAVANNA_PLATEAU, BiomeKeys.WINDSWEPT_SAVANNA),
                SpawnGroup.CREATURE, ModEntities.LION, 30, 2, 2);

        // ================= 6. QUY TẮC CHO VOI (ELEPHANT) =================
        SpawnRestriction.register(
                ModEntities.ELEPHANT,
                SpawnLocationTypes.ON_GROUND,
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                AnimalEntity::isValidNaturalSpawn
        );

        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(BiomeKeys.SAVANNA, BiomeKeys.SAVANNA_PLATEAU, BiomeKeys.WINDSWEPT_SAVANNA),
                SpawnGroup.CREATURE,
                ModEntities.ELEPHANT,
                8, // Spawn khá hiếm
                1,
                2
        );

        // ================= 7. QUY TẮC CHO VỊT (DUCK) =================
        SpawnRestriction.register(
                ModEntities.DUCK,
                SpawnLocationTypes.ON_GROUND,
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                AnimalEntity::isValidNaturalSpawn
        );

        var duckBiomes = BiomeSelectors.tag(BiomeTags.IS_RIVER)
                .or(BiomeSelectors.includeByKey(BiomeKeys.SWAMP, BiomeKeys.MANGROVE_SWAMP, BiomeKeys.PLAINS));

        BiomeModifications.addSpawn(
                duckBiomes,
                SpawnGroup.CREATURE,
                ModEntities.DUCK,
                25,
                2,
                4
        );

        // ================= 8. QUY TẮC CHO CÁ SẤU (CROCODILE) =================
        SpawnRestriction.register(
                ModEntities.CROCODILE,
                SpawnLocationTypes.UNRESTRICTED,
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                CrocodileEntity::canCrocodileSpawn
        );

        // Spawn ở Đầm lầy (Swamp & Mangrove Swamp)
        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(BiomeKeys.SWAMP, BiomeKeys.MANGROVE_SWAMP),
                SpawnGroup.MONSTER,
                ModEntities.CROCODILE,
                35,
                1,
                2
        );

        // Hiếm ở Sông (River)
        BiomeModifications.addSpawn(
                BiomeSelectors.tag(BiomeTags.IS_RIVER),
                SpawnGroup.MONSTER,
                ModEntities.CROCODILE,
                5,
                1,
                1
        );
    }
}