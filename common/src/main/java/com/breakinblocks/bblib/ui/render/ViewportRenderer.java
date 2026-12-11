package com.breakinblocks.bblib.ui.render;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.joml.Quaternionf;

public class ViewportRenderer extends PictureInPictureRenderer<ViewportRenderState> {
    @Override
    public Class<ViewportRenderState> getRenderStateClass() {
        return ViewportRenderState.class;
    }

    @Override
    protected void renderToTexture(ViewportRenderState state, PoseStack poseStack, SubmitNodeCollector collector) {
        Minecraft.getInstance().gameRenderer.lighting()
                .setupFor(state.entityLighting() ? Lighting.Entry.ENTITY_IN_UI : Lighting.Entry.ITEMS_3D);
        poseStack.mulPose(new Quaternionf().rotateZ((float) Math.PI));
        poseStack.mulPose(new Quaternionf().rotationXYZ(
                (float) Math.toRadians(state.pitch()),
                (float) Math.toRadians(state.yaw()),
                0f));
        poseStack.translate(-state.centerX(), -state.centerY(), -state.centerZ());
        state.renderer().render(poseStack, collector, state.partialTick());
    }

    @Override
    protected float getTranslateY(int height, int guiScale) {
        return height / 2.0F;
    }

    @Override
    protected String getTextureLabel() {
        return "bblib viewport";
    }
}
