package com.math0235.noxecrans.client;

import com.math0235.noxecrans.NoxEcrans;
import com.math0235.noxecrans.creature.Lux;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** LUX avec ton skin (modèle de joueur classique). */
public class LuxRenderer extends HumanoidMobRenderer<Lux, PlayerModel<Lux>> {
    private static final ResourceLocation SKIN = NoxEcrans.id("textures/entity/lux.png");

    public LuxRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(Lux e) {
        return SKIN;
    }
}
