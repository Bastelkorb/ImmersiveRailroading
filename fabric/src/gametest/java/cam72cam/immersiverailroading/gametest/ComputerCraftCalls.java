package cam72cam.immersiverailroading.gametest;

//? if computercraft {
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.ObjectArguments;
import dan200.computercraft.api.peripheral.IDynamicPeripheral;
import dan200.computercraft.api.peripheral.PeripheralLookup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

/** Only loaded if CC: Tweaked is there */
class ComputerCraftCalls {
    static String type(ServerLevel level, BlockPos pos) {
        IDynamicPeripheral peripheral = (IDynamicPeripheral) PeripheralLookup.get().find(level, pos, Direction.NORTH);
        return peripheral == null ? null : peripheral.getType();
    }

    /** Same as peripheral.call in a computer next to the track */
    static Object call(ServerLevel level, BlockPos pos, String method, Object... arguments) {
        IDynamicPeripheral peripheral = (IDynamicPeripheral) PeripheralLookup.get().find(level, pos, Direction.NORTH);
        int index = Arrays.asList(peripheral.getMethodNames()).indexOf(method);
        try {
            Object[] result = peripheral.callMethod(null, null, index, new ObjectArguments(arguments)).getResult();
            return result == null || result.length == 0 ? null : result[0];
        } catch (LuaException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Starts the computer at this place with a program, which finds the track on its upper side */
    static void start(ServerLevel level, BlockPos pos, int id, String program) {
        try {
            Path folder = folder(level, id);
            Files.createDirectories(folder);
            Files.deleteIfExists(folder.resolve("log"));
            Files.writeString(folder.resolve("startup.lua"), program);
            // Not a part of the API
            BlockEntity computer = level.getBlockEntity(pos);
            computer.getClass().getMethod("setComputerID", int.class).invoke(computer, id);
            Object server = computer.getClass().getMethod("createServerComputer").invoke(computer);
            server.getClass().getMethod("turnOn").invoke(server);
        } catch (IOException | ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** What the program has written so far */
    static List<String> log(ServerLevel level, int id) {
        try {
            Path log = folder(level, id).resolve("log");
            return Files.exists(log) ? Files.readAllLines(log) : List.of();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Path folder(ServerLevel level, int id) {
        return level.getServer().getWorldPath(LevelResource.ROOT).resolve("computercraft/computer/" + id);
    }
}
//?}
