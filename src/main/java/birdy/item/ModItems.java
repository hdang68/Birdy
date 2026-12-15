package birdy.item;

import birdy.BirdyMod;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class ModItems {

    // ================= THÔNG SỐ THỨC ĂN =================
    public static final FoodComponent RAW_FISH_STATS = new FoodComponent.Builder()
            .nutrition(2).saturationModifier(0.1f).build();
    public static final FoodComponent COOKED_FISH_STATS = new FoodComponent.Builder()
            .nutrition(5).saturationModifier(0.6f).build();

    // Cá cơm (Anchovy) có chỉ số nhỏ hơn và ăn nhanh (snack)
    public static final FoodComponent RAW_ANCHOVY_STATS = new FoodComponent.Builder()
            .nutrition(1).saturationModifier(0.1f).snack().build();
    public static final FoodComponent COOKED_ANCHOVY_STATS = new FoodComponent.Builder()
            .nutrition(3).saturationModifier(0.3f).snack().build();

    // ================= KHAI BÁO ITEM CÁ SỐNG VÀ CHÍN =================
    public static final Item RAW_ANCHOVY = registerItem("raw_anchovy", new Item(new Item.Settings().food(RAW_ANCHOVY_STATS)));
    public static final Item COOKED_ANCHOVY = registerItem("cooked_anchovy", new Item(new Item.Settings().food(COOKED_ANCHOVY_STATS)));

    public static final Item RAW_HALIBUT = registerItem("raw_halibut", new Item(new Item.Settings().food(RAW_FISH_STATS)));
    public static final Item RAW_GROUPER = registerItem("raw_grouper", new Item(new Item.Settings().food(RAW_FISH_STATS)));
    public static final Item RAW_CATFISH = registerItem("raw_catfish", new Item(new Item.Settings().food(RAW_FISH_STATS)));
    public static final Item RAW_TROUT = registerItem("raw_trout", new Item(new Item.Settings().food(RAW_FISH_STATS)));
    public static final Item RAW_TILAPIA = registerItem("raw_tilapia", new Item(new Item.Settings().food(RAW_FISH_STATS)));
    public static final Item RAW_SNAPPER = registerItem("raw_snapper", new Item(new Item.Settings().food(RAW_FISH_STATS)));
    public static final Item RAW_PIRANHA = registerItem("raw_piranha", new Item(new Item.Settings().food(RAW_FISH_STATS)));

    // ================= THỊT GIÁP XÁC =================
    // Cua dùng chỉ số của cá thường
    public static final Item RAW_CRAB = registerItem("raw_crab", new Item(new Item.Settings().food(RAW_FISH_STATS)));
    public static final Item COOKED_CRAB = registerItem("cooked_crab", new Item(new Item.Settings().food(COOKED_FISH_STATS)));
    public static final Item RAW_SHRIMP = registerItem("raw_shrimp", new Item(new Item.Settings().food(RAW_FISH_STATS)));
    public static final Item COOKED_SHRIMP = registerItem("cooked_shrimp", new Item(new Item.Settings().food(COOKED_FISH_STATS)));

    // ================= TRỨNG VỊT =================
    public static final Item DUCK_EGG = registerItem("duck_egg", new DuckEggItem(new Item.Settings().maxCount(16)));

    // ================= PHƯƠNG THỨC ĐĂNG KÝ =================
    private static Item registerItem(String name, Item item) {
        return Registry.register(Registries.ITEM, Identifier.of(BirdyMod.MOD_ID, name), item);
    }

    public static void registerModItems() {
        BirdyMod.LOGGER.info("Registering Mod Items for " + BirdyMod.MOD_ID);
    }
}
