package cam72cam.mod.serialization;

import cam72cam.mod.block.BlockEntity;
import cam72cam.mod.block.tile.TileEntity;
import cam72cam.mod.entity.Entity;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.platform.Nbt;
import cam72cam.mod.world.World;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.level.block.Blocks;

import java.io.*;
import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** Wraps MC's tag object */
public class TagCompound {
    /** Internal, do not use */
    public final CompoundTag internal;

    /** Wraps MC object, do not use */
    public TagCompound(CompoundTag data) {
        this.internal = data;
    }

    public TagCompound(byte[] data) throws IOException {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            internal = NbtIo.read(in);
        }
    }

    public TagCompound() {
        this(new CompoundTag());
    }

    public boolean hasKey(String key) {
        return internal.contains(key);
    }

    private <T> T getter(String key, Supplier<T> fn) {
        return hasKey(key) ? fn.get() : null;
    }

    private <T> T getter(String key, Function<String, T> fn) {
        return getter(key, () -> fn.apply(key));
    }

    public <T> TagCompound setter(String key, T value, Runnable fn) {
        if (value == null) {
            remove(key);
            return this;
        }
        fn.run();
        return this;
    }

    public <T> TagCompound setter(String key, T value, BiConsumer<String, T> fn) {
        return setter(key, value, () -> fn.accept(key, value));
    }

    public Boolean getBoolean(String key) {
        return getter(key, () -> Nbt.getBoolean(internal, key));
    }

    public TagCompound setBoolean(String key, Boolean value) {
        return setter(key, value, internal::putBoolean);
    }

    public Byte getByte(String key) {
        return getter(key, () -> Nbt.getByte(internal, key));
    }

    public TagCompound setByte(String key, Byte value) {
        return setter(key, value, internal::putByte);
    }

    public byte[] getByteArray(String key) {
        return getter(key, () -> Nbt.getByteArray(internal, key));
    }

    public TagCompound setByteArray(String key, byte[] value) {
        return setter(key, value, internal::putByteArray);
    }

    public Integer getInteger(String key) {
        return getter(key, () -> Nbt.getInt(internal, key));
    }

    public TagCompound setInteger(String key, Integer value) {
        return setter(key, value, internal::putInt);
    }

    public int[] getIntArray(String key) {
        return getter(key, () -> Nbt.getIntArray(internal, key));
    }

    public TagCompound setIntArray(String key, int[] value) {
        return setter(key, value, internal::putIntArray);
    }

    public Long getLong(String key) {
        return getter(key, () -> Nbt.getLong(internal, key));
    }

    public TagCompound setLong(String key, Long value) {
        return setter(key, value, internal::putLong);
    }

    public Float getFloat(String key) {
        return getter(key, () -> Nbt.getFloat(internal, key));
    }

    public TagCompound setFloat(String key, Float value) {
        return setter(key, value, internal::putFloat);
    }

    public Double getDouble(String key) {
        return getter(key, () -> Nbt.getDouble(internal, key));
    }

    public TagCompound setDouble(String key, Double value) {
        return setter(key, value, internal::putDouble);
    }

    public String getString(String key) {
        return getter(key, () -> Nbt.getString(internal, key));
    }

    public TagCompound setString(String key, String value) {
        return setter(key, value, internal::putString);
    }

    public UUID getUUID(String key) {
        UUID id = Nbt.getUUID(internal, key);
        if (id != null) {
            return id;
        }
        return getter(key, s -> UUID.fromString(getString(s)));
    }

    public TagCompound setUUID(String key, UUID value) {
        return setter(key, value, (s, v) -> setString(s, v.toString()));
    }

    public Vec3i getVec3i(String key) {
        return getter(key, () -> {
            if (Nbt.isType(internal, key, 4)) {
                return new Vec3i(Nbt.getLong(internal, key));
            }
            CompoundTag tag = Nbt.getCompound(internal, key);
            return new Vec3i(Nbt.getInt(tag, "X"), Nbt.getInt(tag, "Y"), Nbt.getInt(tag, "Z"));
        });
    }

    public TagCompound setVec3i(String key, Vec3i pos) {
        return setter(key, pos, () -> {
            CompoundTag tag = new CompoundTag();
            tag.putInt("X", pos.x);
            tag.putInt("Y", pos.y);
            tag.putInt("Z", pos.z);
            internal.put(key, tag);
        });
    }

    public Vec3d getVec3d(String key) {
        return getter(key, () -> {
            CompoundTag nbt = Nbt.getCompound(internal, key);
            return new Vec3d(Nbt.getDouble(nbt, "x"), Nbt.getDouble(nbt, "y"), Nbt.getDouble(nbt, "z"));
        });
    }

    public TagCompound setVec3d(String key, Vec3d value) {
        return setter(key, value, () -> {
            CompoundTag nbt = new CompoundTag();
            nbt.putDouble("x", value.x);
            nbt.putDouble("y", value.y);
            nbt.putDouble("z", value.z);
            internal.put(key, nbt);
        });
    }

    public cam72cam.mod.entity.Entity getEntity(String key, World world) {
        return getEntity(key, world, cam72cam.mod.entity.Entity.class);
    }

    public <T extends cam72cam.mod.entity.Entity> T getEntity(String key, World world, Class<T> cls) {
        return getter(key, () -> {
            TagCompound data = get(key);
            UUID id = data.getUUID("id");
            World w = data.getWorld("world", world.isClient);
            return w == null ? null : w.getEntity(id, cls);
        });
    }

    public TagCompound setEntity(String key, Entity entity) {
        return setter(key, entity, () -> {
            TagCompound data = new TagCompound();
            data.setUUID("id", entity.getUUID());
            data.setString("world", entity.getWorld().getId());
            set(key, data);
        });
    }

    private <T extends Enum<?>> T safeEnumDecode(Class<T> cls, int ordinal) {
        T[] values = cls.getEnumConstants();
        return ordinal >= values.length ? values[0] : values[ordinal];
    }

    public <T extends Enum<?>> T getEnum(String key, Class<T> cls) {
        return getter(key, () -> safeEnumDecode(cls, Nbt.getInt(internal, key)));
    }

    public TagCompound setEnum(String key, Enum<?> value) {
        return setter(key, value, () -> internal.putInt(key, value.ordinal()));
    }

    public <T extends Enum<?>> List<T> getEnumList(String key, Class<T> cls) {
        return getter(key, () ->
            Arrays.stream(Nbt.getIntArray(internal, key)).mapToObj((int i) -> safeEnumDecode(cls, i)).collect(Collectors.toList())
        );
    }

    public TagCompound setEnumList(String key, List<? extends Enum<?>> items) {
        return setter(key, items, () ->
            internal.putIntArray(key, items.stream().map(Enum::ordinal).mapToInt(i -> i).toArray())
        );
    }

    public TagCompound get(String key) {
        return getter(key, () -> new TagCompound(Nbt.getCompound(internal, key)));
    }

    public TagCompound set(String key, TagCompound value) {
        return setter(key, value, () -> internal.put(key, value.internal));
    }

    public void remove(String key) {
        internal.remove(key);
    }

    public <T> List<T> getList(String key, Function<TagCompound, T> decoder) {
        return getter(key, () -> {
            List<T> list = new ArrayList<>();
            TagCompound data = get(key);
            for (int i = 0; i < data.getInteger("count"); i++) {
                list.add(decoder.apply(data.get(i + "")));
            }
            return list;
        });
    }

    public <T> TagCompound setList(String key, List<T> list, Function<T, TagCompound> encoder) {
        return setter(key, list, () -> {
            TagCompound data = new TagCompound();
            data.setInteger("count", list.size());
            for (int i = 0; i < list.size(); i++) {
                data.set(i + "", encoder.apply(list.get(i)));
            }
            set(key, data);
        });
    }

    public <K, V> Map<K, V> getMap(String key, Function<String, K> keyFn, Function<TagCompound, V> valFn) {
        return getter(key, () -> {
            Map<K, V> map = new HashMap<>();
            TagCompound data = get(key);
            for (String item : Nbt.keys(data.internal)) {
                map.put(keyFn.apply(item), valFn.apply(data.get(item)));
            }
            return map;
        });
    }

    public <K, V> TagCompound setMap(String key, Map<K, V> map, Function<K, String> keyFn, Function<V, TagCompound> valFn) {
        return setter(key, map, () -> {
            TagCompound data = new TagCompound();
            for (K item : map.keySet()) {
                data.set(keyFn.apply(item), valFn.apply(map.get(item)));
            }
            set(key, data);
        });
    }

    public ItemStack getStack(String key) {
        ItemStack stack = getter(key, () -> new ItemStack(get(key)));
        return stack != null ? stack : ItemStack.EMPTY;
    }

    public TagCompound setStack(String key, ItemStack stack) {
        return setter(key, stack, () -> internal.put(key, stack.toTag().internal));
    }

    public String toString() {
        return internal.toString();
    }

    public World getWorld(String key, boolean isClient) {
        return getter(key, () -> World.get(getString(key), isClient));
    }

    public TagCompound setWorld(String key, World world) {
        return setter(key, world, () -> setString(key, world.getId()));
    }

    public <T extends BlockEntity> T getTile(String key, boolean isClient) {
        return getter(key, () -> {
            TagCompound ted = get(key);
            World world = ted.getWorld("world", isClient);

            if (world == null) {
                return null;
            }

            if (!ted.hasKey("data")) {
                return null;
            }


            CompoundTag tile = ted.get("data").internal;
            BlockPos blockpos = new BlockPos(Nbt.getInt(tile, "x"), Nbt.getInt(tile, "y"), Nbt.getInt(tile, "z"));
            net.minecraft.world.level.block.entity.BlockEntity te = net.minecraft.world.level.block.entity.BlockEntity.loadStatic(/*? if >=1.17 {*/blockpos, /*?}*//*? if >=1.16 {*/Blocks.AIR.defaultBlockState(), /*?}*/ted.get("data").internal /*? if >=1.20.5 {*/, world.internal.registryAccess()/*?}*/);
            ((TileEntity) te).setLevel(world.internal);
            assert te instanceof TileEntity;
            return (T) ((TileEntity) te).instance();
        });
    }

    public <T extends BlockEntity> TagCompound setTile(String key, T tile) {
        return setter(key, tile, () -> {
            TagCompound ted = new TagCompound();
            ted.setWorld("world", tile.getWorld());

            TagCompound data = new TagCompound(tile.internal./*? if >=1.20.5 {*/saveWithFullMetadata(tile.getWorld().internal.registryAccess())/*?} else if >=1.18 {*//*saveWithFullMetadata()*//*?} else {*//*save(new CompoundTag())*//*?}*/);
            ted.set("data", data);

            set(key, ted);
        });
    }

    public boolean isEmpty() {
        return internal.isEmpty();
    }

    public byte[] toBytes() throws IOException {
        try(ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            NbtIo.write(internal, new DataOutputStream(out));
            out.flush();
            return out.toByteArray();
        }
    }
}
