package cam72cam.mod.gui;

import cam72cam.mod.platform.Platform;
import io.netty.buffer.ByteBuf;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
//? if >=1.16
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
//? if >=1.18 {
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
//?}
import net.minecraft.client.gui.screens.MenuScreens;
//? if >=1.20.5
import net.minecraft.network.codec.ByteBufCodecs;
//? if >=1.20.5
import net.minecraft.network.codec.StreamCodec;
import cam72cam.mod.ModCore;
import cam72cam.mod.block.BlockEntity;
import cam72cam.mod.entity.Entity;
import cam72cam.mod.entity.Player;
import cam72cam.mod.event.CommonEvents;
import cam72cam.mod.gui.container.ClientContainerBuilder;
import cam72cam.mod.gui.container.IContainer;
import cam72cam.mod.gui.container.ServerContainerBuilder;
import cam72cam.mod.gui.screen.IScreen;
import cam72cam.mod.gui.screen.ScreenBuilder;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.resource.Identifier;
import cam72cam.mod.world.World;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

import org.jetbrains.annotations.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.zip.CRC32;

/** GUI Registry for all types of GUIs */
public class GuiRegistry {
    private static final Map<Integer, Function<CreateEvent, ServerContainerBuilder>> registry = new HashMap<>();

    /** Tells the client which container to open */
    private record OpenData(int gui, int entityIDorX, int y, int z) {
        //? if >=1.20.5 {
        private static final StreamCodec<ByteBuf, OpenData> CODEC = StreamCodec.composite(
                ByteBufCodecs.INT, OpenData::gui,
                ByteBufCodecs.INT, OpenData::entityIDorX,
                ByteBufCodecs.INT, OpenData::y,
                ByteBufCodecs.INT, OpenData::z,
                OpenData::new
        );
        //?} else {
        /*private OpenData(net.minecraft.network.FriendlyByteBuf buffer) {
            this(buffer.readInt(), buffer.readInt(), buffer.readInt(), buffer.readInt());
        }

        private void write(net.minecraft.network.FriendlyByteBuf buffer) {
            buffer.writeInt(gui).writeInt(entityIDorX).writeInt(y).writeInt(z);
        }
        *///?}
    }

    //? if <1.16 {
    /*private static final ResourceLocation ID = new ResourceLocation(ModCore.MODID, "alltheguis");
    // Fabric opens these containers on its own, without a type
    private static final MenuType<ServerContainerBuilder> TYPE = null;
    *///?} else {
    private static final MenuType<ServerContainerBuilder> TYPE = /*? if >=1.18 {*/new ExtendedScreenHandlerType<>(/*?} else {*//*net.fabricmc.fabric.api.screenhandler.v1.ScreenHandlerRegistry.registerExtended(new ResourceLocation(ModCore.MODID, "alltheguis"),*//*?}*/
            //? if >=1.20.5 {
            (id, inv, data) -> registry.get(data.gui()).apply(new CreateEvent(id, inv, data.entityIDorX(), data.y(), data.z())),
            OpenData.CODEC.<net.minecraft.network.RegistryFriendlyByteBuf>cast()
            //?} else {
            /*(id, inv, buffer) -> {
                OpenData data = new OpenData(buffer);
                return registry.get(data.gui()).apply(new CreateEvent(id, inv, data.entityIDorX(), data.y(), data.z()));
            }
            *///?}
    );
    //?}

    public static void registerEvents() {
        //? if >=1.18 {
        CommonEvents.CONTAINER_REGISTRY.subscribe(helper ->
                     helper.register(Objects.requireNonNull(ResourceLocation.fromNamespaceAndPath(ModCore.MODID, "alltheguis")), TYPE));
        //?} else if >=1.16 {
        /*// Creating the type registers it
        CommonEvents.CONTAINER_REGISTRY.subscribe(helper -> Objects.requireNonNull(TYPE));
        *///?} else {
        /*CommonEvents.CONTAINER_REGISTRY.subscribe(helper ->
                net.fabricmc.fabric.api.container.ContainerProviderRegistry.INSTANCE.registerFactory(ID, (id, type, player, buffer) -> {
                    OpenData data = new OpenData(buffer);
                    return registry.get(data.gui()).apply(new CreateEvent(id, player.inventory, data.entityIDorX(), data.y(), data.z()));
                }));
        *///?}
    }


    /** Internal event registration, do not use */
    @Environment(EnvType.CLIENT)
    public static void registerClientEvents() {
        //? if >=1.18 {
        // Is told by the name of the type since 26.4, which it only has once it is registered
        CommonEvents.CONTAINER_REGISTRY.post(() -> MenuScreens.register(/*? if >=26.4 {*//*(net.minecraft.core.WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) net.minecraft.client.core.registries.BuiltInClientRegistries.MENU_SCREEN, *//*?}*/TYPE, ClientContainerBuilder::new));
        //?} else if >=1.16 {
        /*net.fabricmc.fabric.api.client.screenhandler.v1.ScreenRegistry.register(TYPE, ClientContainerBuilder::new);
        *///?} else {
        /*Screens.register();
        *///?}
    }

    //? if <1.16 {
    /*/^* A server drops the method above, but not what is in a lambda of it. That would load classes which only the client has. ^/
    @Environment(EnvType.CLIENT)
    private static final class Screens {
        private static void register() {
            net.fabricmc.fabric.api.client.screen.ScreenProviderRegistry.INSTANCE.<ServerContainerBuilder>registerFactory(ID,
                    container -> new ClientContainerBuilder(container, Minecraft.getInstance().player.inventory, Component.literal("")));
        }
    }
    *///?}

    public GuiRegistry() {
    }

    /** Handle to a GUI that can be opened both client and server side */
    @FunctionalInterface
    public interface GUI {
        void open(Player player);
    }

    /** Handle to a Entity GUI that can be opened both client and server side */
    @FunctionalInterface
    public interface EntityGUI<T extends Entity> {
        void open(Player player, T entity);
    }

    /** Handle to a Block GUI that can be opened both client and server side */
    @FunctionalInterface
    public interface BlockGUI {
        void open(Player player, Vec3i pos);
    }

    /** Here's hoping we don't get collisions... */
    private static int intFromName(String s) {
        CRC32 hasher = new CRC32();
        hasher.update(s.length());
        hasher.update(s.getBytes());
        return (int) hasher.getValue();
    }

    @Environment(EnvType.CLIENT)
    private static void openScreen(IScreen screen, Supplier<Boolean> valid) {
        Minecraft.getInstance().setScreen(new ScreenBuilder(screen, valid));
    }

    /** Register a standalone GUI */
    public static GUI register(Identifier name, Supplier<IScreen> ctr) {
        int id = intFromName(name.toString());
        // TODO server packet with ID
        return (player) -> {
            if (Platform.isClient()) {
                openScreen(ctr.get(), () -> true);
            }
        };
    }

    /** Register a Block based GUI */
    public static <T extends BlockEntity> BlockGUI registerBlock(Class<T> cls, Function<T, IScreen> ctr) {
        int id = intFromName(cls.toString());
        // TODO server packet with ID
        return (player, pos) -> {
            if (Platform.isClient()) {
                T entity = player.getWorld().getBlockEntity(pos, cls);
                if (entity == null) {
                    return;
                }
                IScreen screen = ctr.apply(entity);
                if (screen == null) {
                    return;
                }

                openScreen(screen, () -> !entity.internal.isRemoved());
            }
        };
    }

    /** Register a Block based Container */
    public static <T extends BlockEntity> BlockGUI registerBlockContainer(Class<T> cls, Function<T, IContainer> ctr) {
        int id = intFromName(("container" + cls.toString()));

        registry.put(id, event -> {
            T entity = World.get(event.inv.player.level()).getBlockEntity(new Vec3i(event.entityIDorX, event.y, event.z), cls);
            if (entity == null) {
                return null;
            }
            return new ServerContainerBuilder(event.id, TYPE, event.inv, ctr.apply(entity), () -> !entity.internal.isRemoved());
        });
        return (player, pos) -> {
            if (!(player.internal instanceof ServerPlayer serverPlayer)) {
                System.out.println("PROBS SHOULD SEND PKT");
                return;
            }
			open(serverPlayer, new OpenData(id, pos.x, pos.y, pos.z));
        };
    }

    /** Register a Entity based GUI */
    public static <T extends Entity> EntityGUI<T> registerEntity(Class<T> cls, Function<T, IScreen> ctr) {
        int id = intFromName(cls.toString());

        return (player, entity) -> {
            if (Platform.isClient()) {
                if (entity == null) {
                    return;
                }
                IScreen screen = ctr.apply(entity);
                if (screen == null) {
                    return;
                }

                openScreen(screen, () -> !entity.isDead());
            }
        };
    }

    /** Register a Entity based Container */
    public static <T extends Entity> EntityGUI<T> registerEntityContainer(Class<T> cls, Function<T, IContainer> ctr) {
        int id = intFromName(("container" + cls.toString()));
        registry.put(id, event -> {
            T entity = World.get(event.inv.player.level()).getEntity(event.entityIDorX, cls);
            if (entity == null) {
                return null;
            }
            return new ServerContainerBuilder(event.id, TYPE, event.inv, ctr.apply(entity), () -> entity == World.get(event.inv.player.level()).getEntity(event.entityIDorX, cls));
        });

        return (player, ent) -> {
            if (!(player.internal instanceof ServerPlayer serverPlayer)) {
                System.out.println("PROBS SHOULD SEND PKT");
                return;
            }
            open(serverPlayer, new OpenData(id, ent.getId(), 0, 0));
        };
    }

    private static void open(ServerPlayer player, OpenData data) {
        //? if <1.16 {
        /*net.fabricmc.fabric.api.container.ContainerProviderRegistry.INSTANCE.openContainer(ID, player, data::write);
        *///?} else {
        //? if >=1.20.5 {
        player.openMenu(new ExtendedScreenHandlerFactory<OpenData>() {
            @Override
            public OpenData getScreenOpeningData(ServerPlayer player) {
                return data;
            }
        //?} else {
        /*player.openMenu(new ExtendedScreenHandlerFactory() {
            @Override
            public void writeScreenOpeningData(ServerPlayer player, net.minecraft.network.FriendlyByteBuf buffer) {
                data.write(buffer);
            }
        *///?}

            @Override
            public Component getDisplayName() {
                return Component.literal("");
            }

            @Nullable
            @Override
            public AbstractContainerMenu createMenu(int id, Inventory inventory, net.minecraft.world.entity.player.Player player) {
                return registry.get(data.gui()).apply(new CreateEvent(id, inventory, data.entityIDorX(), data.y(), data.z()));
            }
        });
        //?}
    }

    /** Used to represent a client or server create event (for passing params) */
    private static class CreateEvent {
        final Inventory inv;
        final int entityIDorX;
        final int y;
        final int z;
        final int id;

        private CreateEvent(int id, Inventory inv, int entityIDorX, int y, int z) {
            this.id = id;
            this.inv = inv;
            this.entityIDorX = entityIDorX;
            this.y = y;
            this.z = z;
        }
    }
}
