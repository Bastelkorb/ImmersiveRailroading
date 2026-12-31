package cam72cam.immersiverailroading.gametest;

//? if computercraft {
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.ObjectArguments;
import dan200.computercraft.api.peripheral.IDynamicPeripheral;
import dan200.computercraft.api.peripheral.PeripheralLookup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

import java.util.Arrays;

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
}
//?}
