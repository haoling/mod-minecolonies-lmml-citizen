package com.github.haoling.lmmlcitizen.mixin;

import com.github.haoling.lmmlcitizen.client.LmmlCitizenRenderer;
import com.minecolonies.api.client.render.modeltype.CitizenModel;
import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import com.minecolonies.core.client.render.RenderBipedCitizen;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.sistr.littlemaidmodelloader.entity.compound.IHasMultiModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 住民の描画を LMML のレンダラーに差し替える。構成は Colonies Maid Citizen と同じ。 */
@Mixin(RenderBipedCitizen.class)
public abstract class RenderBipedCitizenMixin
        extends MobRenderer<AbstractEntityCitizen, CitizenModel<AbstractEntityCitizen>> {

    protected RenderBipedCitizenMixin(
            EntityRendererProvider.Context ctx,
            CitizenModel<AbstractEntityCitizen> model,
            float shadow) {
        super(ctx, model, shadow);
    }

    @Inject(
            method =
                    "render(Lcom/minecolonies/api/entity/citizen/AbstractEntityCitizen;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/renderer/entity/MobRenderer;render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"),
            cancellable = true)
    private void lmml$render(
            AbstractEntityCitizen citizen,
            float yaw,
            float partialTicks,
            PoseStack pose,
            MultiBufferSource buffer,
            int light,
            CallbackInfo ci) {
        if (citizen instanceof IHasMultiModel && LmmlCitizenRenderer.render(citizen, yaw, partialTicks, pose, buffer, light)) {
            ci.cancel();
        }
    }
}
