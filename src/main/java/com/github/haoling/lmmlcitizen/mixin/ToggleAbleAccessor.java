package com.github.haoling.lmmlcitizen.mixin;

import com.minecolonies.core.entity.ai.minimal.EntityAIInteractToggleAble;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** 住民がドアやゲートを通るための AI の、private な「開けたものを全部閉じる」処理を呼べるようにする。 */
@Mixin(value = EntityAIInteractToggleAble.class, remap = false)
public interface ToggleAbleAccessor {
    @Invoker("resetAll")
    void lmml$resetAll();
}
