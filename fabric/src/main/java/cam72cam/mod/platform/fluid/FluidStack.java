package cam72cam.mod.platform.fluid;

import cam72cam.mod.platform.Nbt;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.core.HolderLookup;
//? if >=1.20.5
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
//? if >=1.18.2 {
import net.minecraft.resources.RegistryOps;
//?}
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** Immutable amount (in milli buckets) of a fluid with its components */
public final class FluidStack {
    public static final FluidStack EMPTY = new FluidStack(FluidVariant.blank(), 0);

    private final FluidVariant variant;
    private final int amount;

    public FluidStack(FluidVariant variant, int amount) {
        this.variant = variant;
        this.amount = amount;
    }

    public FluidStack(Fluid fluid, int amount) {
        this(FluidVariant.of(fluid instanceof FlowingFluid flowing ? flowing.getSource()/*? if >=26.4 {*//*.getType()*//*?}*/ : fluid), amount);
    }

    public FluidVariant getVariant() {
        return isEmpty() ? FluidVariant.blank() : variant;
    }

    public Fluid getFluid() {
        return isEmpty() ? Fluids.EMPTY : variant.getFluid();
    }

    public int getAmount() {
        return isEmpty() ? 0 : amount;
    }

    public boolean isEmpty() {
        return amount <= 0 || variant.isBlank();
    }

    public FluidStack withAmount(int amount) {
        return new FluidStack(variant, amount);
    }

    public boolean isSameFluid(FluidStack other) {
        return getVariant().equals(other.getVariant());
    }

    public CompoundTag save(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        if (isEmpty()) {
            return tag;
        }
        tag.putString("id", BuiltInRegistries.FLUID.getKey(variant.getFluid()).toString());
        tag.putInt("amount", amount);
        //? if >=1.20.5 {
        if (!variant.getComponents().isEmpty()) {
            RegistryOps<Tag> ops = provider.createSerializationContext(NbtOps.INSTANCE);
            tag.put("components", DataComponentPatch.CODEC.encodeStart(ops, variant.getComponents()).getOrThrow());
        }
        //?} else {
        /*if (variant.hasNbt()) {
            tag.put("tag", variant.copyNbt());
        }
        *///?}
        return tag;
    }

    /** Reads the current format as well as the one used by versions for Minecraft 1.20.4 and older */
    public static FluidStack parse(HolderLookup.Provider provider, CompoundTag tag) {
        boolean legacy = !tag.contains("id") && tag.contains("FluidName");
        ResourceLocation id = ResourceLocation.tryParse(Nbt.getString(tag, legacy ? "FluidName" : "id"));
        int amount = Nbt.getInt(tag, legacy ? "Amount" : "amount");
        if (id == null || amount <= 0) {
            return EMPTY;
        }
        Fluid fluid = BuiltInRegistries.FLUID.get(id);
        if (fluid == Fluids.EMPTY) {
            return EMPTY;
        }
        //? if >=1.20.5 {
        DataComponentPatch components = DataComponentPatch.EMPTY;
        if (Nbt.isType(tag, "components", Tag.TAG_COMPOUND)) {
            RegistryOps<Tag> ops = provider.createSerializationContext(NbtOps.INSTANCE);
            components = DataComponentPatch.CODEC.parse(ops, tag.get("components")).result().orElse(DataComponentPatch.EMPTY);
        }
        return new FluidStack(FluidVariant.of(fluid, components), amount);
        //?} else {
        /*String key = legacy ? "Tag" : "tag";
        return new FluidStack(FluidVariant.of(fluid, tag.contains(key, Tag.TAG_COMPOUND) ? tag.getCompound(key) : null), amount);
        *///?}
    }

    @Override
    public String toString() {
        return getAmount() + " " + BuiltInRegistries.FLUID.getKey(getFluid());
    }
}
