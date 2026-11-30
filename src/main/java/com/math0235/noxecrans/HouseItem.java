package com.math0235.noxecrans;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * Maison préfabriquée : clic droit = la maison se construit devant toi, déjà meublée.
 * Fait par math_0235.
 */
public class HouseItem extends Item {
    public enum Type {
        MODERNE("moderne", "Maison moderne"),
        CHALET("chalet", "Chalet");

        final String id;
        final String nom;

        Type(String id, String nom) {
            this.id = id;
            this.nom = nom;
        }
    }

    private final Type type;

    public HouseItem(Type type, Properties properties) {
        super(properties);
        this.type = type;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            Direction f = player.getDirection();
            int w = type == Type.MODERNE ? 13 : 9;
            BlockPos origin = player.blockPosition().below().relative(f, 2).relative(f.getClockWise(), -(w / 2));
            Builder b = new Builder(level, origin, f);
            if (type == Type.MODERNE) moderne(b);
            else chalet(b);
            if (!player.getAbilities().instabuild) stack.shrink(1);
            player.displayClientMessage(Component.literal("§d" + type.nom + " construite ! §7(fait par math_0235)"), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    // ---------- Outil de construction (coordonnées locales) ----------
    static final class Builder {
        final Level level;
        final BlockPos o;
        final Direction f;
        final Direction r;

        Builder(Level level, BlockPos o, Direction f) {
            this.level = level;
            this.o = o;
            this.f = f;
            this.r = f.getClockWise();
        }

        /** x = vers la droite, y = vers le haut, z = en s'éloignant du joueur. */
        BlockPos p(int x, int y, int z) {
            return o.relative(r, x).relative(f, z).above(y);
        }

        /** F = au fond, B = vers l'entrée, R = droite, L = gauche. */
        Direction d(char c) {
            return switch (c) {
                case 'F' -> f;
                case 'B' -> f.getOpposite();
                case 'R' -> r;
                default -> r.getOpposite();
            };
        }

        void set(int x, int y, int z, BlockState s) {
            level.setBlock(p(x, y, z), s, 3);
        }

        void setQuiet(int x, int y, int z, BlockState s) {
            level.setBlock(p(x, y, z), s, 2);
        }

        void set(int x, int y, int z, Block b) {
            set(x, y, z, b.defaultBlockState());
        }

        void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
            for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++)
                for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++)
                    for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++)
                        set(x, y, z, s);
        }

        void fill(int x1, int y1, int z1, int x2, int y2, int z2, Block b) {
            fill(x1, y1, z1, x2, y2, z2, b.defaultBlockState());
        }

        BlockState facing(Block b, char dir) {
            return b.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, d(dir));
        }

        void meuble(int x, int y, int z, Block b, char dir) {
            set(x, y, z, facing(b, dir));
        }

        /** Porte (2 blocs) à l'emplacement x,z. */
        void porte(int x, int y, int z, Block door, char dir) {
            BlockState s = door.defaultBlockState().setValue(DoorBlock.FACING, d(dir)).setValue(DoorBlock.HINGE, DoorHingeSide.LEFT);
            setQuiet(x, y, z, s.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
            setQuiet(x, y + 1, z, s.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        }

        /** Lit : pied en x,z, tête un bloc plus loin dans la direction dir. */
        void lit(int x, int y, int z, Block bed, char dir) {
            Direction dd = d(dir);
            BlockState s = bed.defaultBlockState().setValue(BedBlock.FACING, dd);
            BlockPos foot = p(x, y, z);
            level.setBlock(foot, s.setValue(BedBlock.PART, BedPart.FOOT), 2);
            level.setBlock(foot.relative(dd), s.setValue(BedBlock.PART, BedPart.HEAD), 2);
        }

        /** Vide la zone et pose une fondation sous la maison. */
        void terrain(int w, int h, int dpt) {
            fill(-1, 1, -1, w, h, dpt, Blocks.AIR);
            for (int x = -1; x <= w; x++)
                for (int z = -1; z <= dpt; z++)
                    if (level.getBlockState(p(x, -1, z)).canBeReplaced()) set(x, -1, z, Blocks.STONE_BRICKS);
        }
    }

    // ---------- Maison moderne (13 x 11) ----------
    private static void moderne(Builder b) {
        int W = 12, D = 10;
        b.terrain(W + 1, 8, D + 1);
        b.fill(-1, 0, -1, W + 1, 0, D + 1, Blocks.POLISHED_ANDESITE);       // terrasse
        b.fill(0, 0, 0, W, 0, D, Blocks.SMOOTH_QUARTZ);                       // sol
        // Murs blancs
        for (int y = 1; y <= 5; y++) {
            for (int x = 0; x <= W; x++) {
                b.set(x, y, 0, Blocks.WHITE_CONCRETE);
                b.set(x, y, D, Blocks.WHITE_CONCRETE);
            }
            for (int z = 0; z <= D; z++) {
                b.set(0, y, z, Blocks.WHITE_CONCRETE);
                b.set(W, y, z, Blocks.WHITE_CONCRETE);
            }
        }
        // Piliers gris
        for (int y = 1; y <= 5; y++) {
            b.set(0, y, 0, Blocks.GRAY_CONCRETE);
            b.set(W, y, 0, Blocks.GRAY_CONCRETE);
            b.set(0, y, D, Blocks.GRAY_CONCRETE);
            b.set(W, y, D, Blocks.GRAY_CONCRETE);
        }
        // Grandes baies vitrées
        b.fill(2, 2, 0, 4, 4, 0, Blocks.GLASS);
        b.fill(8, 2, 0, 10, 4, 0, Blocks.GLASS);
        b.fill(0, 2, 3, 0, 4, 7, Blocks.GLASS);
        b.fill(2, 2, D, 10, 4, D, Blocks.GLASS);
        b.fill(W, 2, 1, W, 4, 2, Blocks.GLASS);
        b.fill(W, 2, 8, W, 4, 9, Blocks.GLASS);
        // Porte d'entrée
        b.porte(6, 1, 0, Blocks.DARK_OAK_DOOR, 'B');
        b.set(6, 3, 0, Blocks.WHITE_CONCRETE);
        // Toit plat qui dépasse + lumières encastrées
        b.fill(-1, 6, -1, W + 1, 6, D + 1, Blocks.SMOOTH_QUARTZ);
        b.fill(-1, 6, -1, W + 1, 6, -1, Blocks.BLACK_CONCRETE);
        for (int x : new int[]{3, 6, 9})
            for (int z : new int[]{3, 7}) b.set(x, 6, z, Blocks.SEA_LANTERN);

        // Salon : télé 3x2 au mur de droite, meuble TV, canapé, table basse, tapis
        b.fill(7, 1, 3, 10, 1, 7, Blocks.GRAY_CARPET);
        for (int z = 4; z <= 6; z++) {
            b.meuble(W - 1, 1, z, NoxEcrans.MEUBLE_TV, 'L');
            b.meuble(W - 1, 2, z, NoxEcrans.TELE, 'L');
            b.meuble(W - 1, 3, z, NoxEcrans.TELE, 'L');
            b.meuble(7, 1, z, NoxEcrans.CANAPE, 'R');
        }
        b.meuble(9, 1, 5, NoxEcrans.TABLE_BASSE, 'R');
        b.meuble(8, 1, 3, NoxEcrans.FAUTEUIL, 'R');
        b.meuble(8, 1, 7, NoxEcrans.FAUTEUIL, 'R');
        b.meuble(W - 1, 1, 7, NoxEcrans.LAMPE, 'L');

        // Coin gaming au fond à gauche
        b.meuble(2, 1, D - 1, NoxEcrans.BUREAU_GAMING, 'B');
        b.meuble(3, 1, D - 1, NoxEcrans.BUREAU_GAMING, 'B');
        b.meuble(2, 2, D - 1, NoxEcrans.PC, 'B');
        b.meuble(3, 2, D - 1, NoxEcrans.PC_PORTABLE, 'B');
        b.meuble(1, 1, D - 1, NoxEcrans.TOUR_GAMER, 'B');
        b.meuble(2, 1, D - 2, NoxEcrans.FAUTEUIL_GAMING, 'F');

        // Chambre au fond à droite
        b.lit(9, 1, D - 2, Blocks.RED_BED, 'F');
        b.lit(10, 1, D - 2, Blocks.RED_BED, 'F');
        b.meuble(8, 1, D - 1, NoxEcrans.LAMPE, 'B');

        // Plantes
        b.set(1, 1, 1, Blocks.POTTED_FERN);
        b.set(W - 1, 1, 1, Blocks.POTTED_BAMBOO);
        b.set(1, 1, 5, Blocks.POTTED_FERN);
    }

    // ---------- Chalet en bois (9 x 9) ----------
    private static void chalet(Builder b) {
        int W = 8, D = 8;
        b.terrain(W + 1, 11, D + 1);
        b.fill(0, 0, 0, W, 0, D, Blocks.SPRUCE_PLANKS);
        // Murs
        for (int y = 1; y <= 4; y++) {
            for (int x = 0; x <= W; x++) {
                b.set(x, y, 0, Blocks.SPRUCE_PLANKS);
                b.set(x, y, D, Blocks.SPRUCE_PLANKS);
            }
            for (int z = 0; z <= D; z++) {
                b.set(0, y, z, Blocks.SPRUCE_PLANKS);
                b.set(W, y, z, Blocks.SPRUCE_PLANKS);
            }
            b.set(0, y, 0, Blocks.SPRUCE_LOG);
            b.set(W, y, 0, Blocks.SPRUCE_LOG);
            b.set(0, y, D, Blocks.SPRUCE_LOG);
            b.set(W, y, D, Blocks.SPRUCE_LOG);
        }
        // Fenêtres
        b.fill(1, 2, 0, 2, 3, 0, Blocks.GLASS);
        b.fill(6, 2, 0, 7, 3, 0, Blocks.GLASS);
        b.fill(0, 2, 3, 0, 3, 5, Blocks.GLASS);
        b.fill(W, 2, 3, W, 3, 5, Blocks.GLASS);
        b.porte(4, 1, 0, Blocks.SPRUCE_DOOR, 'B');
        // Toit en pente (escaliers) + pignons
        for (int k = 0; k <= 4; k++) {
            int y = 5 + k;
            for (int x = -1; x <= W + 1; x++) {
                b.set(x, y, -1 + k, b.facing(Blocks.SPRUCE_STAIRS, 'F').setValue(StairBlock.HALF, Half.BOTTOM));
                b.set(x, y, D + 1 - k, b.facing(Blocks.SPRUCE_STAIRS, 'B').setValue(StairBlock.HALF, Half.BOTTOM));
            }
            for (int z = k; z <= D - k; z++) {
                b.set(0, y, z, Blocks.SPRUCE_PLANKS);
                b.set(W, y, z, Blocks.SPRUCE_PLANKS);
            }
        }
        b.fill(-1, 9, 4, W + 1, 9, 4, Blocks.SPRUCE_SLAB);
        b.set(0, 6, 4, Blocks.GLASS);
        b.set(W, 6, 4, Blocks.GLASS);
        b.set(4, 5, 4, Blocks.LANTERN);
        b.set(2, 5, 2, Blocks.LANTERN);
        b.set(6, 5, 6, Blocks.LANTERN);

        // Cheminée au fond
        b.fill(3, 1, D - 1, 5, 3, D - 1, Blocks.BRICKS);
        b.set(4, 1, D - 1, Blocks.CAMPFIRE);
        b.set(4, 2, D - 1, Blocks.BRICKS);
        b.fill(4, 4, D, 4, 10, D, Blocks.BRICKS);
        b.set(4, 1, D, Blocks.BRICKS);

        // Salon cosy
        b.fill(2, 1, 3, 6, 1, 5, Blocks.RED_CARPET);
        b.meuble(3, 1, 4, NoxEcrans.FAUTEUIL, 'F');
        b.meuble(5, 1, 4, NoxEcrans.FAUTEUIL, 'F');
        b.meuble(4, 1, 5, NoxEcrans.TABLE_BASSE, 'F');
        // Télé au mur de gauche + canapé en face
        for (int z = 2; z <= 3; z++) {
            b.meuble(1, 1, z, NoxEcrans.MEUBLE_TV, 'R');
            b.meuble(1, 2, z, NoxEcrans.TELE, 'R');
        }
        b.meuble(3, 1, 2, NoxEcrans.CANAPE, 'L');
        b.meuble(3, 1, 1, NoxEcrans.CANAPE, 'L');
        // Lit et bureau
        b.lit(7, 1, 5, Blocks.BROWN_BED, 'F');
        b.meuble(7, 1, 2, NoxEcrans.BUREAU, 'R');
        b.meuble(7, 2, 2, NoxEcrans.PC_PORTABLE, 'L');
        b.meuble(6, 1, 2, NoxEcrans.LAMPE, 'B');
        b.set(1, 1, D - 1, Blocks.POTTED_SPRUCE_SAPLING);
    }
}
