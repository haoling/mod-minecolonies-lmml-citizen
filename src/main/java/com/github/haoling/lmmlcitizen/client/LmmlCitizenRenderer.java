package com.github.haoling.lmmlcitizen.client;

import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.sistr.littlemaidmodelloader.client.renderer.MultiModelRenderer;
import net.sistr.littlemaidmodelloader.entity.compound.IHasMultiModel;

/** LMML の {@link MultiModelRenderer} を住民用に1つだけ持つ。 */
public final class LmmlCitizenRenderer {
    private static MultiModelRenderer<?> renderer;

    private LmmlCitizenRenderer() {}

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static boolean render(
            AbstractEntityCitizen citizen,
            float yaw,
            float partialTicks,
            PoseStack pose,
            MultiBufferSource buffer,
            int light) {
        if (renderer == null) {
            var mc = Minecraft.getInstance();
            var ctx =
                    new EntityRendererProvider.Context(
                            mc.getEntityRenderDispatcher(),
                            mc.getItemRenderer(),
                            mc.getBlockRenderer(),
                            mc.gameRenderer.itemInHandRenderer,
                            mc.getResourceManager(),
                            mc.getEntityModels(),
                            mc.font);
            renderer = new MultiModelRenderer(ctx);
        }
        ((MultiModelRenderer) renderer).render(citizen, yaw, partialTicks, pose, buffer, light);
        return true;
    }

    /** 型の整合を取るためのダミー（IHasMultiModel と LivingEntity の両方を満たす住民だけ描画する）。 */
    @SuppressWarnings("unused")
    private static boolean supports(AbstractEntityCitizen citizen) {
        return citizen instanceof IHasMultiModel;
    }
}
