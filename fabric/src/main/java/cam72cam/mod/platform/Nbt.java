package cam72cam.mod.platform;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
//? if >=1.21.11 {
/*import com.mojang.serialization.MapCodec;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
*///?}
import net.minecraft.world.item.ItemStack;

import java.util.Set;
import java.util.UUID;

/** Reads tags, everything that is missing or of another type is 0 or empty as in all versions before 1.21.5 */
public final class Nbt {
    private Nbt() {
    }

    public static Set<String> keys(CompoundTag tag) {
        return tag./*? if >=1.21.11 {*//*keySet*//*?} else {*/getAllKeys/*?}*/();
    }

    public static boolean isType(CompoundTag tag, String key, int type) {
        Tag value = tag.get(key);
        return value != null && value.getId() == type;
    }

    public static boolean getBoolean(CompoundTag tag, String key) {
        return tag./*? if >=1.21.11 {*//*getBooleanOr(key, false)*//*?} else {*/getBoolean(key)/*?}*/;
    }

    public static byte getByte(CompoundTag tag, String key) {
        return tag./*? if >=1.21.11 {*//*getByteOr(key, (byte) 0)*//*?} else {*/getByte(key)/*?}*/;
    }

    public static byte[] getByteArray(CompoundTag tag, String key) {
        return tag.getByteArray(key)/*? if >=1.21.11 {*//*.orElseGet(() -> new byte[0])*//*?}*/;
    }

    public static int getInt(CompoundTag tag, String key) {
        return tag./*? if >=1.21.11 {*//*getIntOr(key, 0)*//*?} else {*/getInt(key)/*?}*/;
    }

    public static int[] getIntArray(CompoundTag tag, String key) {
        return tag.getIntArray(key)/*? if >=1.21.11 {*//*.orElseGet(() -> new int[0])*//*?}*/;
    }

    public static long getLong(CompoundTag tag, String key) {
        return tag./*? if >=1.21.11 {*//*getLongOr(key, 0)*//*?} else {*/getLong(key)/*?}*/;
    }

    public static float getFloat(CompoundTag tag, String key) {
        return tag./*? if >=1.21.11 {*//*getFloatOr(key, 0)*//*?} else {*/getFloat(key)/*?}*/;
    }

    public static double getDouble(CompoundTag tag, String key) {
        return tag./*? if >=1.21.11 {*//*getDoubleOr(key, 0)*//*?} else {*/getDouble(key)/*?}*/;
    }

    public static String getString(CompoundTag tag, String key) {
        return tag./*? if >=1.21.11 {*//*getStringOr(key, "")*//*?} else {*/getString(key)/*?}*/;
    }

    public static CompoundTag getCompound(CompoundTag tag, String key) {
        return tag./*? if >=1.21.11 {*//*getCompoundOrEmpty*//*?} else {*/getCompound/*?}*/(key);
    }

    /** @param type The list is empty if it has elements of another type */
    public static ListTag getList(CompoundTag tag, String key, int type) {
        //? if >=1.21.11 {
        /*ListTag list = tag.getListOrEmpty(key);
        return list.isEmpty() || list.get(0).getId() == type ? list : new ListTag();
        *///?} else {
        return tag.getList(key, type);
        //?}
    }

    public static CompoundTag getCompound(ListTag list, int index) {
        return list./*? if >=1.21.11 {*//*getCompoundOrEmpty*//*?} else {*/getCompound/*?}*/(index);
    }

    public static double getDouble(ListTag list, int index) {
        return list./*? if >=1.21.11 {*//*getDoubleOr(index, 0)*//*?} else {*/getDouble(index)/*?}*/;
    }

    /** @return null unless it has been written by the game */
    public static UUID getUUID(CompoundTag tag, String key) {
        //? if >=1.21.11 {
        /*return isType(tag, key, 11) ? tag.read(key, UUIDUtil.CODEC).orElse(null) : null;
        *///?} else {
        return tag.hasUUID(key) ? tag.getUUID(key) : null;
        //?}
    }

    /** @param tag May already contain something else, the result does as well */
    public static CompoundTag writeStack(HolderLookup.Provider provider, ItemStack stack, CompoundTag tag) {
        //? if >=1.21.11 {
        /*return (CompoundTag) ItemStack.CODEC.encode(stack, provider.createSerializationContext(NbtOps.INSTANCE), tag).getOrThrow();
        *///?} else if >=1.20.5 {
        return (CompoundTag) stack.save(provider, tag);
        //?} else {
        /*return stack.save(tag);
        *///?}
    }

    public static ItemStack readStack(HolderLookup.Provider provider, CompoundTag tag) {
        //? if >=1.21.11 {
        /*return tag.isEmpty() ? ItemStack.EMPTY : ItemStack.CODEC.parse(provider.createSerializationContext(NbtOps.INSTANCE), tag)
                .resultOrPartial(error -> cam72cam.mod.ModCore.error("Tried to load invalid item: '%s'", error)).orElse(ItemStack.EMPTY);
        *///?} else if >=1.20.5 {
        return ItemStack.parseOptional(provider, tag);
        //?} else {
        /*return ItemStack.of(tag);
        *///?}
    }

    //? if >=1.21.11 {
    /*@SuppressWarnings("deprecation")
    public static CompoundTag read(ValueInput input) {
        return input.read(MapCodec.assumeMapUnsafe(CompoundTag.CODEC)).orElseGet(CompoundTag::new);
    }

    @SuppressWarnings("deprecation")
    public static void write(ValueOutput output, CompoundTag tag) {
        output.store(MapCodec.assumeMapUnsafe(CompoundTag.CODEC), tag);
    }
    *///?}
}
