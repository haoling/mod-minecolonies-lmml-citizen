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
        implements IHasMultiModel, ICitizenLmml {

    @Unique private MultiModelCompound lmml$compound;

    /** サーバーで決まっていないときに、クライアントが UUID から決めたテクスチャ名。 */
    @Unique private String lmml$pickedTexture;

    protected EntityCitizenMixin(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Inject(
            method =
                    "defineSynchedData(Lnet/minecraft/network/syncher/SynchedEntityData$Builder;)V",
            at = @At("TAIL"))
    private void lmml$defineSynchedData(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(LMML_TEXTURE, "");
        builder.define(LMML_COLOR, TextureColors.BROWN.getIndex());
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
        }
        String wanted = entityData.get(LMML_TEXTURE);
        if (wanted.isEmpty()) {
            wanted = lmml$pickTexture();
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
     * 読み込み済みのメイドテクスチャから、住民の UUID で1つ選ぶ。同じ UUID なら、同じテクスチャパックを入れた
     * クライアントどうしで同じ結果になる（名前順に並べてから選ぶ）。
     */
    @Unique
    private String lmml$pickTexture() {
        if (lmml$pickedTexture == null) {
            List<TextureHolder> candidates =
                    LMTextureManager.INSTANCE.getAllTextures().stream()
                            .filter(h -> h.hasSkinTexture(false))
                            .sorted(Comparator.comparing(TextureHolder::getTextureName))
                            .toList();
            if (candidates.isEmpty()) {
                return "";
            }
            int index = Math.floorMod(this.getUUID().hashCode(), candidates.size());
            lmml$pickedTexture = candidates.get(index).getTextureName();
        }
        return lmml$pickedTexture;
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
