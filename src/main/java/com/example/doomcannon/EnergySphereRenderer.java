package com.example.doomcannon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class EnergySphereRenderer extends EntityRenderer<EnergySphereEntity> {
    private static final ResourceLocation TEX = new ResourceLocation(DoomCannonMod.MODID, "textures/item/doom_cannon_texture.png");

    public EnergySphereRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(EnergySphereEntity entity, float yaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        float scale = 0.65f + entity.getChargeRatio() * 1.15f;
        poseStack.scale(scale, scale, scale);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());

        VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucentEmissive(TEX));
        Matrix4f mat = poseStack.last().pose();
        Matrix3f norm = poseStack.last().normal();

        addVertex(vc, mat, norm, -0.5f, -0.5f, 0.5f, 1.0f);
        addVertex(vc, mat, norm,  0.5f, -0.5f, 1.0f, 1.0f);
        addVertex(vc, mat, norm,  0.5f,  0.5f, 1.0f, 0.5f);
        addVertex(vc, mat, norm, -0.5f,  0.5f, 0.5f, 0.5f);

        poseStack.popPose();
        super.render(entity, yaw, partialTicks, poseStack, buffer, 15728880);
    }

    private void addVertex(VertexConsumer vc, Matrix4f mat, Matrix3f norm, float x, float y, float u, float v) {
        vc.vertex(mat, x, y, 0.0f)
                .color(255, 190, 80, 245)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(15728880)
                .normal(norm, 0.0f, 1.0f, 0.0f)
                .endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(EnergySphereEntity entity) {
        return TEX;
    }
}
