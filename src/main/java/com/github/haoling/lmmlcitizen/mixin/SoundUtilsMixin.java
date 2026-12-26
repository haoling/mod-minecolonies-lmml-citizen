package com.github.haoling.lmmlcitizen.mixin;

import com.minecolonies.api.colony.ICivilianData;
import com.minecolonies.api.sounds.EventType;
import com.minecolonies.api.util.SoundUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.sistr.littlemaidmodelloader.entity.compound.SoundPlayable;
import net.sistr.littlemaidmodelloader.resource.util.LMSounds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * MineColonies の住民の鳴き声（一般、就寝、挨拶など）を、LMML のサウンドパックの声に置き換える。
 * 確率の判定は元の処理と同じ（chance は百分率）。
 */
@Mixin(value = SoundUtils.class)
public abstract class SoundUtilsMixin {
    @Inject(
            method =
                    "playSoundAtCitizenWith(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lcom/minecolonies/api/sounds/EventType;Lcom/minecolonies/api/colony/ICivilianData;DD)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false)
    private static void lmml$replaceVoice(
            Level level,
            BlockPos pos,
            EventType type,
            ICivilianData data,
            double chance,
            double volume,
            CallbackInfo ci) {
        if (data == null || type == null) {
            return;
        }
        var entity = data.getEntity();
        if (entity.isEmpty() || !(entity.get() instanceof SoundPlayable voice)) {
            return;
        }
        ci.cancel();
        if (chance > level.getRandom().nextDouble() * 100.0D) {
            voice.play(lmml$soundName(type, level));
        }
    }

    private static String lmml$soundName(EventType type, Level level) {
        return switch (type) {
            case OFF_TO_BED, FAREWELL -> LMSounds.GOOD_NIGHT;
            case GREETING -> LMSounds.LIVING_MORNING;
            case SATURATION_LOW, UNHAPPY, BAD_HOUSING, MISSING_EQUIPMENT, SICKNESS -> LMSounds.LIVING_WHINE;
            case BAD_WEATHER -> LMSounds.LIVING_RAIN;
            case SATURATION_HIGH -> LMSounds.GET_CAKE;
            case SUCCESS -> LMSounds.LAUGHTER;
            case DANGER -> LMSounds.SIGHTING;
            default -> level.isNight() ? LMSounds.LIVING_NIGHT : LMSounds.LIVING_DAYTIME;
        };
    }
}
