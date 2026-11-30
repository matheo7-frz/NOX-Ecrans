package com.math0235.noxecrans.client;

import com.math0235.noxecrans.EmotePayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Emotes NØX : danses animées comme dans Fortnite. */
public final class Emotes {
    private Emotes() { }

    public static final String[] NOMS = {"Danse", "Floss", "Dab", "Coucou", "Robot", "Applaudir", "Pleurer", "Hype"};
    private static final float[] DUREES = {0, 0, 3, 4, 0, 0, 0, 0}; // 0 = en boucle jusqu'à ce qu'on bouge

    private record Active(int id, float start) { }

    private static final Map<UUID, Active> ACTIVE = new HashMap<>();
    private static CameraType savedCamera = null;
    private static float clientTicks = 0;

    // ---------- Côté joueur ----------
    public static void play(int id) {
        ClientPlayNetworking.send(new EmotePayloads.Start(id));
    }

    public static void stop() {
        ClientPlayNetworking.send(new EmotePayloads.Start(-1));
    }

    public static boolean isEmoting(UUID id) {
        return ACTIVE.containsKey(id);
    }

    /** Reçu du serveur. */
    public static void receive(UUID player, int id) {
        Minecraft mc = Minecraft.getInstance();
        boolean me = mc.player != null && mc.player.getUUID().equals(player);
        if (id < 0 || id >= NOMS.length) {
            ACTIVE.remove(player);
            if (me && savedCamera != null) {
                mc.options.setCameraType(savedCamera);
                savedCamera = null;
            }
            return;
        }
        ACTIVE.put(player, new Active(id, clientTicks));
        if (me && savedCamera == null) {
            savedCamera = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
    }

    public static void tick(Minecraft mc) {
        clientTicks++;
        if (mc.player == null) {
            ACTIVE.clear();
            savedCamera = null;
            return;
        }
        Active a = ACTIVE.get(mc.player.getUUID());
        if (a == null) return;
        var in = mc.player.input;
        boolean moved = in.forwardImpulse != 0 || in.leftImpulse != 0 || in.jumping || in.shiftKeyDown;
        boolean over = DUREES[a.id()] > 0 && (clientTicks - a.start()) / 20f > DUREES[a.id()];
        if (moved || over) {
            receive(mc.player.getUUID(), -1); // arrêt immédiat chez moi
            stop();
        }
    }

    // ---------- Animation du personnage ----------
    public static void animate(PlayerModel<?> m, LivingEntity entity, float ageInTicks) {
        Active a = ACTIVE.get(entity.getUUID());
        if (a == null) return;
        float pt = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        float s = (clientTicks + pt - a.start()) / 20f;
        float in = Mth.clamp(s / 0.2f, 0f, 1f); // petite transition au début
        float w = s * Mth.TWO_PI;
        float offY = 0;

        // Bras et jambes partent d'une position neutre
        reset(m.rightArm); reset(m.leftArm); reset(m.rightLeg); reset(m.leftLeg); reset(m.body);
        m.head.zRot = 0;

        switch (a.id()) {
            case 0 -> { // Danse
                float p = Mth.sin(w * 2);
                m.rightArm.xRot = -1.2f + 0.6f * p;
                m.leftArm.xRot = -1.2f - 0.6f * p;
                m.rightArm.zRot = 0.2f;
                m.leftArm.zRot = -0.2f;
                m.rightLeg.xRot = 0.35f * p;
                m.leftLeg.xRot = -0.35f * p;
                m.head.xRot = 0.15f * Mth.sin(w * 4);
                offY = Math.abs(p) * 1.0f;
            }
            case 1 -> { // Floss
                float p = Mth.sin(w * 2);
                float c = Mth.cos(w * 2);
                m.rightArm.zRot = 0.7f * p;
                m.leftArm.zRot = 0.7f * p;
                m.rightArm.xRot = 0.35f * c;
                m.leftArm.xRot = -0.35f * c;
                m.body.yRot = -0.25f * p;
                m.rightLeg.zRot = -0.12f * p;
                m.leftLeg.zRot = -0.12f * p;
            }
            case 2 -> { // Dab
                m.head.xRot = 0.6f;
                m.head.yRot = -0.5f;
                m.rightArm.xRot = -1.7f;
                m.rightArm.yRot = -0.9f;
                m.leftArm.xRot = -2.0f;
                m.leftArm.zRot = -0.9f;
            }
            case 3 -> { // Coucou
                m.rightArm.xRot = -2.8f;
                m.rightArm.zRot = 0.3f + 0.45f * Mth.sin(w * 2.5f);
                m.head.zRot = 0.1f * Mth.sin(w);
            }
            case 4 -> { // Robot (mouvements saccadés)
                int q = (int) (s * 4) % 4;
                m.rightArm.xRot = -1.57f;
                m.leftArm.xRot = -1.57f;
                m.rightArm.yRot = (q == 0 || q == 1) ? 0.5f : -0.2f;
                m.leftArm.yRot = (q == 1 || q == 2) ? -0.5f : 0.2f;
                m.head.yRot = (q % 2 == 0) ? 0.5f : -0.5f;
                m.body.yRot = (q % 2 == 0) ? 0.15f : -0.15f;
            }
            case 5 -> { // Applaudir
                float c = 0.5f + 0.5f * Mth.sin(w * 3);
                m.rightArm.xRot = -1.3f;
                m.leftArm.xRot = -1.3f;
                m.rightArm.yRot = -(0.15f + 0.35f * c);
                m.leftArm.yRot = 0.15f + 0.35f * c;
                m.head.xRot = 0.1f * Mth.sin(w * 3);
            }
            case 6 -> { // Pleurer
                m.head.xRot = 0.55f;
                m.head.zRot = 0.06f * Mth.sin(s * 30);
                m.rightArm.xRot = -2.2f;
                m.rightArm.yRot = -0.5f;
                m.leftArm.xRot = -2.2f;
                m.leftArm.yRot = 0.5f;
                offY = 0.3f * Math.abs(Mth.sin(s * 15));
            }
            case 7 -> { // Hype (sauts, bras en l'air)
                float p = Mth.sin(w * 1.5f);
                m.rightArm.xRot = -2.8f + 0.4f * p;
                m.leftArm.xRot = -2.8f - 0.4f * p;
                m.rightArm.zRot = 0.35f;
                m.leftArm.zRot = -0.35f;
                offY = -2.5f * Math.abs(Mth.sin(w * 0.75f));
            }
            default -> { }
        }

        // Transition douce
        scale(m.rightArm, in); scale(m.leftArm, in); scale(m.rightLeg, in); scale(m.leftLeg, in); scale(m.body, in);

        if (offY != 0) {
            m.head.y += offY; m.body.y += offY; m.rightArm.y += offY; m.leftArm.y += offY;
            m.rightLeg.y += offY; m.leftLeg.y += offY;
        }
        m.hat.copyFrom(m.head);
        m.jacket.copyFrom(m.body);
        m.rightSleeve.copyFrom(m.rightArm);
        m.leftSleeve.copyFrom(m.leftArm);
        m.rightPants.copyFrom(m.rightLeg);
        m.leftPants.copyFrom(m.leftLeg);
    }

    private static void reset(ModelPart p) {
        p.xRot = 0;
        p.yRot = 0;
        p.zRot = 0;
    }

    private static void scale(ModelPart p, float f) {
        p.xRot *= f;
        p.yRot *= f;
        p.zRot *= f;
    }
}
