package com.math0235.noxecrans;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import java.util.ArrayList;
import java.util.List;
import static com.math0235.noxecrans.FurnitureBlock.box;

import java.util.function.Consumer;

/**
 * NØX Écrans — fait par math_0235
 * Blocs écran qui s'assemblent en un grand écran, et bloc PC avec navigateur.
 */
public class NoxEcrans implements ModInitializer {
    public static final String MODID = "noxecrans";
    public static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("NOX Ecrans");

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    public static final Block ECRAN = new ScreenBlock(BlockBehaviour.Properties.of()
            .strength(1.0f).sound(SoundType.GLASS));
    public static final Block TELE = new TvBlock(BlockBehaviour.Properties.of()
            .strength(1.0f).sound(SoundType.GLASS).noOcclusion());
    public static final Block PC = new PcBlock(BlockBehaviour.Properties.of()
            .strength(1.5f).sound(SoundType.METAL).noOcclusion(), box(1, 0, 2, 15, 13, 12));
    public static final Block PC_PORTABLE = new PcBlock(BlockBehaviour.Properties.of()
            .strength(1.0f).sound(SoundType.METAL).noOcclusion(), box(2, 0, 3.5, 14, 9, 12));

    public static final Block TELEPHONE = new PcBlock(BlockBehaviour.Properties.of()
            .strength(0.5f).sound(SoundType.METAL).noOcclusion(), box(5.5, 0, 3.5, 10.5, 1, 12.5), true);
    public static final Block TELE_OLED = new TvBlock(BlockBehaviour.Properties.of()
            .strength(1.0f).sound(SoundType.GLASS).noOcclusion());

    // ---------- Meubles ----------
    private static BlockBehaviour.Properties meuble(SoundType s) {
        return BlockBehaviour.Properties.of().strength(1.0f).sound(s).noOcclusion();
    }
    public static final Block TOUR_GAMER = new com.math0235.noxecrans.creature.TourBlock(meuble(SoundType.METAL).lightLevel(st -> 7), box(4.5, 0, 1, 11.5, 14, 15));
    public static final Block FAUTEUIL_GAMING = new FurnitureBlock(meuble(SoundType.WOOL),
            net.minecraft.world.phys.shapes.Shapes.or(box(2, 0, 2, 14, 9, 14), box(2, 9, 12, 14, 16, 15)), 9 / 16f);
    public static final Block FAUTEUIL = new FurnitureBlock(meuble(SoundType.WOOL),
            net.minecraft.world.phys.shapes.Shapes.or(box(0, 0, 1, 16, 7.5, 16), box(0, 7.5, 13, 16, 16, 16)), 7.5f / 16f);
    public static final Block CANAPE = new FurnitureBlock(meuble(SoundType.WOOL),
            net.minecraft.world.phys.shapes.Shapes.or(box(0, 0, 1, 16, 7.5, 16), box(0, 7.5, 13, 16, 16, 16)), 7.5f / 16f);
    public static final Block BUREAU = new FurnitureBlock(meuble(SoundType.WOOD), box(0, 0, 0, 16, 16, 16), -1);
    public static final Block BUREAU_GAMING = new FurnitureBlock(meuble(SoundType.METAL), box(0, 0, 0, 16, 15, 16), -1);
    public static final Block TABLE_BASSE = new FurnitureBlock(meuble(SoundType.WOOD), box(1, 0, 1, 15, 7.5, 15), -1);
    public static final Block MEUBLE_TV = new FurnitureBlock(meuble(SoundType.WOOD), box(0, 0, 2, 16, 9, 16), -1);
    public static final Block LAMPE = new FurnitureBlock(meuble(SoundType.METAL).lightLevel(st -> 15), box(4, 0, 4, 12, 16, 12), -1);

    public static EntityType<SeatEntity> SEAT;
    public static final List<Item> TAB = new ArrayList<>();

    private static void reg(String name, Block block) {
        Registry.register(BuiltInRegistries.BLOCK, id(name), block);
        Item item = Registry.register(BuiltInRegistries.ITEM, id(name), new BlockItem(block, new Item.Properties()));
        TAB.add(item);
    }

    public static final Item TELECOMMANDE = new TelecommandeItem(new Item.Properties().stacksTo(1));

    public static BlockEntityType<ScreenBlockEntity> ECRAN_BE;
    public static BlockEntityType<com.math0235.noxecrans.creature.TourBlockEntity> TOUR_BE;

    // ---------- Créatures et revolver (modèles 3D) ----------
    public static EntityType<com.math0235.noxecrans.creature.NoxCreature> JAGUAR, TORTUE;
    public static EntityType<com.math0235.noxecrans.creature.NoxFlyer> ROUGE_GORGE, COLIBRI;
    public static EntityType<com.math0235.noxecrans.creature.Etincelle> ETINCELLE;
    public static final Item REVOLVER = new com.math0235.noxecrans.creature.RevolverItem(new Item.Properties().stacksTo(1));

    // Ponts vers le côté client (remplis par NoxEcransClient)
    public static Consumer<BlockPos> openScreenGui = pos -> { };
    public static Runnable openPc = () -> { };
    public static Runnable openPhone = () -> { };
    public static Consumer<BlockPos> openTvGui = pos -> { };

    /** Clic sur la page web à l'endroit visé (renvoie false si impossible). */
    public interface ClickHook { boolean click(BlockPos master, Direction facing, Vec3 hit); }
    public static ClickHook clickHook = (m, f, h) -> false;

    @Override
    public void onInitialize() {
        reg("tele", TELE);
        reg("ecran", ECRAN);
        reg("pc", PC);
        reg("pc_portable", PC_PORTABLE);
        Registry.register(BuiltInRegistries.BLOCK, id("telephone"), TELEPHONE);
        TAB.add(Registry.register(BuiltInRegistries.ITEM, id("telephone"), new PhoneItem(TELEPHONE, new Item.Properties().stacksTo(1))));
        reg("tele_oled", TELE_OLED);
        reg("tour_gamer", TOUR_GAMER);
        reg("bureau_gaming", BUREAU_GAMING);
        reg("fauteuil_gaming", FAUTEUIL_GAMING);
        reg("bureau", BUREAU);
        reg("fauteuil", FAUTEUIL);
        reg("canape", CANAPE);
        reg("table_basse", TABLE_BASSE);
        reg("meuble_tv", MEUBLE_TV);
        reg("lampe", LAMPE);
        Registry.register(BuiltInRegistries.ITEM, id("telecommande"), TELECOMMANDE);
        TAB.add(TELECOMMANDE);
        registerHouses();

        SEAT = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("siege"),
                EntityType.Builder.<SeatEntity>of(SeatEntity::new, MobCategory.MISC)
                        .sized(0.4f, 0.1f).noSummon().clientTrackingRange(10).build("siege"));

        registerCreatures();
        TOUR_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("tour_gamer"),
                BlockEntityType.Builder.of(com.math0235.noxecrans.creature.TourBlockEntity::new, TOUR_GAMER).build(null));

        ECRAN_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("ecran"),
                BlockEntityType.Builder.of(ScreenBlockEntity::new, ECRAN, TELE, TELE_OLED).build(null));

        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("onglet"), FabricItemGroup.builder()
                .title(Component.literal("NØX Écrans"))
                .icon(() -> new ItemStack(ECRAN))
                .displayItems((params, output) -> TAB.forEach(output::accept))
                .build());

        // Emotes : le serveur renvoie l'emote à tous les joueurs proches
        PayloadTypeRegistry.playC2S().register(EmotePayloads.Start.TYPE, EmotePayloads.Start.CODEC);
        PayloadTypeRegistry.playS2C().register(EmotePayloads.Sync.TYPE, EmotePayloads.Sync.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(EmotePayloads.Start.TYPE, (payload, context) ->
                context.server().execute(() -> {
                    var player = context.player();
                    int id = Math.max(-1, Math.min(payload.id(), 31));
                    var sync = new EmotePayloads.Sync(player.getUUID(), id);
                    ServerPlayNetworking.send(player, sync);
                    for (var other : net.fabricmc.fabric.api.networking.v1.PlayerLookup.tracking(player)) {
                        ServerPlayNetworking.send(other, sync);
                    }
                }));

        // Réseau : le client envoie l'URL choisie, le serveur la garde et la partage à tout le monde
        PayloadTypeRegistry.playC2S().register(SetUrlPayload.TYPE, SetUrlPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SetUrlPayload.TYPE, (payload, context) ->
                context.server().execute(() -> {
                    var player = context.player();
                    BlockPos pos = payload.pos();
                    if (player.distanceToSqr(pos.getCenter()) > 64.0 * 64.0) return;
                    if (player.serverLevel().getBlockEntity(pos) instanceof ScreenBlockEntity screen) {
                        screen.setUrl(payload.url());
                    }
                }));
    }

    // ---------- Maisons préfabriquées ----------
    private static void registerHouses() {
        for (HouseItem.Type t : HouseItem.Type.values()) {
            Item it = Registry.register(BuiltInRegistries.ITEM, id("maison_" + t.id),
                    new HouseItem(t, new Item.Properties().stacksTo(16)));
            TAB.add(it);
        }
    }

    // ---------- Créatures ----------
    private static <T extends net.minecraft.world.entity.Mob> EntityType<T> creature(String name, net.minecraft.world.entity.EntityType.EntityFactory<T> f,
            float w, float h, double hp, double speed, boolean flyer, int c1, int c2) {
        var attrs = net.minecraft.world.entity.Mob.createMobAttributes()
                .add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH, hp)
                .add(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, speed);
        if (flyer) attrs.add(net.minecraft.world.entity.ai.attributes.Attributes.FLYING_SPEED, speed * 2.2);
        final var a = attrs;
        EntityType<T> type = Registry.register(BuiltInRegistries.ENTITY_TYPE, id(name),
                net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder.<T>createMob()
                        .entityFactory(f).spawnGroup(MobCategory.CREATURE)
                        .dimensions(net.minecraft.world.entity.EntityDimensions.scalable(w, h))
                        .trackRangeChunks(10)
                        .defaultAttributes(() -> a)
                        .spawnRestriction(net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                                (t, level, reason, pos, random) -> level.getBlockState(pos.below()).is(net.minecraft.tags.BlockTags.ANIMALS_SPAWNABLE_ON)
                                        && level.getRawBrightness(pos, 0) > 8)
                        .build());
        Item egg = Registry.register(BuiltInRegistries.ITEM, id(name + "_oeuf"),
                new net.minecraft.world.item.SpawnEggItem(type, c1, c2, new Item.Properties()));
        TAB.add(egg);
        return type;
    }

    @SafeVarargs
    private static void spawn(EntityType<?> type, int weight, int min, int max, net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome>... biomes) {
        net.fabricmc.fabric.api.biome.v1.BiomeModifications.addSpawn(
                net.fabricmc.fabric.api.biome.v1.BiomeSelectors.includeByKey(biomes), MobCategory.CREATURE, type, weight, min, max);
    }

    private static void registerCreatures() {
        JAGUAR = creature("jaguar", com.math0235.noxecrans.creature.NoxCreature::new, 0.9f, 1.0f, 20, 0.3, false, 0xC9973A, 0x2B1D0E);
        TORTUE = creature("tortue", com.math0235.noxecrans.creature.NoxCreature::new, 0.8f, 0.5f, 30, 0.08, false, 0x7A6A3A, 0xC8B070);
        ROUGE_GORGE = creature("rouge_gorge", com.math0235.noxecrans.creature.NoxFlyer::new, 0.35f, 0.35f, 4, 0.2, true, 0xE8762C, 0x6B5B45);
        COLIBRI = creature("colibri", com.math0235.noxecrans.creature.NoxFlyer::new, 0.4f, 0.3f, 6, 0.25, true, 0x2E8B57, 0xB0B8C0);
        ETINCELLE = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("etincelle"),
                EntityType.Builder.<com.math0235.noxecrans.creature.Etincelle>of(com.math0235.noxecrans.creature.Etincelle::new, MobCategory.MISC)
                        .sized(0.25f, 0.25f).clientTrackingRange(8).updateInterval(10).build("etincelle"));
        Registry.register(BuiltInRegistries.ITEM, id("revolver"), REVOLVER);
        TAB.add(REVOLVER);

        spawn(JAGUAR, 8, 1, 1, net.minecraft.world.level.biome.Biomes.JUNGLE, net.minecraft.world.level.biome.Biomes.SPARSE_JUNGLE, net.minecraft.world.level.biome.Biomes.BAMBOO_JUNGLE);
        spawn(TORTUE, 6, 1, 2, net.minecraft.world.level.biome.Biomes.BEACH, net.minecraft.world.level.biome.Biomes.SWAMP, net.minecraft.world.level.biome.Biomes.MANGROVE_SWAMP, net.minecraft.world.level.biome.Biomes.SAVANNA);
        spawn(ROUGE_GORGE, 10, 1, 3, net.minecraft.world.level.biome.Biomes.FOREST, net.minecraft.world.level.biome.Biomes.BIRCH_FOREST, net.minecraft.world.level.biome.Biomes.FLOWER_FOREST,
                net.minecraft.world.level.biome.Biomes.PLAINS, net.minecraft.world.level.biome.Biomes.MEADOW, net.minecraft.world.level.biome.Biomes.CHERRY_GROVE);
        spawn(COLIBRI, 4, 1, 2, net.minecraft.world.level.biome.Biomes.FLOWER_FOREST, net.minecraft.world.level.biome.Biomes.JUNGLE, net.minecraft.world.level.biome.Biomes.MEADOW,
                net.minecraft.world.level.biome.Biomes.CHERRY_GROVE, net.minecraft.world.level.biome.Biomes.SUNFLOWER_PLAINS);
    }
}
