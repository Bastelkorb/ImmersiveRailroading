package cam72cam.mod;

import cam72cam.mod.entity.Entity;
import cam72cam.mod.entity.Player;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.world.World;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.util.SharedConstants;
import net.minecraft.util.hit.BlockHitResult;

/** Static Minecraft Client props, don't touch server side */
public class MinecraftClient {
    /** Minecraft is loaded and has a loaded world */
    public static boolean isReady() {
        return net.minecraft.client.MinecraftClient.getInstance().player != null;
    }

    private static Player playerCache;
    /** Hey, it's you! */
    public static Player getPlayer() {
        ClientPlayerEntity internal = net.minecraft.client.MinecraftClient.getInstance().player;
        if (internal == null) {
            throw new RuntimeException("Called to get the player before minecraft has actually started!");
        }
        if (playerCache == null || internal != playerCache.internal) {
            playerCache = World.get(internal.world).getEntity(internal).asPlayer();
        }
        return playerCache;
    }

    /**
     * Where the player wants to walk, relative to the direction it looks to, for one tick. The game does not let
     * passengers sprint, so this looks at the key.
     */
    public static Vec3d getWalkingInput() {
        ClientPlayerEntity player = net.minecraft.client.MinecraftClient.getInstance().player;
        boolean sprinting = player.isSprinting() || net.minecraft.client.MinecraftClient.getInstance().options.sprintKey.isPressed() && player.field_16513 > 0;
        return new Vec3d(player.sidewaysSpeed, 0, player.field_16513).scale(sprinting ? 0.4 : 0.2);
    }

    /** Hooks into the GUI profiler */
    public static void startProfiler(String section) {
        net.minecraft.client.MinecraftClient.getInstance().profiler.push(section);
    }

    /** Hooks into the GUI profiler */
    public static void endProfiler() {
        net.minecraft.client.MinecraftClient.getInstance().profiler.pop();
    }

    /** Entity that you are currently looking at (distance limited) */
    public static Entity getEntityMouseOver() {
        net.minecraft.entity.Entity ent = net.minecraft.client.MinecraftClient.getInstance().result.entity;
        if (ent != null) {
            return getPlayer().getWorld().getEntity(ent.getUuid(), Entity.class);
        }
        return null;
    }

    /** Block you are currently pointing at (distance limited) */
    public static Vec3i getBlockMouseOver() {
        return net.minecraft.client.MinecraftClient.getInstance().result != null && net.minecraft.client.MinecraftClient.getInstance().result.type == BlockHitResult.Type.BLOCK ? new Vec3i(net.minecraft.client.MinecraftClient.getInstance().result.getBlockPos()) : null;
    }

    /** Offset inside the block you are currently pointing at (distance limited) */
    public static Vec3d getPosMouseOver() {
        return net.minecraft.client.MinecraftClient.getInstance().result != null && net.minecraft.client.MinecraftClient.getInstance().result.type == BlockHitResult.Type.BLOCK ? new Vec3d(net.minecraft.client.MinecraftClient.getInstance().result.pos) : null;
    }

    /** Is the game in the paused state? */
    public static boolean isPaused() {
        return net.minecraft.client.MinecraftClient.getInstance().isPaused();
    }

    /**
     * Sends a slash-prefixed command as the local player. Does nothing outside a world.
     * @throws IllegalArgumentException if the input is not a command or cannot be sent intact
     */
    public static void sendPlayerCommand(String command) {
        if (!isPlayerCommand(command)) {
            throw new IllegalArgumentException("Expected a slash-prefixed player command of at most 256 characters");
        }
        ClientPlayerEntity player = net.minecraft.client.MinecraftClient.getInstance().player;
        if (player != null) {
            player.sendChatMessage(command);
        }
    }

    static boolean isPlayerCommand(String command) {
        // CPacketChatMessage silently truncates longer strings, potentially changing the command.
        if (command == null || command.length() < 2 || command.length() > 256 || !command.startsWith("/")) {
            return false;
        }
        if (Character.isWhitespace(command.charAt(1)) || Character.isSpaceChar(command.charAt(1))) {
            return false;
        }
        for (int i = 1; i < command.length(); i++) {
            if (!SharedConstants.isValidChar(command.charAt(i))) {
                return false;
            }
        }
        return true;
    }
}
