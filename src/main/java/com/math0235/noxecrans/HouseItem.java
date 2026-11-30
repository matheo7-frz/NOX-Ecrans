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
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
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
        MODERNE("moderne", "Maison moderne", 13),
        CHALET("chalet", "Chalet", 9),
        CABANE("cabane", "Cabane dans l'arbre", 11),
        VILLA("villa", "Villa avec piscine", 17),
        GAMER("gamer", "Maison gamer", 11),
        ARCHITECTE("architecte", "Maison d'architecte", 15);

        final String id;
        final String nom;
        final int largeur;

        Type(String id, String nom, int largeur) {
            this.id = id;
            this.nom = nom;
            this.largeur = largeur;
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
            int w = type.largeur;
            BlockPos origin = player.blockPosition().below().relative(f, 2).relative(f.getClockWise(), -(w / 2));
            Builder b = new Builder(level, origin, f);
            switch (type) {
                case MODERNE -> moderne(b);
                case CHALET -> chalet(b);
                case CABANE -> cabane(b);
                case VILLA -> villa(b);
                case GAMER -> gamer(b);
                case ARCHITECTE -> architecte(b);
            }
            // Jardin tout autour : pelouse, haies, fleurs, lampadaires et arbres
            switch (type) {
                case MODERNE -> jardin(b, 12, 10);
                case CHALET -> jardin(b, 8, 8);
                case CABANE -> jardin(b, 10, 10);
                case VILLA -> jardin(b, 16, 16);
                case GAMER -> jardin(b, 10, 8);
                case ARCHITECTE -> jardin(b, 15, 13);
            }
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

    // ---------- Cabane dans l'arbre (11 x 11) ----------
    private static void cabane(Builder b) {
        int W = 10, D = 10;
        b.terrain(W + 1, 20, D + 1);
        b.fill(0, 0, 0, W, 0, D, Blocks.GRASS_BLOCK);
        // Le grand arbre (tronc 2x2) et ses racines
        b.fill(5, 1, 5, 6, 16, 6, Blocks.OAK_LOG);
        b.set(4, 1, 5, Blocks.OAK_WOOD); b.set(7, 1, 6, Blocks.OAK_WOOD); b.set(6, 1, 4, Blocks.OAK_WOOD); b.set(5, 1, 7, Blocks.OAK_WOOD);
        // Poteaux qui tiennent la plateforme
        for (int[] c : new int[][]{{2, 2}, {9, 2}, {2, 9}, {9, 9}}) b.fill(c[0], 1, c[1], c[0], 6, c[1], Blocks.DARK_OAK_FENCE);
        // Plateforme ronde + garde-corps + lanternes
        for (int x = 0; x <= W; x++) {
            for (int z = 0; z <= D; z++) {
                double dx = x - 5.5, dz = z - 5.5, r = Math.sqrt(dx * dx + dz * dz);
                if (r <= 5.6 && !(x >= 5 && x <= 6 && z >= 5 && z <= 6)) b.set(x, 7, z, Blocks.SPRUCE_PLANKS);
                if (r > 4.6 && r <= 5.6) {
                    b.set(x, 8, z, Blocks.SPRUCE_FENCE);
                    if ((x + z) % 4 == 0) b.set(x, 9, z, Blocks.LANTERN);
                }
            }
        }
        // La cabane
        for (int y = 8; y <= 11; y++) {
            for (int x = 3; x <= 8; x++) { b.set(x, y, 3, Blocks.SPRUCE_PLANKS); b.set(x, y, 8, Blocks.SPRUCE_PLANKS); }
            for (int z = 3; z <= 8; z++) { b.set(3, y, z, Blocks.SPRUCE_PLANKS); b.set(8, y, z, Blocks.SPRUCE_PLANKS); }
            b.set(3, y, 3, Blocks.SPRUCE_LOG); b.set(8, y, 3, Blocks.SPRUCE_LOG); b.set(3, y, 8, Blocks.SPRUCE_LOG); b.set(8, y, 8, Blocks.SPRUCE_LOG);
        }
        b.fill(4, 9, 3, 5, 10, 3, Blocks.GLASS);
        b.fill(3, 9, 5, 3, 10, 6, Blocks.GLASS);
        b.fill(8, 9, 5, 8, 10, 6, Blocks.GLASS);
        b.fill(4, 9, 8, 7, 10, 8, Blocks.GLASS);
        b.porte(7, 8, 3, Blocks.SPRUCE_DOOR, 'B');
        // Toit en pyramide
        b.fill(2, 12, 2, 9, 12, 9, Blocks.DARK_OAK_PLANKS);
        b.fill(3, 13, 3, 8, 13, 8, Blocks.DARK_OAK_PLANKS);
        b.fill(4, 14, 4, 7, 14, 7, Blocks.DARK_OAK_PLANKS);
        b.fill(5, 12, 5, 6, 16, 6, Blocks.OAK_LOG);
        // Échelle qui monte le long du tronc jusque dans la cabane
        for (int y = 1; y <= 8; y++) b.set(5, y, 4, b.facing(Blocks.LADDER, 'B'));
        // Feuillage
        BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int x = -1; x <= W + 1; x++)
            for (int y = 13; y <= 20; y++)
                for (int z = -1; z <= D + 1; z++) {
                    double dx = (x - 5.5) / 6.5, dy = (y - 16.5) / 3.8, dz = (z - 5.5) / 6.5;
                    if (dx * dx + dy * dy + dz * dz <= 1 && b.level.getBlockState(b.p(x, y, z)).isAir()) b.set(x, y, z, leaves);
                }
        // Intérieur
        b.lit(4, 8, 6, Blocks.GREEN_BED, 'F');
        b.meuble(7, 8, 7, NoxEcrans.BUREAU, 'B');
        b.meuble(7, 9, 7, NoxEcrans.PC_PORTABLE, 'B');
        b.meuble(7, 8, 5, NoxEcrans.FAUTEUIL, 'L');
        b.meuble(4, 8, 4, NoxEcrans.LAMPE, 'F');
        b.set(6, 11, 4, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        // Fleurs autour
        Block[] fleurs = {Blocks.POPPY, Blocks.DANDELION, Blocks.CORNFLOWER, Blocks.OXEYE_DAISY};
        for (int i = 0; i <= W; i += 2) { b.set(i, 1, 0, fleurs[i % 4]); b.set(i, 1, D, fleurs[(i + 1) % 4]); }
    }

    // ---------- Villa avec piscine (17 x 17) ----------
    private static void villa(Builder b) {
        int W = 16, D = 16;
        b.terrain(W + 1, 12, D + 1);
        b.fill(-1, 0, -1, W + 1, 0, D + 1, Blocks.SMOOTH_STONE);
        // Piscine éclairée
        b.fill(1, -3, -1, 15, 0, 4, Blocks.PRISMARINE_BRICKS);
        b.fill(2, -2, 0, 14, 0, 3, Blocks.WATER);
        for (int x : new int[]{4, 8, 12}) b.set(x, -3, 1, Blocks.SEA_LANTERN);
        b.fill(1, 0, -1, 15, 0, -1, Blocks.SMOOTH_QUARTZ);
        b.fill(1, 0, 4, 15, 0, 4, Blocks.SMOOTH_QUARTZ);
        b.fill(1, 0, 0, 1, 0, 3, Blocks.SMOOTH_QUARTZ);
        b.fill(15, 0, 0, 15, 0, 3, Blocks.SMOOTH_QUARTZ);
        b.meuble(16, 1, 1, NoxEcrans.FAUTEUIL, 'L');
        b.meuble(16, 1, 2, NoxEcrans.FAUTEUIL, 'L');
        b.meuble(0, 1, 1, NoxEcrans.FAUTEUIL, 'R');
        b.meuble(0, 1, 2, NoxEcrans.FAUTEUIL, 'R');
        // Maison sur 2 étages (z de 5 à 16)
        int z0 = 5;
        b.fill(0, 0, z0, W, 0, D, Blocks.SMOOTH_QUARTZ);
        for (int y = 1; y <= 9; y++) {
            Block wall = y == 5 ? Blocks.BLACK_CONCRETE : Blocks.WHITE_CONCRETE;
            for (int x = 0; x <= W; x++) { b.set(x, y, z0, wall); b.set(x, y, D, wall); }
            for (int z = z0; z <= D; z++) { b.set(0, y, z, wall); b.set(W, y, z, wall); }
        }
        b.fill(1, 5, z0 + 1, W - 1, 5, D - 1, Blocks.SMOOTH_QUARTZ);          // plafond / sol de l'étage
        b.fill(-1, 10, z0 - 1, W + 1, 10, D + 1, Blocks.SMOOTH_QUARTZ);       // toit plat
        b.fill(-1, 10, z0 - 1, W + 1, 10, z0 - 1, Blocks.BLACK_CONCRETE);
        // Baies vitrées
        b.fill(2, 1, z0, 14, 4, z0, Blocks.GLASS);
        b.fill(1, 6, z0, 15, 9, z0, Blocks.GLASS);
        b.fill(0, 2, z0 + 2, 0, 3, D - 2, Blocks.GLASS);
        b.fill(W, 2, z0 + 2, W, 3, D - 2, Blocks.GLASS);
        b.fill(0, 7, z0 + 2, 0, 8, D - 2, Blocks.GLASS);
        b.fill(W, 7, z0 + 2, W, 8, D - 2, Blocks.GLASS);
        b.fill(3, 2, D, 13, 3, D, Blocks.GLASS);
        b.fill(3, 7, D, 13, 8, D, Blocks.GLASS);
        b.porte(8, 1, z0, Blocks.DARK_OAK_DOOR, 'B');
        b.fill(8, 3, z0, 8, 4, z0, Blocks.WHITE_CONCRETE);
        // Escalier vers l'étage
        for (int k = 1; k <= 4; k++) {
            for (int x = 1; x <= 2; x++) {
                b.set(x, k, z0 + 1 + k, b.facing(Blocks.QUARTZ_STAIRS, 'F').setValue(StairBlock.HALF, Half.BOTTOM));
                b.set(x, 5, z0 + 1 + k, Blocks.AIR);
            }
        }
        // Lumières
        for (int x : new int[]{5, 9, 13})
            for (int z : new int[]{8, 13}) { b.set(x, 5, z, Blocks.SEA_LANTERN); b.set(x, 10, z, Blocks.SEA_LANTERN); }
        // Rez-de-chaussée : salon avec télé 4x2
        for (int z = 9; z <= 12; z++) {
            b.meuble(W - 1, 1, z, NoxEcrans.MEUBLE_TV, 'L');
            b.meuble(W - 1, 2, z, NoxEcrans.TELE, 'L');
            b.meuble(W - 1, 3, z, NoxEcrans.TELE, 'L');
            b.meuble(11, 1, z, NoxEcrans.CANAPE, 'R');
        }
        b.fill(12, 1, 9, 14, 1, 12, Blocks.WHITE_CARPET);
        b.meuble(13, 1, 10, NoxEcrans.TABLE_BASSE, 'R');
        b.meuble(13, 1, 11, NoxEcrans.TABLE_BASSE, 'R');
        b.meuble(12, 1, 8, NoxEcrans.FAUTEUIL, 'R');
        b.meuble(12, 1, 13, NoxEcrans.FAUTEUIL, 'R');
        b.meuble(W - 1, 1, 14, NoxEcrans.LAMPE, 'L');
        // Cuisine au fond
        b.meuble(4, 1, D - 1, Blocks.SMOKER, 'B');
        b.meuble(5, 1, D - 1, Blocks.FURNACE, 'B');
        b.set(6, 1, D - 1, Blocks.CRAFTING_TABLE);
        b.set(7, 1, D - 1, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
        b.set(8, 1, D - 1, Blocks.BARREL);
        b.set(9, 1, D - 1, Blocks.BARREL);
        b.meuble(6, 1, 12, NoxEcrans.TABLE_BASSE, 'F');
        b.meuble(5, 1, 12, NoxEcrans.FAUTEUIL, 'R');
        b.meuble(7, 1, 12, NoxEcrans.FAUTEUIL, 'L');
        // Étage : chambre
        b.lit(13, 6, 12, Blocks.WHITE_BED, 'F');
        b.lit(14, 6, 12, Blocks.WHITE_BED, 'F');
        b.meuble(12, 6, 14, NoxEcrans.LAMPE, 'B');
        // Étage : salle gaming avec grand écran
        b.meuble(4, 6, D - 1, NoxEcrans.BUREAU_GAMING, 'B');
        b.meuble(5, 6, D - 1, NoxEcrans.BUREAU_GAMING, 'B');
        b.meuble(4, 7, D - 1, NoxEcrans.PC, 'B');
        b.meuble(5, 7, D - 1, NoxEcrans.PC_PORTABLE, 'B');
        b.meuble(6, 6, D - 1, NoxEcrans.TOUR_GAMER, 'B');
        b.meuble(4, 6, D - 2, NoxEcrans.FAUTEUIL_GAMING, 'F');
        for (int z = 12; z <= 14; z++) {
            b.meuble(1, 7, z, NoxEcrans.ECRAN, 'R');
            b.meuble(1, 8, z, NoxEcrans.ECRAN, 'R');
        }
        b.meuble(4, 6, 12, NoxEcrans.CANAPE, 'L');
        b.meuble(4, 6, 13, NoxEcrans.CANAPE, 'L');
        b.set(W - 1, 6, z0 + 1, Blocks.POTTED_BAMBOO);
        b.set(W - 1, 1, z0 + 1, Blocks.POTTED_BAMBOO);
    }

    // ---------- Maison gamer néon (11 x 9) ----------
    private static void gamer(Builder b) {
        int W = 10, D = 8;
        b.terrain(W + 1, 8, D + 1);
        b.fill(0, 0, 0, W, 0, D, Blocks.BLACK_CONCRETE);
        for (int y = 1; y <= 5; y++) {
            Block wall = y == 4 ? Blocks.CRYING_OBSIDIAN : Blocks.BLACK_CONCRETE;
            for (int x = 0; x <= W; x++) { b.set(x, y, 0, wall); b.set(x, y, D, wall); }
            for (int z = 0; z <= D; z++) { b.set(0, y, z, wall); b.set(W, y, z, wall); }
        }
        b.fill(-1, 6, -1, W + 1, 6, D + 1, Blocks.BLACK_CONCRETE);
        for (int x : new int[]{3, 7}) for (int z : new int[]{2, 6}) b.set(x, 6, z, Blocks.SEA_LANTERN);
        b.fill(2, 2, 0, 3, 3, 0, Blocks.PURPLE_STAINED_GLASS);
        b.fill(7, 2, 0, 8, 3, 0, Blocks.PURPLE_STAINED_GLASS);
        b.porte(5, 1, 0, Blocks.DARK_OAK_DOOR, 'B');
        // Sol en damier violet et noir
        for (int x = 1; x < W; x++) for (int z = 1; z < D; z++) b.set(x, 1, z, (x + z) % 2 == 0 ? Blocks.PURPLE_CARPET : Blocks.BLACK_CARPET);
        // Écran géant 5x3 au fond + meuble + canapé
        for (int x = 3; x <= 7; x++) {
            b.meuble(x, 1, D - 1, NoxEcrans.MEUBLE_TV, 'B');
            for (int y = 2; y <= 4; y++) b.meuble(x, y, D - 1, NoxEcrans.ECRAN, 'B');
            b.meuble(x, 1, 4, NoxEcrans.CANAPE, 'F');
        }
        // Deux postes gaming
        b.meuble(1, 1, 2, NoxEcrans.BUREAU_GAMING, 'R');
        b.meuble(1, 2, 2, NoxEcrans.PC, 'R');
        b.meuble(2, 1, 2, NoxEcrans.FAUTEUIL_GAMING, 'L');
        b.meuble(1, 1, 3, NoxEcrans.TOUR_GAMER, 'R');
        b.meuble(W - 1, 1, 2, NoxEcrans.BUREAU_GAMING, 'L');
        b.meuble(W - 1, 2, 2, NoxEcrans.PC_PORTABLE, 'L');
        b.meuble(W - 2, 1, 2, NoxEcrans.FAUTEUIL_GAMING, 'R');
        b.meuble(W - 1, 1, 3, NoxEcrans.TOUR_GAMER, 'L');
        b.meuble(W - 1, 1, 6, NoxEcrans.LAMPE, 'L');
        b.meuble(1, 1, 6, NoxEcrans.LAMPE, 'R');
    }

    // ---------- Jardin autour de chaque maison ----------
    private static boolean libre(Builder b, int x, int y, int z) {
        return b.level.getBlockState(b.p(x, y, z)).canBeReplaced();
    }

    private static void arbre(Builder b, int x, int z, Block log, Block leaves) {
        BlockState lv = leaves.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int dx = -2; dx <= 2; dx++)
            for (int dy = 3; dy <= 6; dy++)
                for (int dz = -2; dz <= 2; dz++) {
                    int r = Math.abs(dx) + Math.abs(dz) + (dy == 6 ? 2 : dy == 3 ? 1 : 0);
                    if (r <= 3 && libre(b, x + dx, dy, z + dz)) b.set(x + dx, dy, z + dz, lv);
                }
        for (int y = 1; y <= 5; y++) b.set(x, y, z, log);
    }

    private static void lampadaire(Builder b, int x, int z) {
        if (!libre(b, x, 1, z)) return;
        b.fill(x, 1, z, x, 2, z, Blocks.DARK_OAK_FENCE);
        b.set(x, 3, z, Blocks.LANTERN);
    }

    private static void jardin(Builder b, int W, int D) {
        int m = 3;
        Block[] fleurs = {Blocks.POPPY, Blocks.DANDELION, Blocks.CORNFLOWER, Blocks.OXEYE_DAISY, Blocks.ALLIUM,
                Blocks.AZURE_BLUET, Blocks.PINK_TULIP, Blocks.WHITE_TULIP, Blocks.LILY_OF_THE_VALLEY};
        var rnd = b.level.getRandom();
        BlockState haie = Blocks.AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int x = -m; x <= W + m; x++) {
            for (int z = -1; z <= D + m; z++) {
                boolean dedans = x >= -1 && x <= W + 1 && z <= D + 1;
                if (dedans) continue;
                // sol : pelouse bien plate
                for (int y = 1; y <= 4; y++) if (!libre(b, x, y, z) && b.level.getBlockState(b.p(x, y, z)).is(net.minecraft.tags.BlockTags.DIRT)) b.set(x, y, z, Blocks.AIR);
                if (libre(b, x, 0, z) || b.level.getBlockState(b.p(x, 0, z)).is(net.minecraft.tags.BlockTags.DIRT)) b.set(x, 0, z, Blocks.GRASS_BLOCK);
                if (libre(b, x, -1, z)) b.set(x, -1, z, Blocks.DIRT);
                boolean bord = x == -m || x == W + m || z == D + m;
                if (bord) {
                    if (libre(b, x, 1, z)) b.set(x, 1, z, haie);
                } else if (libre(b, x, 1, z) && rnd.nextInt(4) == 0) {
                    b.set(x, 1, z, fleurs[rnd.nextInt(fleurs.length)]);
                }
            }
        }
        // Allée en pierre devant la porte et lampadaires
        for (int x = W / 2 - 1; x <= W / 2 + 1; x++) if (libre(b, x, 1, -1) && !b.level.getBlockState(b.p(x, 0, -1)).is(Blocks.SMOOTH_QUARTZ)) b.set(x, 0, -1, Blocks.POLISHED_DEEPSLATE);
        lampadaire(b, -m + 1, D + m - 1);
        lampadaire(b, W + m - 1, D + m - 1);
        lampadaire(b, -m + 1, 0);
        lampadaire(b, W + m - 1, 0);
        arbre(b, -m + 1, D / 2, Blocks.BIRCH_LOG, Blocks.BIRCH_LEAVES);
        arbre(b, W + m - 1, D / 2 + 1, Blocks.OAK_LOG, Blocks.FLOWERING_AZALEA_LEAVES);
    }

    // ---------- Maison d'architecte (15 x 13), 2 étages, étage en porte-à-faux ----------
    private static void architecte(Builder b) {
        int W = 14, D = 12;
        b.terrain(W + 1, 12, D + 1);
        // Sols : intérieur en quartz, terrasse en bois foncé
        b.fill(-1, 0, -1, W + 1, 0, D + 1, Blocks.POLISHED_DEEPSLATE);
        b.fill(0, 0, 0, 10, 0, D, Blocks.SMOOTH_QUARTZ);
        b.fill(11, 0, 0, W, 0, D, Blocks.STRIPPED_DARK_OAK_WOOD);
        // Jacuzzi dans la terrasse
        b.fill(12, -1, 8, 13, -1, 10, Blocks.SEA_LANTERN);
        b.fill(12, 0, 8, 13, 0, 10, Blocks.WATER);
        // Rez-de-chaussée : murs blancs
        for (int y = 1; y <= 4; y++) {
            for (int x = 0; x <= 10; x++) { b.set(x, y, 0, Blocks.WHITE_CONCRETE); b.set(x, y, D, Blocks.WHITE_CONCRETE); }
            for (int z = 0; z <= D; z++) { b.set(0, y, z, Blocks.WHITE_CONCRETE); b.set(10, y, z, Blocks.WHITE_CONCRETE); }
        }
        b.fill(1, 1, 0, 9, 4, 0, Blocks.GLASS);                  // grande baie vitrée devant
        b.fill(2, 1, D, 8, 3, D, Blocks.GLASS);                  // vitre derrière
        b.fill(0, 2, 3, 0, 3, 9, Blocks.GLASS);                  // bande vitrée côté
        b.fill(10, 1, 7, 10, 3, 11, Blocks.GLASS);               // vue sur la terrasse
        b.porte(5, 1, 0, Blocks.DARK_OAK_DOOR, 'B');
        b.porte(10, 1, 9, Blocks.DARK_OAK_DOOR, 'R');
        // Dalle de l'étage (dépasse au-dessus de la terrasse)
        b.fill(0, 5, 0, W, 5, D, Blocks.SMOOTH_QUARTZ);
        for (int x : new int[]{3, 7}) for (int z : new int[]{3, 9}) b.set(x, 5, z, Blocks.SEA_LANTERN);
        b.set(12, 5, 2, Blocks.SEA_LANTERN); b.set(12, 5, 10, Blocks.SEA_LANTERN);
        // Poteaux noirs qui tiennent le porte-à-faux
        for (int z : new int[]{0, D}) b.fill(W, 1, z, W, 4, z, Blocks.BLACK_CONCRETE);
        // Étage : bois foncé + vitres du sol au plafond
        for (int y = 6; y <= 9; y++) {
            for (int x = 2; x <= W; x++) { b.set(x, y, 0, Blocks.STRIPPED_DARK_OAK_WOOD); b.set(x, y, D, Blocks.STRIPPED_DARK_OAK_WOOD); }
            for (int z = 0; z <= D; z++) { b.set(2, y, z, Blocks.STRIPPED_DARK_OAK_WOOD); b.set(W, y, z, Blocks.STRIPPED_DARK_OAK_WOOD); }
        }
        b.fill(3, 6, 0, W - 1, 9, 0, Blocks.GLASS);
        b.fill(W, 6, 2, W, 9, D - 2, Blocks.GLASS);
        b.fill(4, 7, D, 12, 8, D, Blocks.GLASS);
        // Toit-terrasse au-dessus du rez (côté gauche) avec garde-corps en verre
        b.fill(0, 6, 0, 1, 6, D, Blocks.GLASS_PANE);
        b.fill(0, 6, 0, 1, 6, 0, Blocks.GLASS_PANE);
        // Toit plat avec bord noir et jardin suspendu
        b.fill(1, 10, -1, W + 1, 10, D + 1, Blocks.SMOOTH_QUARTZ);
        for (int x = 1; x <= W + 1; x++) { b.set(x, 10, -1, Blocks.BLACK_CONCRETE); b.set(x, 10, D + 1, Blocks.BLACK_CONCRETE); }
        for (int z = -1; z <= D + 1; z++) { b.set(1, 10, z, Blocks.BLACK_CONCRETE); b.set(W + 1, 10, z, Blocks.BLACK_CONCRETE); }
        for (int x : new int[]{5, 9, 12}) for (int z : new int[]{3, 9}) b.set(x, 10, z, Blocks.SEA_LANTERN);
        b.fill(3, 11, 1, W - 1, 11, 1, Blocks.AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        // Escalier intérieur
        for (int k = 1; k <= 4; k++) {
            for (int x = 3; x <= 4; x++) {
                b.set(x, k, 1 + k, b.facing(Blocks.QUARTZ_STAIRS, 'F').setValue(StairBlock.HALF, Half.BOTTOM));
                b.set(x, 5, 1 + k, Blocks.AIR);
            }
        }
        b.fill(5, 6, 2, 5, 6, 5, Blocks.GLASS_PANE);
        // --- Rez : salon avec télé OLED 4x2 ---
        for (int z = 2; z <= 5; z++) {
            b.meuble(9, 1, z, NoxEcrans.MEUBLE_TV, 'L');
            b.meuble(9, 2, z, NoxEcrans.TELE_OLED, 'L');
            b.meuble(9, 3, z, NoxEcrans.TELE_OLED, 'L');
            b.meuble(6, 1, z, NoxEcrans.CANAPE, 'R');
        }
        b.fill(7, 0, 2, 8, 0, 5, Blocks.GRAY_CONCRETE);
        b.meuble(7, 1, 3, NoxEcrans.TABLE_BASSE, 'R');
        b.meuble(7, 1, 4, NoxEcrans.TABLE_BASSE, 'R');
        b.set(7, 2, 3, b.facing(NoxEcrans.TELEPHONE, 'R').setValue(PcBlock.BAS, true));
        b.meuble(6, 1, 1, NoxEcrans.LAMPE, 'R');
        // --- Rez : cuisine + îlot + salle à manger ---
        b.meuble(1, 1, D - 1, Blocks.SMOKER, 'B');
        b.meuble(2, 1, D - 1, Blocks.FURNACE, 'B');
        b.set(3, 1, D - 1, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
        b.set(4, 1, D - 1, Blocks.CRAFTING_TABLE);
        b.set(5, 1, D - 1, Blocks.BARREL);
        b.fill(1, 3, D - 1, 5, 3, D - 1, b.facing(Blocks.SPRUCE_TRAPDOOR, 'B').setValue(net.minecraft.world.level.block.TrapDoorBlock.HALF, Half.TOP));
        b.fill(2, 1, 8, 4, 1, 8, Blocks.SMOOTH_QUARTZ);
        b.set(3, 2, 8, Blocks.POTTED_RED_TULIP);
        b.meuble(7, 1, 9, NoxEcrans.TABLE_BASSE, 'F');
        b.meuble(7, 1, 10, NoxEcrans.TABLE_BASSE, 'F');
        b.meuble(6, 1, 9, NoxEcrans.FAUTEUIL, 'R');
        b.meuble(6, 1, 10, NoxEcrans.FAUTEUIL, 'R');
        b.meuble(8, 1, 9, NoxEcrans.FAUTEUIL, 'L');
        b.meuble(8, 1, 10, NoxEcrans.FAUTEUIL, 'L');
        b.set(1, 1, 1, Blocks.POTTED_BAMBOO);
        // --- Étage : chambre ---
        b.lit(11, 6, 9, Blocks.GRAY_BED, 'F');
        b.lit(12, 6, 9, Blocks.GRAY_BED, 'F');
        b.meuble(10, 6, 11, NoxEcrans.LAMPE, 'B');
        b.meuble(13, 6, 11, NoxEcrans.LAMPE, 'B');
        b.fill(10, 6, 7, 13, 6, 8, Blocks.LIGHT_GRAY_CARPET);
        // --- Étage : bureau gaming ---
        b.meuble(6, 6, D - 1, NoxEcrans.BUREAU_GAMING, 'B');
        b.meuble(7, 6, D - 1, NoxEcrans.BUREAU_GAMING, 'B');
        b.meuble(6, 7, D - 1, NoxEcrans.PC, 'B');
        b.meuble(7, 7, D - 1, NoxEcrans.PC_PORTABLE, 'B');
        b.meuble(8, 6, D - 1, NoxEcrans.TOUR_GAMER, 'B');
        b.meuble(6, 6, D - 2, NoxEcrans.FAUTEUIL_GAMING, 'F');
        // --- Étage : salle de bain ---
        b.fill(10, 6, 1, 13, 6, 4, Blocks.SMOOTH_QUARTZ.defaultBlockState());
        b.fill(10, 7, 4, 13, 9, 4, Blocks.WHITE_STAINED_GLASS);
        b.fill(10, 7, 1, 13, 7, 3, Blocks.AIR);
        b.set(13, 7, 1, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
        b.set(11, 7, 1, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
        b.porte(10, 7, 4, Blocks.BIRCH_DOOR, 'B');
        // Salon de l'étage devant la grande vitre
        b.meuble(5, 6, 1, NoxEcrans.FAUTEUIL, 'F');
        b.meuble(7, 6, 1, NoxEcrans.FAUTEUIL, 'F');
        b.meuble(6, 6, 2, NoxEcrans.LAMPE, 'F');
        // Terrasse : transats et plantes
        b.meuble(12, 1, 2, NoxEcrans.FAUTEUIL, 'L');
        b.meuble(12, 1, 4, NoxEcrans.FAUTEUIL, 'L');
        b.set(W, 1, 6, Blocks.POTTED_FLOWERING_AZALEA_BUSH);
    }
}
