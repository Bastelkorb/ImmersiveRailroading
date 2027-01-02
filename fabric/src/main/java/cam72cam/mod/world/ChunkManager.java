package cam72cam.mod.world;

import cam72cam.mod.ModCore;
import cam72cam.mod.event.CommonEvents;
import cam72cam.mod.math.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.Ticket;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Internal, do not use directly
 */
public class ChunkManager {
    //? if >=1.21.11 {
    /*private static final TicketType UMCTICKET = net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.TICKET_TYPE,
            net.minecraft.resources.Identifier.fromNamespaceAndPath(ModCore.MODID, "entity"),
            new TicketType(20, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION | TicketType.FLAG_KEEP_DIMENSION_ACTIVE));

    /^* Loads this class, as nothing can be registered any more once the game has been started ^/
    public static void register() {
    }
    *///?} else {
    private static final TicketType<ChunkPos> UMCTICKET = TicketType.create("universalmodcore", Comparator.comparingLong(ChunkPos::toLong), 20);
    //?}

    private static void keepLoaded(ServerLevel level, ChunkPos pos) {
        //? if >=1.21.11 {
        /*level.getChunkSource().addTicketWithRadius(UMCTICKET, pos, 3);
        *///?} else {
        //? if <1.16 {
        /*// Otherwise the old ticket stays as it is and runs out while the chunk is still needed
        level.getChunkSource().removeRegionTicket(UMCTICKET, pos, 3, pos);
        *///?}
        level.getChunkSource().addRegionTicket(UMCTICKET, pos, 3, pos);
        //?}
    }

    static void flagEntityPos(cam72cam.mod.world.World world, Vec3i inPos) {
        if (world.isClient) {
            return;
        }

        ChunkPos chunkpos = new ChunkPos(inPos.internal());
        keepLoaded((ServerLevel) world.internal, chunkpos);
    }

    private static Path chunkData(ServerLevel world) {
        File dir = new File(/*? if >=1.16 {*/world.getServer().storageSource.getDimensionPath(world.dimension()).toString()/*?} else {*//*world.dimension.getType().getStorageFolder(world.getLevelStorage().getFolder())*//*?}*/, "umc");
        dir.mkdirs();
        return new File(dir, "chunks.raw").toPath();
    }

    public static void setup() {
        // Forces UMCTICKET registration
        CommonEvents.World.SAVE.subscribe(world -> {
            List<String> currentlyForced = new ArrayList<>();
            world.getChunkSource()./*? if >=1.21.11 {*//*ticketStorage*//*?} else {*/distanceManager/*?}*/.tickets.forEach((pos, tickets) -> {
                for (Ticket/*? if <1.21.11 {*/<?>/*?}*/ ticket : tickets) {
                    if (ticket.getType() == UMCTICKET) {
                        ModCore.debug("Remembering to keep chunk %s loaded", new ChunkPos(pos));
                        currentlyForced.add(String.valueOf(pos));
                    }
                }
            });
            try {
                Files.write(chunkData(world), currentlyForced, StandardOpenOption.WRITE, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            } catch (IOException e) {
                ModCore.catching(e);
            }
        });
        CommonEvents.World.LOAD.subscribe(world -> {
            if (!world.isClientSide()) {
                try {
                    ServerLevel server = (ServerLevel) world;
                    Path dataFile = chunkData(server);
                    if (dataFile.toFile().exists()) {
                        for (String line : Files.readAllLines(dataFile)) {
                            ChunkPos chunkpos = new ChunkPos(Long.parseLong(line));
                            ModCore.debug("Remembered to keep chunk %s loaded", chunkpos);
                            keepLoaded(server, chunkpos);
                        }
                    }
                } catch (IOException e) {
                    ModCore.catching(e);
                }
            }
        });
    }
}
