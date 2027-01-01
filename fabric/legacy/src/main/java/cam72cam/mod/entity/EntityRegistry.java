package cam72cam.mod.entity;

import net.legacyfabric.fabric.api.registry.v2.RegistryHelper;
import net.legacyfabric.fabric.api.registry.v2.RegistryIds;
import net.minecraft.entity.EntityType;
import cam72cam.mod.ModCore;
import cam72cam.mod.event.ClientEvents;
import cam72cam.mod.event.CommonEvents;
import cam72cam.mod.resource.Identifier;
import cam72cam.mod.serialization.TagCompound;
import cam72cam.mod.text.PlayerMessage;
import cam72cam.mod.world.World;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.apache.commons.lang3.tuple.Pair;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public class EntityRegistry {
    private static final Map<Class<? extends CustomEntity>, String> identifiers = new HashMap<>();
    private static final Map<String, Supplier<CustomEntity>> constructors = new HashMap<>();
    private static final Map<String, Integer> trackingRanges = new HashMap<>();
    private static String missingResources;

    private EntityRegistry() {

    }

    public static void register(ModCore.Mod mod, Supplier<CustomEntity> ctr, int distance) {
        CustomEntity tmp = ctr.get();
        Class<? extends CustomEntity> type = tmp.getClass();

        CommonEvents.Entity.REGISTER.subscribe(() -> {
            Identifier id = new Identifier(mod.modID(), type.getSimpleName());

            // All of them share one class, which the game only knows by a single name. See MixinEntityType for the other ones
            if (constructors.isEmpty()) {
                RegistryHelper.register(RegistryIds.ENTITY_TYPES, new net.legacyfabric.fabric.api.util.Identifier(id.toString()), ModdedEntity.class);
            }
            EntityType.IDENTIFIERS.add(id.internal);
            trackingRanges.put(id.toString(), distance);

            identifiers.put(type, id.toString());
            constructors.put(id.toString(), ctr);
        });
    }

    /** Distance at which clients know about this entity. Internal, do not use */
    public static int getTrackingRange(net.minecraft.entity.Entity entity) {
        return entity instanceof ModdedEntity ? trackingRanges.getOrDefault(((ModdedEntity) entity).getTypeName(), 512) : 512;
    }

    public static Supplier<CustomEntity> getConstructor(String type) {
        return constructors.get(type);
    }

    protected static CustomEntity create(String type, ModdedEntity base) {
        return getConstructor(type).get().setup(base);
    }

    public static CustomEntity create(World world, Class<? extends Entity> cls) {
        //TODO null checks
        ModdedEntity ent = new ModdedEntity(world.internal);
        String id = identifiers.get(cls);
        ent.initSelf(id);
        return ent.getSelf();
    }


    public static void registerEvents() {
        CommonEvents.Entity.REGISTER.subscribe(() -> {
            RegistryHelper.register(RegistryIds.ENTITY_TYPES, new net.legacyfabric.fabric.api.util.Identifier(SeatEntity.ID.toString()), SeatEntity.class);
        });

        CommonEvents.Entity.JOIN.subscribe((world, entity) -> {
            if (entity instanceof ModdedEntity) {
                if (World.get(world) != null) {
                    Pair<String, TagCompound> msg = ((ModdedEntity) entity).refusedToJoin;
                    if (msg != null) {
                        missingResources = msg.getKey();
                        return false;
                    }
                }
            }
            return true;
        });
    }


    @Environment(EnvType.CLIENT)
    public static void registerClientEvents() {
        ClientEvents.TICK.subscribe(Screens::refuse);
        CommonEvents.World.UNLOAD.subscribe(w -> {
            if (w.isClient) {
                // Cleanup client side since mc does not call setDead client side...
                // See ClientEvents registration for related crap
                w.method_8514(ModdedEntity.class, e -> true).forEach(ModdedEntity::remove);
            }
        });
    }

    /** A server drops the method above, but not what is in a lambda of it. That would load screens, which only the client has. */
    @Environment(EnvType.CLIENT)
    private static final class Screens {
        private static void refuse() {
            if (missingResources != null && !MinecraftClient.getInstance().isInSingleplayer() && MinecraftClient.getInstance().getNetworkHandler() != null) {
                ModCore.error(missingResources);
                MinecraftClient.getInstance().getNetworkHandler().getClientConnection().disconnect(PlayerMessage.direct(missingResources).internal);
                MinecraftClient.getInstance().connect(null);
                MinecraftClient.getInstance().setScreen(new DisconnectedScreen(new MultiplayerScreen(new TitleScreen()), "disconnect.lost", PlayerMessage.direct(missingResources).internal));
                missingResources = null;
            }
        }
    }
}
