package com.github.haoling.lmmlcitizen.mixin;

import com.github.haoling.lmmlcitizen.ICitizenLmml;
import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import com.minecolonies.core.entity.citizen.EntityCitizen;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.sistr.littlemaidmodelloader.entity.compound.IHasMultiModel;
import net.sistr.littlemaidmodelloader.entity.compound.MultiModelCompound;
import net.sistr.littlemaidmodelloader.entity.compound.SoundPlayable;
import net.sistr.littlemaidmodelloader.entity.compound.SoundPlayableCompound;
import net.sistr.littlemaidmodelloader.network.LMSoundPacket;
import net.sistr.littlemaidmodelloader.resource.holder.ConfigHolder;
import net.sistr.littlemaidmodelloader.resource.manager.LMConfigManager;
import net.sistr.littlemaidmodelloader.resource.util.LMSounds;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.sistr.littlemaidmodelloader.maidmodel.IModelCaps;
import net.sistr.littlemaidmodelloader.multimodel.IMultiModel;
import net.sistr.littlemaidmodelloader.resource.holder.TextureHolder;
import net.sistr.littlemaidmodelloader.resource.manager.LMTextureManager;
import net.sistr.littlemaidmodelloader.resource.util.TextureColors;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 住民に {@link IHasMultiModel} を実装し、モデルの管理を {@link MultiModelCompound} に任せる。
 *
 * <p>未検証: LMML の jar は NeoForge 実行時の名前（Mojang 名）になっている想定で書いている。
 */
@Mixin(EntityCitizen.class)
public abstract class EntityCitizenMixin extends AbstractEntityCitizen
        implements IHasMultiModel, SoundPlayable, ICitizenLmml {

    @Unique private MultiModelCompound lmml$compound;

    /** クライアントだけで使う。サーバーは声を決めず、パケットでクライアントに鳴らさせる。 */
    @Unique private SoundPlayableCompound lmml$sound;

    /** サーバーで決まっていないときに、クライアントが UUID から決めたテクスチャ名。 */
    @Unique private String lmml$pickedTexture;
    @Unique private boolean lmml$pickedWithIds;

    @Unique private TextureColors lmml$pickedColor = TextureColors.BROWN;

    protected EntityCitizenMixin(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Inject(method = "addAdditionalSaveData(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("TAIL"))
    private void lmml$save(CompoundTag tag, CallbackInfo ci) {
        tag.putString(TAG_TEXTURE, entityData.get(LMML_TEXTURE));
        tag.putInt(TAG_COLOR, entityData.get(LMML_COLOR));
    }

    @Inject(method = "readAdditionalSaveData(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("TAIL"))
    private void lmml$load(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains(TAG_TEXTURE)) {
            entityData.set(LMML_TEXTURE, tag.getString(TAG_TEXTURE));
        }
        if (tag.contains(TAG_COLOR)) {
            entityData.set(LMML_COLOR, tag.getInt(TAG_COLOR));
        }
    }

    /** 描画側から呼ぶ。テクスチャが未決定なら LMML の既定を使う。 */
    @Unique
    private MultiModelCompound lmml$compound() {
        if (lmml$compound == null) {
            TextureHolder fallback =
                    LMTextureManager.INSTANCE
                            .getTexture("default")
                            .orElseThrow(() -> new IllegalStateException("LMML の default モデルが無い"));
            lmml$compound = new MultiModelCompound((net.minecraft.world.entity.LivingEntity) (Object) this, fallback, fallback);
            // 色違いのテクスチャは「契約用」の側にある（野生用は茶色だけ）。
            lmml$compound.setContractMM(true);
        }
        String wanted = entityData.get(LMML_TEXTURE);
        boolean picked = wanted.isEmpty();
        if (picked) {
            wanted = lmml$pickTexture();
            if (lmml$compound.getColorMM() != lmml$pickedColor) {
                lmml$compound.setColorMM(lmml$pickedColor);
            }
        }
        if (!wanted.isEmpty()
                && !wanted.equalsIgnoreCase(
                        lmml$compound.getTextureHolder(Layer.SKIN, Part.HEAD).getTextureName())) {
            LMTextureManager.INSTANCE
                    .getTexture(wanted)
                    .ifPresent(h -> lmml$compound.setTextureHolder(h, Layer.SKIN, Part.HEAD));
        }
        return lmml$compound;
    }

    /**
     * 読み込み済みの（テクスチャ名, 色）の組から、住民の UUID で1つ選ぶ。標準テクスチャは名前が1つで色違いだけなので、
     * 名前だけでなく色も選ぶ。名前順、色順に並べてから選ぶので、同じパックなら同じ結果になる。
     */
    @Unique
    private void lmml$pick() {
        // 番号がまだ同期されていないうちに UUID で選んだ場合は、番号が届いたら、選び直す。
        if (lmml$pickedTexture != null && (lmml$pickedWithIds || !lmml$hasIds())) {
            return;
        }
        lmml$pickedWithIds = lmml$hasIds();
        List<Object[]> pairs = new java.util.ArrayList<>();
        // 住民の当たり判定と合うように、既定のテクスチャと同じモデルのものだけから選ぶ（大きさの違うモデルを避ける）。
        String baseModel =
                LMTextureManager.INSTANCE
                        .getTexture("default")
                        .map(TextureHolder::getModelName)
                        .orElse("");
        LMTextureManager.INSTANCE.getAllTextures().stream()
                .filter(h -> baseModel.isEmpty() || baseModel.equalsIgnoreCase(h.getModelName()))
                .sorted(Comparator.comparing(TextureHolder::getTextureName))
                .forEach(
                        h -> {
                            for (TextureColors c : TextureColors.values()) {
                                if (h.getTexture(c, true, false).isPresent()
                                        || h.getTexture(c, true, true).isPresent()) {
                                    pairs.add(new Object[] {h.getTextureName(), c});
                                }
                            }
                        });
        if (pairs.isEmpty()) {
            lmml$pickedTexture = "";
            lmml$pickedColor = TextureColors.BROWN;
            return;
        }
        Object[] pair =
                com.github.haoling.lmmlcitizen.HrwPicker.pick(
                        "texture", lmml$residentId(), pairs, p -> p[0] + "|" + p[1]);
        lmml$pickedTexture = (String) pair[0];
        lmml$pickedColor = (TextureColors) pair[1];
        org.apache.logging.log4j.LogManager.getLogger("lmmlcitizen")
                .info(
                        "住民 {} のテクスチャ: {} / {} （候補 {} 通り、基準モデル {}）",
                        this.getUUID(),
                        lmml$pickedTexture,
                        lmml$pickedColor,
                        pairs.size(),
                        baseModel);
    }

    /**
     * 住民の変わらない ID。コロニーの番号と住民の番号（同期データ）の組を使い、まだ同期されていなければ
     * エンティティの UUID にする（住民が作り直されても、前者なら変わらない）。
     */
    @Unique
    private boolean lmml$hasIds() {
        return entityData.get(AbstractEntityCitizen.DATA_COLONY_ID) != 0
                && entityData.get(AbstractEntityCitizen.DATA_CITIZEN_ID) != 0;
    }

    @Unique
    private String lmml$residentId() {
        if (lmml$hasIds()) {
            return entityData.get(AbstractEntityCitizen.DATA_COLONY_ID)
                    + ":"
                    + entityData.get(AbstractEntityCitizen.DATA_CITIZEN_ID);
        }
        return this.getUUID().toString();
    }

    @Unique
    private String lmml$pickTexture() {
        lmml$pick();
        return lmml$pickedTexture;
    }

    @Unique
    private SoundPlayableCompound lmml$soundPlayer() {
        if (lmml$sound == null) {
            lmml$sound =
                    new SoundPlayableCompound(
                            (Entity) (Object) this,
                            () ->
                                    lmml$compound()
                                            .getTextureHolder(Layer.SKIN, Part.HEAD)
                                            .getTextureName());
            lmml$chooseVoice();
        }
        return lmml$sound;
    }

    /**
     * テクスチャに合う声のデータが無いとき、LMML は、ランダムに1つ選ぶ（標準の「ガスト声」が当たることがある）。
     * 代わりに、住民の UUID から、ガスト声以外の声のデータを決めて固定する。無ければ LMML の既定のまま。
     */
    @Unique
    private void lmml$chooseVoice() {
        String texture =
                lmml$compound().getTextureHolder(Layer.SKIN, Part.HEAD).getTextureName();
        LMConfigManager manager = LMConfigManager.INSTANCE;
        if (manager.getTextureSoundConfig(texture).isPresent()) {
            org.apache.logging.log4j.LogManager.getLogger("lmmlcitizen")
                    .info("voice: texture-config uuid={} texture={}", this.getUUID(), texture);
            return;
        }
        List<ConfigHolder> candidates =
                manager.getAllConfig().stream()
                        .filter(c -> c != LMConfigManager.EMPTY_CONFIG)
                        .filter(c -> !c.getPackName().equalsIgnoreCase("DefaultGhast"))
                        .toList();
        if (!candidates.isEmpty()) {
            ConfigHolder chosen =
                    com.github.haoling.lmmlcitizen.HrwPicker.pick(
                            "voice",
                            lmml$residentId(),
                            candidates,
                            c -> c.getPackName() + "|" + c.getName());
            lmml$sound.setConfigHolder(chosen);
            org.apache.logging.log4j.LogManager.getLogger("lmmlcitizen")
                    .info(
                            "voice: chosen uuid={} texture={} config={}",
                            this.getUUID(),
                            texture,
                            chosen.getName());
        }
    }

    @Override
    public void play(String soundName) {
        if (this.level().isClientSide()) {
            lmml$soundPlayer().play(soundName);
        } else {
            LMSoundPacket.sendS2CPacket((Entity) (Object) this, soundName);
        }
    }

    @Override
    public void setConfigHolder(ConfigHolder configHolder) {
        if (this.level().isClientSide()) {
            lmml$soundPlayer().setConfigHolder(configHolder);
        }
    }

    @Override
    public ConfigHolder getConfigHolder() {
        return this.level().isClientSide() ? lmml$soundPlayer().getConfigHolder() : null;
    }

    /** ダメージを受けたときの声。 */
    @Inject(
            method = "hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z",
            at = @At("RETURN"))
    private void lmml$hurtVoice(
            DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && !this.level().isClientSide()) {
            play(LMSounds.HURT);
        }
    }

    /** 死んだときの声。 */
    @Inject(method = "die(Lnet/minecraft/world/damagesource/DamageSource;)V", at = @At("HEAD"))
    private void lmml$deathVoice(DamageSource source, CallbackInfo ci) {
        if (!this.level().isClientSide()) {
            play(LMSounds.DEATH);
        }
    }

    @Override
    public boolean isAllowChangeTexture(
            Entity changer, TextureHolder textureHolder, Layer layer, Part part) {
        return true;
    }

    @Override
    public void setTextureHolder(TextureHolder textureHolder, Layer layer, Part part) {
        if (layer == Layer.SKIN) {
            entityData.set(LMML_TEXTURE, textureHolder.getTextureName());
        }
        lmml$compound().setTextureHolder(textureHolder, layer, part);
    }

    @Override
    public TextureHolder getTextureHolder(Layer layer, Part part) {
        return lmml$compound().getTextureHolder(layer, part);
    }

    @Override
    public void setColorMM(TextureColors color) {
        entityData.set(LMML_COLOR, color.getIndex());
        lmml$compound().setColorMM(color);
    }

    @Override
    public TextureColors getColorMM() {
        if (entityData.get(LMML_TEXTURE).isEmpty()) {
            lmml$pick();
            return lmml$pickedColor;
        }
        return TextureColors.getColor((byte) (int) entityData.get(LMML_COLOR));
    }

    @Override
    public void setContractMM(boolean isContract) {
        lmml$compound().setContractMM(isContract);
    }

    @Override
    public boolean isContractMM() {
        return lmml$compound().isContractMM();
    }

    @Override
    public Optional<IMultiModel> getModel(Layer layer, Part part) {
        return lmml$compound().getModel(layer, part);
    }

    @Override
    public Optional<ResourceLocation> getTexture(Layer layer, Part part, boolean isLight) {
        return lmml$compound().getTexture(layer, part, isLight);
    }

    @Override
    public IModelCaps getCaps() {
        return lmml$compound().getCaps();
    }

    @Override
    public boolean isArmorVisible(Part part) {
        return lmml$compound().isArmorVisible(part);
    }

    @Override
    public boolean isArmorGlint(Part part) {
        return lmml$compound().isArmorGlint(part);
    }
}
