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

    // ---------- Meubles ----------
    private static BlockBehaviour.Properties meuble(SoundType s) {
        return BlockBehaviour.Properties.of().strength(1.0f).sound(s).noOcclusion();
    }
    public static final Block TOUR_GAMER = new FurnitureBlock(meuble(SoundType.METAL).lightLevel(st -> 7), box(4, 0, 2, 12, 13, 14), -1);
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

    // Ponts vers le côté client (remplis par NoxEcransClient)
    public static Consumer<BlockPos> openScreenGui = pos -> { };
    public static Runnable openPc = () -> { };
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

        ECRAN_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("ecran"),
                BlockEntityType.Builder.of(ScreenBlockEntity::new, ECRAN, TELE).build(null));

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
}
