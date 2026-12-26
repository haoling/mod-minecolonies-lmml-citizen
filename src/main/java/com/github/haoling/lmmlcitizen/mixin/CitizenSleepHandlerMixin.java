package com.github.haoling.lmmlcitizen.mixin;

import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import com.minecolonies.core.entity.ai.minimal.EntityAIInteractToggleAble;
import com.minecolonies.core.entity.citizen.citizenhandlers.CitizenSleepHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 住民が寝る直前に、自分が開けたドアを閉める。
 *
 * <p>元の処理では、ドアは「経路を歩き終えたとき」に、移動の AI が閉める。ところが、ベッドに着くと、先に
 * 「寝る」状態になり、移動の AI が動かなくなるので、通ってきたドアが開いたままになる。
 */
@Mixin(value = CitizenSleepHandler.class, remap = false)
public abstract class CitizenSleepHandlerMixin {
    @Shadow @Final private AbstractEntityCitizen citizen;

    @Inject(method = "trySleep", at = @At("RETURN"))
    private void lmml$closeDoorsBeforeSleep(BlockPos bed, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() || citizen.level().isClientSide()) {
            return;
        }
        for (WrappedGoal wrapped : citizen.goalSelector.getAvailableGoals()) {
            if (wrapped.getGoal() instanceof EntityAIInteractToggleAble toggle) {
                ((ToggleAbleAccessor) toggle).lmml$resetAll();
            }
        }
    }
}
