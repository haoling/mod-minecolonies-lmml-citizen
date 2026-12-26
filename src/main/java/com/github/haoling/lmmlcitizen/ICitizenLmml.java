package com.github.haoling.lmmlcitizen;

import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;

/** 住民に持たせる LMML 用の同期データの定義。 */
public interface ICitizenLmml {
    /** テクスチャ名。空文字は「まだ決めていない」で、初回に LMML の既定を選ぶ。 */
    EntityDataAccessor<String> LMML_TEXTURE =
            net.minecraft.network.syncher.SynchedEntityData.defineId(
                    AbstractEntityCitizen.class, EntityDataSerializers.STRING);

    /** テクスチャの色番号（LMML の TextureColors の index）。 */
    EntityDataAccessor<Integer> LMML_COLOR =
            net.minecraft.network.syncher.SynchedEntityData.defineId(
                    AbstractEntityCitizen.class, EntityDataSerializers.INT);

    String TAG_TEXTURE = "LmmlTexture";
    String TAG_COLOR = "LmmlColor";
}
