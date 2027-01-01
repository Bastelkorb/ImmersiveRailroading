package cam72cam.mod.input;

import cam72cam.mod.MinecraftClient;
import cam72cam.mod.entity.Entity;
import cam72cam.mod.entity.ModdedEntity;
import cam72cam.mod.entity.Player;
import cam72cam.mod.entity.custom.IClickable;
import cam72cam.mod.event.ClientEvents;
import cam72cam.mod.item.ClickResult;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.net.Packet;
import cam72cam.mod.serialization.TagField;
import net.minecraft.client.Minecraft;

import java.util.function.Function;

public class Mouse {
    /**
     * Checks if the left mouse button is currently pressed.
     */
    public static boolean isLMBDown() {
        //? if >=26.4 {
        /*return isDown(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
        *///?} else
        return Minecraft.getInstance().mouseHandler.isLeftPressed();
    }

    /**
     * Checks if the right mouse button is currently pressed.
     */
    public static boolean isRMBDown() {
        //? if >=26.4 {
        /*return isDown(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT);
        *///?} else
        return Minecraft.getInstance().mouseHandler.isRightPressed();
    }

    /**
     * Checks if the middle mouse button exists and is currently pressed.
     */
    public static boolean isMMBDown() {
        //? if >=26.4 {
        /*return isDown(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_MIDDLE);
        *///?} else {
        return Minecraft.getInstance().mouseHandler.isMiddlePressed/*? if >=1.17 {*/()/*?}*/;
        //?}
    }

    //? if >=26.4 {
    /*/^* The game only remembers the last one ^/
    private static boolean isDown(int button) {
        return (org.lwjgl.sdl.SDLMouse.nSDL_GetMouseState(0, 0) & 1 << button - 1) != 0;
    }
    *///?}

    /**
     * Registers a 3D space dragging handler.
     *
     * @param handler receives the pressing key ({@link cam72cam.mod.entity.Player.Hand#PRIMARY} as LMB, {@link cam72cam.mod.entity.Player.Hand#SECONDARY} for others)
     *                and returns a boolean indicating whether the event should be passed down or not
     */
    public static void registerDragHandler(Function<Player.Hand, Boolean> handler) {
        ClientEvents.DRAG.subscribe(handler);
    }

    /**
     * Get the screen space mouse position.
     *
     * @return  the screen space mouse position from the start point of dragging, or {@code null} if the mouse is not pressed.
     */
    public static Vec3d getDrag() {
        return ClientEvents.Hooks.getDragPos();
    }

    /**
     * Internal, don't use
     */
    public static void registerClientEvents() {
        ClientEvents.CLICK.subscribe(button -> {
            // So it turns out that the client sends mouse click packets to the server regardless of
            // if the entity being clicked is within the requisite distance.
            // We need to override that distance because train centers are further away
            // than 36m.

            if (Minecraft.getInstance().hitResult == null || !MinecraftClient.isReady() || Minecraft.getInstance().screen != null) {
                return true;
            }

            Entity entity = MinecraftClient.getEntityMouseOver();
            if (entity != null && entity.internal instanceof ModdedEntity && entity instanceof IClickable) {
                // Invert MC's built in logic for entity distance (assumes small entities)
                //ServerGamePacketListenerImpl#L1558
                //? if >=1.20.5 {
                if (!MinecraftClient.getPlayer().internal./*? if >=1.21.11 {*//*isWithinEntityInteractionRange*//*?} else {*/canInteractWithEntity/*?}*/(entity.internal.getBoundingBox(), 1.0)) {
                //?} else if >=1.19.4 {
                /*// The same limit as in ServerGamePacketListenerImpl.handleInteract
                if (entity.internal.getBoundingBox().distanceToSqr(MinecraftClient.getPlayer().internal.getEyePosition()) >= net.minecraft.server.network.ServerGamePacketListenerImpl.MAX_INTERACTION_DISTANCE) {
                *///?} else if >=1.19 {
                /*// The same limit as in ServerGamePacketListenerImpl.handleInteract
                if (entity.internal.distanceToSqr(MinecraftClient.getPlayer().internal.getEyePosition()) >= net.minecraft.server.network.ServerGamePacketListenerImpl.MAX_INTERACTION_DISTANCE) {
                *///?} else {
                /*// The same limit as in ServerGamePacketListenerImpl.handleInteract
                if (MinecraftClient.getPlayer().internal.distanceToSqr(entity.internal) >= 36) {
                *///?}
                    if (((IClickable)entity).onClick(MinecraftClient.getPlayer(), button) == ClickResult.ACCEPTED) {
                        new MousePressPacket(button, entity).sendToServer();
                    }
                    return false;
                }
                return true;
            }
            /*
            Entity riding = MinecraftClient.getPlayer().getRiding();
            if (riding != null && riding.internal instanceof ModdedEntity && entity instanceof IClickable) {
                if (((IClickable)riding).onClick(MinecraftClient.getPlayer(), button) == ClickResult.ACCEPTED) {
                    new MousePressPacket(button, riding).sendToServer();
                    return false;
                }
            }*/
            return true;
        });
    }

    /**
     * Internal, don't use
     */
    public static class MousePressPacket extends Packet {
        @TagField
        private Player.Hand hand;
        @TagField
        private Entity target;

        public MousePressPacket() {}

        MousePressPacket(Player.Hand hand, Entity target) {
            this.hand = hand;
            this.target = target;
        }

        @Override
        public void handle() {
            if (target != null && getPlayer() != null) {
                switch (hand) {
                    case PRIMARY:
                        getPlayer().internal.interactOn(target.internal, hand.internal/*? if >=26.1 {*//*, new net.minecraft.world.phys.Vec3(0, target.internal.getBbHeight() / 2, 0)*//*?}*/);
                        break;
                    case SECONDARY:
                        getPlayer().internal.attack(target.internal);
                        break;
                }
            }
        }
    }
}
