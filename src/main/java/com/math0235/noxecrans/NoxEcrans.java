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
            .strength(1.0f).sound(SoundType.GLASS));
    public static final Block PC = new PcBlock(BlockBehaviour.Properties.of()
            .strength(1.5f).sound(SoundType.METAL));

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
        Registry.register(BuiltInRegistries.BLOCK, id("ecran"), ECRAN);
        Registry.register(BuiltInRegistries.BLOCK, id("pc"), PC);
        Registry.register(BuiltInRegistries.BLOCK, id("tele"), TELE);
        Registry.register(BuiltInRegistries.ITEM, id("tele"), new BlockItem(TELE, new Item.Properties()));
        Registry.register(BuiltInRegistries.ITEM, id("ecran"), new BlockItem(ECRAN, new Item.Properties()));
        Registry.register(BuiltInRegistries.ITEM, id("pc"), new BlockItem(PC, new Item.Properties()));
        Registry.register(BuiltInRegistries.ITEM, id("telecommande"), TELECOMMANDE);

        ECRAN_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("ecran"),
                BlockEntityType.Builder.of(ScreenBlockEntity::new, ECRAN, TELE).build(null));

        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("onglet"), FabricItemGroup.builder()
                .title(Component.literal("NØX Écrans"))
                .icon(() -> new ItemStack(ECRAN))
                .displayItems((params, output) -> {
                    output.accept(TELE);
                    output.accept(ECRAN);
                    output.accept(PC);
                    output.accept(TELECOMMANDE);
                })
                .build());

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
}
