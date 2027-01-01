package cam72cam.mod.mixin.fix.entity_data_migration;

import cam72cam.mod.platform.Nbt;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.mojang.datafixers.DataFixer;
import com.mojang.serialization.Codec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.storage./*? if >=1.21.11 {*//*SimpleRegionStorage*//*?} else {*/ChunkStorage/*?}*/;
import net.minecraft.world.level.storage.DimensionDataStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Fix mojang's DataFixer which deletes our custom entity data in saves updated from 1.16- to 1.18+
 * <p>
 * Though we could solve that by letting players update to 1.17 first then 1.18 we'd better handle here
 */
@Mixin(/*? if >=1.21.11 {*//*SimpleRegionStorage*//*?} else {*/ChunkStorage/*?}*/.class)
public class MixinChunkStorage {
    //? if >=1.21.11 {
    /*private static final String UPGRADE = "upgradeChunkTag(Lnet/minecraft/nbt/CompoundTag;ILnet/minecraft/nbt/CompoundTag;" /^? if >=26.1 {^//^+ "I" ^//^?}^/+ ")Lnet/minecraft/nbt/CompoundTag;";

    @Inject(method = UPGRADE, at = @At("HEAD"))
    public void captureEntitiesTag(CompoundTag p_188291_, int version, CompoundTag context, /^? if >=26.1 {^//^int target, ^//^?}^/CallbackInfoReturnable<CompoundTag> cir, @Share("tag") LocalRef<ListTag> tag) {
    *///?} else {
    @Inject(method = "upgradeChunkTag", at = @At("HEAD"))
    public void captureEntitiesTag(ResourceKey<Level> p_188289_, Supplier<DimensionDataStorage> p_188290_, CompoundTag p_188291_, Optional<ResourceKey<Codec<? extends ChunkGenerator>>> p_188292_,
                                   CallbackInfoReturnable<CompoundTag> cir, @Share("tag") LocalRef<ListTag> tag) {
    //?}
        if(p_188291_.contains("Level")
           && Nbt.getCompound(p_188291_, "Level").contains("Entities")) {
            tag.set(Nbt.getList(Nbt.getCompound(p_188291_, "Level"), "Entities", CompoundTag.TAG_COMPOUND));
        }
    }

    //? if >=26.1 {
    /*@Redirect(method = UPGRADE, at = @At(value = "INVOKE", target = "Lnet/minecraft/util/datafix/DataFixTypes;update(Lcom/mojang/datafixers/DataFixer;Lnet/minecraft/nbt/CompoundTag;II)Lnet/minecraft/nbt/CompoundTag;"))
    public CompoundTag reInject(DataFixTypes instance, DataFixer fixer, CompoundTag chunk, int version, int target, @Share("tag") LocalRef<ListTag> tag) {
        CompoundTag compoundTag = instance.update(fixer, chunk, version, target);
    *///?} else if >=1.19.4 {
    @Redirect(method = /*? if >=1.21.11 {*//*UPGRADE*//*?} else {*/"upgradeChunkTag"/*?}*/, at = @At(value = "INVOKE", target = "Lnet/minecraft/util/datafix/DataFixTypes;updateToCurrentVersion(Lcom/mojang/datafixers/DataFixer;Lnet/minecraft/nbt/CompoundTag;I)Lnet/minecraft/nbt/CompoundTag;"))
    public CompoundTag reInject(DataFixTypes instance, DataFixer p_265583_, CompoundTag p_265401_, int p_265111_, @Share("tag") LocalRef<ListTag> tag) {
        CompoundTag compoundTag = instance.updateToCurrentVersion(p_265583_, p_265401_, p_265111_);
    //?} else {
    /*@Redirect(method = "upgradeChunkTag", at = @At(value = "INVOKE", target = "Lnet/minecraft/nbt/NbtUtils;update(Lcom/mojang/datafixers/DataFixer;Lnet/minecraft/util/datafix/DataFixTypes;Lnet/minecraft/nbt/CompoundTag;I)Lnet/minecraft/nbt/CompoundTag;"))
    public CompoundTag reInject(DataFixer fixer, DataFixTypes type, CompoundTag chunk, int version, @Share("tag") LocalRef<ListTag> tag) {
        CompoundTag compoundTag = net.minecraft.nbt.NbtUtils.update(fixer, type, chunk, version);
    *///?}
        if (tag.get() != null) {
            compoundTag.put("entities", tag.get());
        }
        return compoundTag;
    }
}
