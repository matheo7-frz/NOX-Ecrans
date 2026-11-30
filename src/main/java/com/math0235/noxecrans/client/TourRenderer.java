package com.math0235.noxecrans.client;

import com.math0235.noxecrans.FurnitureBlock;
import com.math0235.noxecrans.creature.TourBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;

/** La tour gamer en vrai 3D. */
public class TourRenderer implements BlockEntityRenderer<TourBlockEntity> {
    public TourRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public void render(TourBlockEntity be, float pt, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
        NxmModel m = NxmModel.get("pc_gamer");
        if (m == null) return;
        var st = be.getBlockState();
        Direction f = st.hasProperty(FurnitureBlock.FACING) ? st.getValue(FurnitureBlock.FACING) : Direction.SOUTH;
        ps.pushPose();
        ps.translate(0.5, 0.0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(-f.toYRot()));
        ps.scale(0.85f, 0.85f, 0.85f);
        m.render(ps, buffers, light, OverlayTexture.NO_OVERLAY, "idle", 0f);
        ps.popPose();
    }
}
