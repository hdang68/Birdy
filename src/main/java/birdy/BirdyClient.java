package birdy;

import birdy.block.ModBlocks;
import birdy.entity.ModEntities;
import birdy.entity.client.bird.BirdRenderer;

import birdy.entity.client.landmob.chicken.ChickRenderer;
import birdy.entity.client.landmob.chicken.HenRenderer;
import birdy.entity.client.landmob.chicken.NestEntityRenderer;
import birdy.entity.client.landmob.chicken.RoosterRenderer;
import birdy.entity.client.landmob.duck.DuckRenderer;
import birdy.entity.client.landmob.elephant.ElephantRenderer;
import birdy.entity.client.bird.eagle.EagleRenderer;
import birdy.entity.client.landmob.goat.CustomGoatRenderer;
import birdy.entity.client.landmob.grizzly.GrizzlyBearRenderer;
import birdy.entity.client.landmob.lion.LionRenderer;
import birdy.entity.client.landmob.croc.CrocodileRenderer;
import birdy.entity.client.landmob.croc.CrocodilePartRenderer;
import birdy.entity.client.landmob.cow.CustomCowRenderer;
import birdy.entity.client.landmob.pig.CustomPigRenderer;
import birdy.entity.client.landmob.rat.MouseRenderer;
import birdy.entity.client.nonanimal.ScarecrowRenderer;
import birdy.entity.client.landmob.sheep.CustomSheepRenderer;
import birdy.entity.client.landmob.tiger.TigerRenderer;
import birdy.entity.client.bird.vulture.VultureRenderer;
import birdy.entity.client.watermob.fish.SharedFishRenderer;
import birdy.entity.client.watermob.shellfish.ShellfishRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.render.RenderLayer;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import birdy.client.StaminaHudOverlay;

public class BirdyClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        HudRenderCallback.EVENT.register(new StaminaHudOverlay());
        
        EntityRendererRegistry.register(ModEntities.KINGFISHER, BirdRenderer::new);
        EntityRendererRegistry.register(ModEntities.PIGEON, BirdRenderer::new);
        EntityRendererRegistry.register(ModEntities.RAVEN, BirdRenderer::new);
        EntityRendererRegistry.register(ModEntities.SWALLOW, BirdRenderer::new);
        EntityRendererRegistry.register(ModEntities.SPARROW, BirdRenderer::new);
        EntityRendererRegistry.register(ModEntities.SCARECROW, ScarecrowRenderer::new);
        EntityRendererRegistry.register(ModEntities.MOUSE, MouseRenderer::new);
        EntityRendererRegistry.register(ModEntities.ELEPHANT, ElephantRenderer::new);
        EntityRendererRegistry.register(ModEntities.GRIZZLY_BEAR, GrizzlyBearRenderer::new);
        EntityRendererRegistry.register(ModEntities.TIGER, TigerRenderer::new);
        EntityRendererRegistry.register(ModEntities.LION, LionRenderer::new);
        EntityRendererRegistry.register(ModEntities.ROOSTER, RoosterRenderer::new);
        EntityRendererRegistry.register(ModEntities.HEN, HenRenderer::new);
        EntityRendererRegistry.register(ModEntities.CHICK, ChickRenderer::new);
        EntityRendererRegistry.register(ModEntities.DUCK, DuckRenderer::new);
        EntityRendererRegistry.register(ModEntities.CROCODILE, CrocodileRenderer::new);
        EntityRendererRegistry.register(ModEntities.CROCODILE_HEAD_PART, CrocodilePartRenderer::new);
        EntityRendererRegistry.register(ModEntities.CROCODILE_TAIL_PART, CrocodilePartRenderer::new);
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.CHICKEN_EGG_BLOCK, RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.DUCK_EGG_BLOCK, RenderLayer.getCutout());
// Đăng ký RenderLayer cho Ổ Gà
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.NEST_BLOCK, RenderLayer.getCutout());
        EntityRendererRegistry.register(ModEntities.NEST_ENTITY, NestEntityRenderer::new);
        // Đăng ký Renderer cho Bò
        EntityRendererRegistry.register(ModEntities.CUSTOM_COW, CustomCowRenderer::new);
        // Đăng ký Renderer cho Lợn
        EntityRendererRegistry.register(ModEntities.CUSTOM_PIG, CustomPigRenderer::new);
        EntityRendererRegistry.register(ModEntities.CUSTOM_SHEEP, CustomSheepRenderer::new);
        EntityRendererRegistry.register(ModEntities.CUSTOM_GOAT, CustomGoatRenderer::new);
        EntityRendererRegistry.register(ModEntities.EAGLE, EagleRenderer::new);
        // Đừng quên import birdy.entity.client.bird.vulture.VultureRenderer;
        EntityRendererRegistry.register(ModEntities.VULTURE, VultureRenderer::new);
        // Đăng ký Renderer cho Giáp xác
        EntityRendererRegistry.register(ModEntities.KING_CRAB, ShellfishRenderer::new);
        EntityRendererRegistry.register(ModEntities.LOBSTER, ShellfishRenderer::new);
        EntityRendererRegistry.register(ModEntities.CRAB, ShellfishRenderer::new);
        EntityRendererRegistry.register(ModEntities.SHRIMP, ShellfishRenderer::new);
// Đăng ký Renderer cho 9 loại cá
        EntityRendererRegistry.register(ModEntities.ANGLERFISH, SharedFishRenderer::new);
        EntityRendererRegistry.register(ModEntities.ANCHOVY, SharedFishRenderer::new);
        EntityRendererRegistry.register(ModEntities.HALIBUT, SharedFishRenderer::new);
        EntityRendererRegistry.register(ModEntities.GROUPER, SharedFishRenderer::new);
        EntityRendererRegistry.register(ModEntities.CATFISH, SharedFishRenderer::new);
        EntityRendererRegistry.register(ModEntities.TROUT, SharedFishRenderer::new);
        EntityRendererRegistry.register(ModEntities.TILAPIA, SharedFishRenderer::new);
        EntityRendererRegistry.register(ModEntities.SNAPPER, SharedFishRenderer::new);
        EntityRendererRegistry.register(ModEntities.PIRANHA, SharedFishRenderer::new);
    }
}
