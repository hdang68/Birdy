package birdy;

import birdy.block.ModBlocks;
import birdy.entity.client.bird.BirdEntity;
import birdy.entity.ModEntities;
import birdy.entity.client.landmob.chicken.ChickEntity;
import birdy.entity.client.landmob.chicken.HenEntity;
import birdy.entity.client.landmob.chicken.RoosterEntity;
import birdy.entity.client.landmob.duck.DuckEntity;
import birdy.entity.client.landmob.elephant.ElephantEntity;
import birdy.entity.client.landmob.goat.CustomGoatEntity;
import birdy.entity.client.landmob.grizzly.GrizzlyBearEntity;
import birdy.entity.client.landmob.lion.LionEntity;
import birdy.entity.client.landmob.croc.CrocodileEntity;
import birdy.entity.client.landmob.cow.CustomCowEntity;
import birdy.entity.client.landmob.pig.CustomPigEntity;
import birdy.entity.client.landmob.rat.MouseEntity;
import birdy.entity.client.nonanimal.ScarecrowEntity;
import birdy.entity.client.landmob.sheep.CustomSheepEntity;
import birdy.entity.client.landmob.tiger.TigerEntity;
import birdy.entity.client.watermob.fish.SharedFishEntity;
import birdy.entity.client.watermob.shellfish.ShellfishEntity;
import birdy.item.ModItems;
import birdy.sound.ModSounds;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.server.network.ServerPlayerEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.ItemGroups;
import birdy.network.CrocodileEscapePayload;
import birdy.network.HorseSprintPayload;
import birdy.util.IStaminaHorse;


public class BirdyMod implements ModInitializer {
    public static final String MOD_ID = "birdy";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Initializing Birdy Mod...");
        
        // Đăng ký mạng cho cơ chế Sprint của ngựa
        PayloadTypeRegistry.playC2S().register(HorseSprintPayload.ID, HorseSprintPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(HorseSprintPayload.ID, (payload, context) -> {
            context.server().execute(() -> {
                ServerPlayerEntity player = context.player();
                if (player.hasVehicle() && player.getVehicle() instanceof IStaminaHorse staminaHorse) {
                    staminaHorse.setHorseSprinting(payload.sprinting());
                }
            });
        });

        // Đăng ký mạng cho cơ chế thoát đòn xoay cá sấu
        PayloadTypeRegistry.playC2S().register(CrocodileEscapePayload.ID, CrocodileEscapePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(CrocodileEscapePayload.ID, (payload, context) -> {
            context.server().execute(() -> {
                ServerPlayerEntity player = context.player();
                if (player.hasVehicle() && player.getVehicle() instanceof CrocodileEntity croc) {
                    croc.onPlayerEscapeJump(player);
                }
            });
        });

        // Trừ 1 vụ mùa của đất phân (Rich Farmland) khi người chơi thu hoạch cây chín (3 vụ mùa)
        net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (state.getBlock() instanceof net.minecraft.block.CropBlock crop && crop.isMature(state)) {
                birdy.block.RichFarmlandBlock.consumeHarvest(world, pos.down());
            }
        });

        ModSounds.registerSounds();
        ModEntities.registerModEntities();

        FabricDefaultAttributeRegistry.register(ModEntities.KINGFISHER, BirdEntity.createBirdAttributes());
        FabricDefaultAttributeRegistry.register(ModEntities.PIGEON, BirdEntity.createBirdAttributes());
        FabricDefaultAttributeRegistry.register(ModEntities.RAVEN, BirdEntity.createBirdAttributes());
        FabricDefaultAttributeRegistry.register(ModEntities.SWALLOW, BirdEntity.createBirdAttributes());
        FabricDefaultAttributeRegistry.register(ModEntities.SPARROW, BirdEntity.createBirdAttributes());
        birdy.world.ModSpawns.registerSpawns();
        FabricDefaultAttributeRegistry.register(ModEntities.SCARECROW, ScarecrowEntity.createScarecrowAttributes());
// Đăng ký Attributes cho Chuột
        FabricDefaultAttributeRegistry.register(ModEntities.MOUSE, MouseEntity.createMouseAttributes());

        // (Tùy chọn) Nếu bạn muốn nó xuất hiện thêm ở Tab "Functional Blocks" (Khối Chức Năng)
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FUNCTIONAL).register(content -> {
            content.add(birdy.entity.ModEntities.SCARECROW_SPAWN_EGG);
        });
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS).register(content -> {
            content.add(birdy.entity.ModEntities.ELEPHANT_SPAWN_EGG);
            content.add(birdy.entity.ModEntities.DUCK_SPAWN_EGG);
            content.add(birdy.entity.ModEntities.CROCODILE_SPAWN_EGG);
        });
        FabricDefaultAttributeRegistry.register(ModEntities.CROCODILE, CrocodileEntity.setAttributes());
        FabricDefaultAttributeRegistry.register(ModEntities.ELEPHANT, ElephantEntity.setAttributes());
        FabricDefaultAttributeRegistry.register(ModEntities.GRIZZLY_BEAR, GrizzlyBearEntity.setAttributes());

        FabricDefaultAttributeRegistry.register(ModEntities.TIGER, TigerEntity.setAttributes());
        FabricDefaultAttributeRegistry.register(ModEntities.LION, LionEntity.setAttributes());
        FabricDefaultAttributeRegistry.register(ModEntities.ROOSTER, RoosterEntity.setAttributes());
        FabricDefaultAttributeRegistry.register(ModEntities.HEN, HenEntity.setAttributes());
        FabricDefaultAttributeRegistry.register(ModEntities.CHICK, ChickEntity.setAttributes());
        FabricDefaultAttributeRegistry.register(ModEntities.DUCK, DuckEntity.setAttributes());
        ModBlocks.registerModBlocks();
        // Đăng ký Attribute cho họ nhà Bò
        FabricDefaultAttributeRegistry.register(ModEntities.CUSTOM_COW, CustomCowEntity.setAttributes());
        // Đăng ký Attribute cho họ nhà Lợn
        FabricDefaultAttributeRegistry.register(ModEntities.CUSTOM_PIG, CustomPigEntity.setAttributes());
        FabricDefaultAttributeRegistry.register(ModEntities.CUSTOM_SHEEP, CustomSheepEntity.setAttributes());
        FabricDefaultAttributeRegistry.register(ModEntities.CUSTOM_GOAT, CustomGoatEntity.setAttributes());
        FabricDefaultAttributeRegistry.register(ModEntities.EAGLE, birdy.entity.client.bird.eagle.EagleEntity.setAttributes());
        FabricDefaultAttributeRegistry.register(ModEntities.VULTURE, birdy.entity.client.bird.vulture.VultureEntity.setAttributes());
        // Đăng ký Attribute cho nhóm Giáp xác
        FabricDefaultAttributeRegistry.register(ModEntities.KING_CRAB, ShellfishEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(ModEntities.LOBSTER, ShellfishEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(ModEntities.CRAB, ShellfishEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(ModEntities.SHRIMP, ShellfishEntity.createAttributes());
        // Đăng ký Attribute cho 9 loại cá
        FabricDefaultAttributeRegistry.register(ModEntities.ANGLERFISH, SharedFishEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(ModEntities.ANCHOVY, SharedFishEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(ModEntities.HALIBUT, SharedFishEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(ModEntities.GROUPER, SharedFishEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(ModEntities.CATFISH, SharedFishEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(ModEntities.TROUT, SharedFishEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(ModEntities.TILAPIA,SharedFishEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(ModEntities.SNAPPER,SharedFishEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(ModEntities.PIRANHA, SharedFishEntity.createAttributes());
        // 1. Gọi hàm đăng ký Item trước
        ModItems.registerModItems();

        // 2. Thêm các món cá vào Tab Thức Ăn trong Creative Mode
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FOOD_AND_DRINK).register(content -> {
            content.add(ModItems.RAW_ANCHOVY);
            content.add(ModItems.COOKED_ANCHOVY);
            content.add(ModItems.RAW_HALIBUT);
            content.add(ModItems.RAW_GROUPER);
            content.add(ModItems.RAW_CATFISH);
            content.add(ModItems.RAW_TROUT);
            content.add(ModItems.RAW_TILAPIA);
            content.add(ModItems.RAW_SNAPPER);
            content.add(ModItems.RAW_PIRANHA);
            // Thêm thịt giáp xác
            content.add(birdy.item.ModItems.RAW_CRAB);
            content.add(birdy.item.ModItems.COOKED_CRAB);
            content.add(birdy.item.ModItems.RAW_SHRIMP);
            content.add(birdy.item.ModItems.COOKED_SHRIMP);
            content.add(birdy.item.ModItems.DUCK_EGG);
        });

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(content -> {
            content.add(birdy.item.ModItems.DUCK_EGG);
        });
    }
}
