package cam72cam.mod.item;

import net.legacyfabric.fabric.api.registry.v2.RegistryHelper;
import net.legacyfabric.fabric.api.registry.v2.RegistryIds;
import cam72cam.mod.ModCore;
import cam72cam.mod.entity.Entity;
import cam72cam.mod.entity.Player;
import cam72cam.mod.event.CommonEvents;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.resource.Identifier;
import cam72cam.mod.serialization.SerializationException;
import cam72cam.mod.serialization.TagSerializer;
import cam72cam.mod.util.Facing;
import cam72cam.mod.world.World;
import net.minecraft.client.TooltipContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.itemgroup.ItemGroup;
import net.minecraft.util.*;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import org.jetbrains.annotations.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/** Implement to create/register a custom item */
public abstract class CustomItem {
    public final Item internal;
    private final Identifier id;
    public CustomItem(String modID, String name) {
        internal = new ItemInternal();
        id = new Identifier(modID, name);
        internal.setMaxCount(getStackSize());
        if (!getCreativeTabs().isEmpty()) {
            internal.setItemGroup(getCreativeTabs().get(0).internal);
        }

        CommonEvents.Item.REGISTER.subscribe(() -> {
            RegistryHelper.register(RegistryIds.ITEMS, new net.legacyfabric.fabric.api.util.Identifier(id.toString()), internal);
            // Registering sets a key with a dot, the language files have the one of Forge
            internal.setTranslationKey(modID + ":" + name);
        });
    }

    /** Creative tabs that this should be shown under */
    public abstract List<CreativeTab> getCreativeTabs();

    /** Max stack size for this item */
    public int getStackSize() {
        return 64;
    }

    /** Return variants of this itemstack to add to this particular creative tab */
    public List<ItemStack> getItemVariants(CreativeTab creativeTab) {
        List<ItemStack> res = new ArrayList<>();
        if (creativeTab == null || creativeTab.internal == internal.getItemGroup()) {
            res.add(new ItemStack(new net.minecraft.item.ItemStack(internal, 1)));
        }
        return res;
    }

    /** Provide custom tooltips (client side only) */
    public List<String> getTooltip(ItemStack itemStack) {
        return Collections.emptyList();
    }

    /** Called when the item is used to click on a block */
    public ClickResult onClickBlock(Player player, World world, Vec3i pos, Player.Hand hand, Facing facing, Vec3d inBlockPos) {
        return ClickResult.PASS;
    }

    /** Called when the item is used to click on nothing */
    public void onClickAir(Player player, World world, Player.Hand hand) {

    }

    /** If the item can be used as armor (Warning: Partial Support!) */
    public boolean isValidArmor(ItemStack itemStack, ArmorSlot from, Entity entity) {
        return false;
    }

    /** Allows you to override the name of a given itemstack */
    public String getCustomName(ItemStack stack) {
        return null;
    }

    /** Identifier of this item */
    public final Identifier getRegistryName() {
        return id;
    }

    private class ItemInternal extends Item implements WearableItem {
        @Override
        public String getDisplayName(net.minecraft.item.ItemStack stack) {
            String custom = getCustomName(new ItemStack(stack));
            if (custom != null) {
                return custom;
            }
            return super.getDisplayName(stack);
        }

        @Override
        public final void appendToItemGroup(ItemGroup tab, DefaultedList<net.minecraft.item.ItemStack> items) {
            // The game asks for each of its tabs, and each item only knows a single one
            if (tab != ItemGroup.SEARCH && CustomItem.this.getCreativeTabs().stream().noneMatch(known -> known.internal == tab)) {
                return;
            }
            CreativeTab myTab = tab != ItemGroup.SEARCH ? new CreativeTab(tab) : null;
            items.addAll(getItemVariants(myTab).stream().map((ItemStack stack) -> stack.internal).collect(Collectors.toList()));
        }

        @Override
        @Environment(EnvType.CLIENT)
        public final void appendTooltips(net.minecraft.item.ItemStack stack, @Nullable net.minecraft.world.World worldIn, List<String> tooltip, TooltipContext flagIn) {
            super.appendTooltips(stack, worldIn, tooltip, flagIn);
            tooltip.addAll(CustomItem.this.getTooltip(new ItemStack(stack)));
        }

        @Override
        public final ActionResult use(PlayerEntity player, net.minecraft.world.World worldIn, BlockPos pos, Hand hand, Direction facing, float hitX, float hitY, float hitZ) {
            return CustomItem.this.onClickBlock(new Player(player), World.get(worldIn), new Vec3i(pos), Player.Hand.from(hand), Facing.from(facing), new Vec3d(hitX, hitY, hitZ)).internal;
        }

        @Override
        public final TypedActionResult<net.minecraft.item.ItemStack> method_13649(net.minecraft.world.World world, PlayerEntity player, Hand hand) {
            onClickAir(new Player(player), World.get(world), Player.Hand.from(hand));
            return super.method_13649(world, player, hand);
        }

        /** See MixinArmorSlot */
        @Override
        public final boolean isValidArmor(net.minecraft.item.ItemStack stack, EquipmentSlot armorType, net.minecraft.entity.Entity entity) {
            return CustomItem.this.isValidArmor(new ItemStack(stack), ArmorSlot.from(armorType), World.get(entity.world).getEntity(entity));
        }

    }

    /**
     * Helper for serializing / deserializing data on a stack
     *
     * Example:
     * <pre>
     * {@code
     * public class Data extends ItemDataSerailizer {
     *     (at)TagField
     *     public int myField
     * }
     * }
     * </pre>
     */
    public abstract static class ItemDataSerializer {
        private final ItemStack stack;

        protected ItemDataSerializer(ItemStack stack) {
            this.stack = stack;
            try {
                TagSerializer.deserialize(stack.getTagCompound(), this);
            } catch (SerializationException e) {
                ModCore.catching(e);
            }
        }

        public void write() {
            try {
                TagSerializer.serialize(stack.getTagCompound(), this);
            } catch (SerializationException e) {
                ModCore.catching(e);
            }
        }
    }
}
