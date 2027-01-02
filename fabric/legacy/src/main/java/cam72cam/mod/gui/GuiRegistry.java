package cam72cam.mod.gui;

import cam72cam.mod.net.Packet;
import cam72cam.mod.net.PacketDirection;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.player.ServerPlayerEntity;
import cam72cam.mod.block.BlockEntity;
import cam72cam.mod.entity.Entity;
import cam72cam.mod.entity.Player;
import cam72cam.mod.gui.container.ClientContainerBuilder;
import cam72cam.mod.gui.container.IContainer;
import cam72cam.mod.gui.container.ServerContainerBuilder;
import cam72cam.mod.gui.screen.IScreen;
import cam72cam.mod.gui.screen.ScreenBuilder;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.resource.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.zip.CRC32;

/** GUI Registry for all types of GUIs */
public class GuiRegistry {
    // GUI ID -> GUI Constructor
    private static final Map<Integer, Function<CreateEvent, Object>> registry = new HashMap<>();

    private GuiRegistry() {
    }

    /** Internal event registration, do not use */
    public static void registration() {
        Packet.register(OpenContainerPacket::new, PacketDirection.ServerToClient);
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

    private static void open(Player player, int id, int entityIDorX, int y, int z) {
        Object gui = registry.get(id).apply(new CreateEvent(!player.getWorld().isClient, player, entityIDorX, y, z));
        if (gui == null) {
            return;
        }
        if (!(player.internal instanceof ServerPlayerEntity)) {
            ClientGuis.open(gui);
            return;
        }

        ServerPlayerEntity internal = (ServerPlayerEntity) player.internal;
        internal.incrementSyncId();
        internal.closeHandledScreen();
        int syncId = internal.screenHandlerSyncId;
        new OpenContainerPacket(id, syncId, entityIDorX, y, z).sendToPlayer(player);
        ServerContainerBuilder container = (ServerContainerBuilder) gui;
        internal.openScreenHandler = container;
        container.syncId = syncId;
        container.addListener(internal);
    }

    static void openOnClient(int id, int syncId, Player player, int entityIDorX, int y, int z) {
        Object gui = registry.get(id).apply(new CreateEvent(false, player, entityIDorX, y, z));
        if (gui != null) {
            ClientGuis.open(gui);
            player.internal.openScreenHandler.syncId = syncId;
        }
    }

    /** Keeps the classes of the client away from the server */
    private static class ClientGuis {
        static void open(Object gui) {
            MinecraftClient.getInstance().setScreen((Screen) gui);
        }
    }

    /** Here's hoping we don't get collisions... */
    private static int intFromName(String s) {
        CRC32 hasher = new CRC32();
        hasher.update(s.length());
        hasher.update(s.getBytes());
        return (int) hasher.getValue();
    }

    /** Register a standalone GUI */
    public static GUI register(Identifier name, Supplier<IScreen> ctr) {
        int id = intFromName(name.toString());
        registry.put(id, event -> {
            if (event.isServer) {
                return null;
            }
            return new ScreenBuilder(ctr.get(), () -> true);
        });
        return (player) -> open(player, id, 0, 0, 0);
    }

    /** Register a Block based GUI */
    public static <T extends BlockEntity> BlockGUI registerBlock(Class<T> cls, Function<T, IScreen> ctr) {
        int id = intFromName(cls.toString());
        registry.put(id, event -> {
            if (event.isServer) {
                return null;
            }
            T entity = event.player.getWorld().getBlockEntity(new Vec3i(event.entityIDorX, event.y, event.z), cls);
            if (entity == null) {
                return null;
            }
            IScreen screen = ctr.apply(entity);
            if (screen == null) {
                return null;
            }

            return new ScreenBuilder(screen, () -> event.player.getWorld().getBlockEntity(new Vec3i(event.entityIDorX, event.y, event.z), cls) == entity);
        });
        return (player, pos) -> open(player, id, pos.x, pos.y, pos.z);
    }

    /** Register a Block based Container */
    public static <T extends BlockEntity> BlockGUI registerBlockContainer(Class<T> cls, Function<T, IContainer> ctr) {
        int id = intFromName(("container" + cls.toString()));
        registry.put(id, event -> {
            T entity = event.player.getWorld().getBlockEntity(new Vec3i(event.entityIDorX, event.y, event.z), cls);
            if (entity == null) {
                return null;
            }
            Supplier<Boolean> valid = () -> event.player.getWorld().getBlockEntity(new Vec3i(event.entityIDorX, event.y, event.z), cls) == entity;
            ServerContainerBuilder server = new ServerContainerBuilder(event.player.internal.inventory, ctr.apply(entity), valid);
            if (event.isServer) {
                return server;
            }
            return new ClientContainerBuilder(server, valid);
        });
        return (player, pos) -> open(player, id, pos.x, pos.y, pos.z);
    }

    /** Register a Entity based GUI */
    public static <T extends Entity> EntityGUI<T> registerEntity(Class<T> cls, Function<T, IScreen> ctr) {
        int id = intFromName(cls.toString());
        registry.put(id, event -> {
            if (event.isServer) {
                return null;
            }
            T entity = event.player.getWorld().getEntity(event.entityIDorX, cls);
            if (entity == null) {
                return null;
            }
            IScreen screen = ctr.apply(entity);
            if (screen == null) {
                return null;
            }

            return new ScreenBuilder(screen, () -> event.player.getWorld().getEntity(event.entityIDorX, cls) == entity);
        });
        return (player, ent) -> open(player, id, ent.internal.getEntityId(), 0, 0);
    }

    /** Register a Entity based Container */
    public static <T extends Entity> EntityGUI<T> registerEntityContainer(Class<T> cls, Function<T, IContainer> ctr) {
        int id = intFromName(("container" + cls.toString()));
        registry.put(id, event -> {
            T entity = event.player.getWorld().getEntity(event.entityIDorX, cls);
            if (entity == null) {
                return null;
            }
            Supplier<Boolean> valid = () -> event.player.getWorld().getEntity(event.entityIDorX, cls) == entity;
            ServerContainerBuilder server = new ServerContainerBuilder(event.player.internal.inventory, ctr.apply(entity), valid);
            if (event.isServer) {
                return server;
            }
            return new ClientContainerBuilder(server, valid);
        });
        return (player, ent) -> open(player, id, ent.internal.getEntityId(), 0, 0);
    }

    /** Used to represent a client or server create event (for passing params) */
    private static class CreateEvent {
        final boolean isServer;
        final Player player;
        final int entityIDorX;
        final int y;
        final int z;

        private CreateEvent(boolean isServer, Player player, int entityIDorX, int y, int z) {
            this.isServer = isServer;
            this.player = player;
            this.entityIDorX = entityIDorX;
            this.y = y;
            this.z = z;
        }
    }
}
