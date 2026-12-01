package com.math0235.noxecrans.creature;

import com.math0235.noxecrans.EmotePayloads;
import com.math0235.noxecrans.NoxEcrans;
import com.math0235.noxecrans.ScreenBlock;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** Ce que LUX fait quand on lui donne un ordre (depuis F8 ou la messagerie du PC). */
public final class LuxBrain {
    private LuxBrain() { }

    public static void say(ServerPlayer p, String msg) {
        p.sendSystemMessage(Component.literal("§d[LUX] §f" + msg));
    }

    /** Ton LUX : celui qui t'appartient, ou celui qui est en route vers toi. */
    public static Lux find(ServerPlayer p) {
        ServerLevel lvl = p.serverLevel();
        List<Lux> l = lvl.getEntitiesOfClass(Lux.class, p.getBoundingBox().inflate(160),
                x -> x.isAlive() && (x.isOwnedBy(p) || p.getUUID().equals(x.invocateur)));
        Lux best = null;
        for (Lux x : l) if (best == null || x.distanceToSqr(p) < best.distanceToSqr(p)) best = x;
        return best;
    }

    public static void handle(ServerPlayer p, String cmd) {
        Lux lux = find(p);
        if (lux == null && !cmd.equals("invoque") && !cmd.equals("viens")) {
            p.displayClientMessage(Component.literal("§7LUX n'est pas encore là. Écris-lui « Coucou LUX » ou choisis « Viens »."), true);
            return;
        }
        switch (cmd) {
            case "invoque", "viens" -> {
                if (lux == null) invoque(p);
                else {
                    lux.setOrderedToSit(false);
                    lux.mode = Lux.Mode.NONE;
                    if (lux.distanceTo(p) > 40) lux.teleportTo(p.getX() + 2, p.getY(), p.getZ() + 2);
                    lux.getNavigation().moveTo(p, 1.2);
                    
                }
            }
            case "suis" -> {
                lux.setOrderedToSit(false);
                lux.mode = Lux.Mode.NONE;
                
            }
            case "assis" -> {
                lux.setOrderedToSit(true);
                lux.getNavigation().stop();
                
            }
            case "film" -> film(p, lux);
            case "danse" -> {
                lux.danse = 160;
                int id = lux.getRandom().nextInt(4) == 0 ? 2 : lux.getRandom().nextInt(2);
                sync(lux, id);
                
            }
            case "saute" -> {
                if (lux.onGround()) lux.getJumpControl().jump();
                
            }
            case "defend" -> {
                lux.agressif = true;
                
            }
            case "paix" -> {
                lux.agressif = false;
                lux.setTarget(null);
                
            }
            case "partir" -> {
                p.serverLevel().sendParticles(ParticleTypes.PORTAL, lux.getX(), lux.getY() + 1, lux.getZ(), 40, 0.4, 0.8, 0.4, 0.2);
                
                lux.discard();
            }
            case "chaine", "pause", "musique" -> {
                // la télé est gérée par ton jeu ; LUX se tourne vers l'écran
                BlockPos s = screenNear(p);
                if (s != null) lux.getLookControl().setLookAt(s.getX() + 0.5, s.getY() + 0.5, s.getZ() + 0.5);
                
            }
            default -> say(p, "Je n'ai pas compris.");
        }
    }

    static void sync(Lux lux, int id) {
        var sync = new EmotePayloads.Sync(lux.getUUID(), id);
        for (ServerPlayer sp : PlayerLookup.tracking(lux)) ServerPlayNetworking.send(sp, sync);
    }

    /** LUX apparaît un peu plus loin et marche jusqu'à toi. */
    private static void invoque(ServerPlayer p) {
        ServerLevel lvl = p.serverLevel();
        BlockPos spawn = null;
        for (int i = 0; i < 12 && spawn == null; i++) {
            double a = lvl.random.nextDouble() * Math.PI * 2;
            int d = 16 + lvl.random.nextInt(8);
            BlockPos c = BlockPos.containing(p.getX() + Math.cos(a) * d, p.getY(), p.getZ() + Math.sin(a) * d);
            BlockPos top = lvl.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c);
            if (Math.abs(top.getY() - p.getBlockY()) < 12 && lvl.getBlockState(top.below()).isSolid()) spawn = top;
        }
        if (spawn == null) spawn = p.blockPosition().offset(3, 0, 3);
        Lux lux = NoxEcrans.LUX.create(lvl);
        if (lux == null) return;
        lux.moveTo(spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, lvl.random.nextFloat() * 360f, 0f);
        lux.finalizeSpawn(lvl, lvl.getCurrentDifficultyAt(spawn), MobSpawnType.EVENT, null);
        lux.invocateur = p.getUUID();
        lux.mode = Lux.Mode.VENIR;
        lvl.addFreshEntity(lux);
        say(p, "Coucou ! J'arrive chez toi, je suis à " + Math.round(Math.sqrt(spawn.distSqr(p.blockPosition()))) + " blocs.");
    }

    /** Écran ou télé le plus proche du joueur (bloc maître). */
    public static BlockPos screenNear(ServerPlayer p) {
        ServerLevel lvl = p.serverLevel();
        BlockPos c = p.blockPosition();
        BlockPos best = null;
        double bd = Double.MAX_VALUE;
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-14, -4, -14), c.offset(14, 6, 14))) {
            BlockState st = lvl.getBlockState(q);
            if (st.getBlock() instanceof ScreenBlock && st.hasProperty(ScreenBlock.FACING)) {
                double d = q.distSqr(c);
                if (d < bd) { bd = d; best = q.immutable(); }
            }
        }
        if (best == null) return null;
        return ScreenBlock.findMaster(lvl, best, lvl.getBlockState(best).getValue(ScreenBlock.FACING));
    }

    private static void film(ServerPlayer p, Lux lux) {
        BlockPos m = screenNear(p);
        if (m == null) {
            say(p, "Je ne trouve pas de télé près de toi.");
            return;
        }
        ServerLevel lvl = p.serverLevel();
        Direction f = lvl.getBlockState(m).getValue(ScreenBlock.FACING);
        BlockPos spot = m.relative(f, 4);
        for (int dy = 0; dy > -6 && !lvl.getBlockState(spot.below()).isSolid(); dy--) spot = spot.below();
        lux.setOrderedToSit(false);
        lux.mode = Lux.Mode.FILM;
        lux.cible = spot;
        lux.regard = m;
        lux.getNavigation().moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 1.1);
        
    }

    public static AABB zone(Lux l) {
        return l.getBoundingBox().inflate(6);
    }
}
