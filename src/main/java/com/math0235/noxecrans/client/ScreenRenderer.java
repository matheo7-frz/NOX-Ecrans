package com.math0235.noxecrans.client;

import com.math0235.noxecrans.ScreenBlock;
import com.math0235.noxecrans.ScreenBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Dessine la page web (vidéo, musique, site) sur toute la surface du grand écran. */
public class ScreenRenderer implements BlockEntityRenderer<ScreenBlockEntity> {

    public ScreenRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(ScreenBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        Level level = be.getLevel();
        if (level == null) return;
        BlockState state = level.getBlockState(be.getBlockPos());
        if (!(state.getBlock() instanceof ScreenBlock) || be.isRemoved()) return;

        Direction facing = state.getValue(ScreenBlock.FACING);
        BlockPos pos = be.getBlockPos();
        if (!ScreenBlock.isMaster(level, pos, facing)) return;
        if (be.getUrl().isEmpty()) return;

        int[] size = ScreenBlock.size(level, pos, facing);
        int w = size[0];
        int h = size[1];

        // Résolution du navigateur selon la taille de l'écran
        int pw = Math.min(1920, Math.max(640, w * 480));
        int ph = Math.max(1, Math.round(pw * (float) h / w));
        if (ph > 1920) {
            ph = 1920;
            pw = Math.max(1, Math.round(1920f * w / h));
        }

        BrowserManager.Entry entry = BrowserManager.ensure(pos, be.getUrl(), pw, ph);
        if (entry == null) return;

        Vector3f n = new Vector3f(facing.getStepX(), 0, facing.getStepZ());
        Direction r = ScreenBlock.right(facing);
        Vector3f rv = new Vector3f(r.getStepX(), 0, r.getStepZ());

        // Coin en bas à gauche, juste devant la face avant du bloc maître
        Vector3f bl = new Vector3f(0.5f, 0.5f, 0.5f)
                .add(new Vector3f(n).mul(0.502f))
                .sub(new Vector3f(rv).mul(0.5f))
                .sub(0f, 0.5f, 0f);
        Vector3f br = new Vector3f(bl).add(new Vector3f(rv).mul(w));
        Vector3f tr = new Vector3f(br).add(0f, h, 0f);
        Vector3f tl = new Vector3f(bl).add(0f, h, 0f);

        entry.sizeW = w;
        entry.sizeH = h;
        Vector3f c = new Vector3f(bl).add(new Vector3f(rv).mul(w * 0.5f)).add(0f, h * 0.5f, 0f);
        entry.center = new net.minecraft.world.phys.Vec3(pos.getX() + c.x, pos.getY() + c.y, pos.getZ() + c.z);

        Matrix4f m = poseStack.last().pose();
        VertexConsumer vc = buffers.getBuffer(RenderType.text(entry.texture));
        int light = LightTexture.FULL_BRIGHT;
        vertex(vc, m, bl, 0f, 1f, light);
        vertex(vc, m, br, 1f, 1f, light);
        vertex(vc, m, tr, 1f, 0f, light);
        vertex(vc, m, tl, 0f, 0f, light);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Vector3f p, float u, float v, int light) {
        vc.addVertex(m, p.x, p.y, p.z).setColor(255, 255, 255, 255).setUv(u, v).setLight(light);
    }

    @Override
    public boolean shouldRenderOffScreen(ScreenBlockEntity be) {
        return true; // le grand écran dépasse du bloc maître
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
