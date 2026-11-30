package com.math0235.noxecrans.client;

import com.math0235.noxecrans.creature.NoxAnimated;
import net.minecraft.world.entity.LivingEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Dessine une créature NØX avec son vrai modèle 3D animé. */
public class CreatureRenderer<T extends LivingEntity> extends EntityRenderer<T> {
    private final String model;

    public CreatureRenderer(EntityRendererProvider.Context ctx, String model, float shadow) {
        super(ctx);
        this.model = model;
        this.shadowRadius = shadow;
    }

    @Override
    public void render(T e, float yaw, float pt, PoseStack ps, MultiBufferSource buffers, int light) {
        NxmModel m = NxmModel.get(model);
        if (m != null) {
            ps.pushPose();
            float body = Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot);
            ps.mulPose(Axis.YP.rotationDegrees(-body));
            if (e.deathTime > 0) {
                float d = Math.min(1f, (e.deathTime + pt - 1f) / 20f * 1.6f);
                ps.mulPose(Axis.ZP.rotationDegrees(Mth.sqrt(d) * 90f));
            }
            if (e.isBaby()) ps.scale(0.5f, 0.5f, 0.5f);
            int overlay = OverlayTexture.pack(0, e.hurtTime > 0 || e.deathTime > 0 ? 3 : 10);
            m.render(ps, buffers, light, overlay, e instanceof NoxAnimated a ? a.animation(pt) : "idle", (e.tickCount + pt) / 20f);
            ps.popPose();
        }
        super.render(e, yaw, pt, ps, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(T e) {
        NxmModel m = NxmModel.get(model);
        return m != null ? m.firstTexture() : com.math0235.noxecrans.NoxEcrans.id("textures/entity/jaguar_0.png");
    }
}
