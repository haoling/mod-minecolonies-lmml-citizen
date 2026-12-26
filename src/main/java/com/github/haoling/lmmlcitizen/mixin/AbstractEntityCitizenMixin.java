package com.github.haoling.lmmlcitizen.mixin;

import com.github.haoling.lmmlcitizen.ICitizenLmml;
import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 同期データ ID は、AbstractEntityCitizen を継承したクラスより先に決まっている必要がある。
 * ICitizenLmml の static 初期化を、このクラスの static 初期化の最後に済ませておく。
 */
@Mixin(value = AbstractEntityCitizen.class)
public abstract class AbstractEntityCitizenMixin {
    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void lmml$registerSyncedData(CallbackInfo ci) {
        // 参照するだけで ICitizenLmml が初期化され、defineId が呼ばれる。
        Object ignored = ICitizenLmml.LMML_TEXTURE;
        ignored = ICitizenLmml.LMML_COLOR;
    }
}
