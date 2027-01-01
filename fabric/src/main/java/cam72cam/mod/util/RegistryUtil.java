package cam72cam.mod.util;

import cam72cam.mod.item.Fuzzy;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.platform.Platform;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
//? if >=1.18.2 {
import net.minecraft.core.Holder;
//?}
//? if >=1.16
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public class RegistryUtil {
    /** Folders of the tags within a data pack */
    //? if >=1.21 {
    public static final String BLOCK_TAGS = "tags/block";
    public static final String ITEM_TAGS = "tags/item";
    //?} else {
    /*public static final String BLOCK_TAGS = "tags/blocks";
    public static final String ITEM_TAGS = "tags/items";
    *///?}

    //? if >=1.18.2 {
    /** Content of the item tags while recipes are loaded, as they are not bound to the items at that point */
    private static volatile Map<ResourceLocation, ? extends Collection<? extends Holder<?>>> itemTags = null;

    public static void recipeBuildingContext(@Nullable Map<ResourceLocation, ? extends Collection<? extends Holder<?>>> tags) {
        itemTags = tags;
    }

    //? if <1.19.3 {
    /*public static <T> Map<ResourceLocation, Collection<Holder<T>>> tagContent(Map<ResourceLocation, net.minecraft.tags.Tag<Holder<T>>> tags) {
        Map<ResourceLocation, Collection<Holder<T>>> content = new java.util.HashMap<>();
        tags.forEach((id, tag) -> content.put(id, tag.getValues()));
        return content;
    }
    *///?}

    public static List<ItemStack> resolveTagsRecipePhase(@NotNull Fuzzy fuzzy) {
        Map<ResourceLocation, ? extends Collection<? extends Holder<?>>> tags = itemTags;
        Collection<? extends Holder<?>> holders = tags == null ? null : tags.get(fuzzy.getTag().location());
        if (holders == null) {
            return List.of();
        }
        return holders.stream()
                      .filter(Holder::isBound)
                      .map(holder -> new ItemStack((Item) holder.value()))
                      .toList();
    }
    //?} else {
    /*private static volatile net.minecraft.tags.TagCollection<Item> itemTags = null;

    public static void recipeBuildingContext(@Nullable net.minecraft.tags.TagCollection<Item> tags) {
        itemTags = tags;
    }

    public static List<ItemStack> resolveTagsRecipePhase(@NotNull Fuzzy fuzzy) {
        net.minecraft.tags.TagCollection<Item> tags = itemTags;
        net.minecraft.tags.Tag<Item> tag = tags == null ? null : tags.getTag(fuzzy.getTag().location());
        if (tag == null) {
            return List.of();
        }
        return tag.getValues().stream().map(item -> new ItemStack(new net.minecraft.world.item.ItemStack(item))).toList();
    }
    *///?}

    //? if <1.16 {
    /*/^* All registries are known everywhere ^/
    public static Object getRegistry() {
        return null;
    }
    *///?} else {
    public static RegistryAccess getRegistry() {
        MinecraftServer server = Platform.currentServer();
        if (server != null && server.isSameThread()) {
            return server.registryAccess();
        }
        if (Platform.isClient()) {
            RegistryAccess client = clientRegistry();
            if (client != null) {
                return client;
            }
        }
        // Not connected to anything yet, items and the like are known anyway
        return server != null ? server.registryAccess() : Builtin.ACCESS;
    }

    //? if >=1.21.4 {
    /*/^* Content of the item tags which are being loaded, as the registry only knows them once everything is loaded ^/
    public static volatile Map<ResourceLocation, ? extends Collection<? extends Holder<?>>> pendingItemTags = null;
    *///?}

    //? if >=26.3 {
    /*/^* Depends on the data packs, which clients do not know. All that is certain there is whether something burns. ^/
    public static int burnTime(net.minecraft.world.item.ItemStack stack) {
        net.minecraft.world.item.component.CookingFuel fuel = stack.get(net.minecraft.core.component.DataComponents.COOKING_FUEL);
        if (fuel == null) {
            return 0;
        }
        MinecraftServer server = Platform.currentServer();
        if (server == null || !server.isSameThread()) {
            return 1;
        }
        net.minecraft.world.level.storage.loot.LootParams params = new net.minecraft.world.level.storage.loot.LootParams.Builder(server.overworld())
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.EMPTY);
        return fuel.burnTime().get(new net.minecraft.world.level.storage.loot.LootContext.Builder(params).create(java.util.Optional.empty()), 0);
    }
    *///?} else if >=1.21.4 {
    /*/^* What burns for how long depends on the data packs, null while there is no world ^/
    @Nullable
    public static net.minecraft.world.level.block.entity.FuelValues fuelValues() {
        MinecraftServer server = Platform.currentServer();
        if (server == null || !server.isSameThread()) {
            net.minecraft.world.level.block.entity.FuelValues client = Platform.isClient() ? clientFuelValues() : null;
            if (client != null) {
                return client;
            }
        }
        return server == null ? null : server.fuelValues();
    }

    @Environment(EnvType.CLIENT)
    private static net.minecraft.world.level.block.entity.FuelValues clientFuelValues() {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        return connection == null ? null : connection.fuelValues();
    }
    *///?}

    @Environment(EnvType.CLIENT)
    private static RegistryAccess clientRegistry() {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        return connection == null ? null : connection.registryAccess();
    }

    private static class Builtin {
        private static final RegistryAccess ACCESS = /*? if >=1.18.2 {*/RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY)/*?} else {*//*RegistryAccess.builtin()*//*?}*/;
    }
    //?}
}
