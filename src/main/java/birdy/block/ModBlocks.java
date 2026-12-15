package birdy.block;

import birdy.BirdyMod;
import birdy.entity.ModEntities;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.MapColor;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;

public class ModBlocks {
    // 1. ĐĂNG KÝ KHỐI (BLOCK)
    public static final Block CHICKEN_EGG_BLOCK = Registry.register(
            Registries.BLOCK,
            Identifier.of(BirdyMod.MOD_ID, "chicken_egg_block"),
            new ChickenEggBlock(AbstractBlock.Settings.create()
                    .mapColor(MapColor.PALE_YELLOW)
                    .strength(0.3f)
                    .sounds(BlockSoundGroup.WOOL)
                    .ticksRandomly()
                    .nonOpaque()
                    .pistonBehavior(PistonBehavior.DESTROY)
            )
    );

    public static final Block DUCK_EGG_BLOCK = Registry.register(
            Registries.BLOCK,
            Identifier.of(BirdyMod.MOD_ID, "duck_egg_block"),
            new DuckEggBlock(AbstractBlock.Settings.create()
                    .mapColor(MapColor.PALE_YELLOW)
                    .strength(0.3f)
                    .sounds(BlockSoundGroup.WOOL)
                    .ticksRandomly()
                    .nonOpaque()
                    .pistonBehavior(PistonBehavior.DESTROY)
            )
    );

    // Vẫn giữ lại NEST_BLOCK để Renderer lấy mô hình
    public static final Block NEST_BLOCK = Registry.register(
            Registries.BLOCK,
            Identifier.of(BirdyMod.MOD_ID, "nest_block"),
            new NestBlock(AbstractBlock.Settings.create().strength(0.5f).nonOpaque())
    );

    public static final Block RICH_FARMLAND = Registry.register(
            Registries.BLOCK,
            Identifier.of("birdy", "rich_farmland"),
            new RichFarmlandBlock(AbstractBlock.Settings.copy(Blocks.FARMLAND))
    );

    // ĐÂY LÀ ITEM MỚI THAY THẾ
    public static final Item NEST_ITEM = Registry.register(
            Registries.ITEM,
            Identifier.of(BirdyMod.MOD_ID, "nest_block"),
            new birdy.item.NestItem(new Item.Settings())
    );

    // 1. Đăng ký Khối (Block)
    public static final Block EXCREMENT = Registry.register(
            Registries.BLOCK,
            Identifier.of("birdy", "excrement"),
            new ExcrementBlock(AbstractBlock.Settings.create()
                    .noCollision()
                    .breakInstantly()
                    .nonOpaque()
                    .sounds(net.minecraft.sound.BlockSoundGroup.MUD)
                    .ticksRandomly()
                    .pistonBehavior(net.minecraft.block.piston.PistonBehavior.DESTROY)
            )
    );

    // 2. Đăng ký Vật phẩm để cầm trên tay (Block Item)
    public static final Item EXCREMENT_ITEM = Registry.register(
            Registries.ITEM,
            Identifier.of("birdy", "excrement"),
            new birdy.item.ExcrementItem(EXCREMENT, new Item.Settings())
    );

    public static void registerModBlocks() {
        System.out.println("Registering Mod Blocks for " + BirdyMod.MOD_ID);
    }
}
