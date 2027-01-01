package cam72cam.mod.entity;

//? if >=1.16 && <26.4
import me.lucko.fabric.api.permissions.v0.Permissions;
import cam72cam.mod.item.ClickResult;
import cam72cam.mod.item.IInventory;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.text.PlayerMessage;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;

import static net.minecraft.world.InteractionHand.MAIN_HAND;
import static net.minecraft.world.InteractionHand.OFF_HAND;

/** Wrapper around EntityPlayer */
public class Player extends Entity {
    public final net.minecraft.world.entity.player.Player internal;

    public Player(net.minecraft.world.entity.player.Player player) {
        super(player);
        this.internal = player;
    }

    public ItemStack getHeldItem(Hand hand) {
        return new ItemStack(internal.getItemInHand(hand.internal));
    }

    public void sendMessage(PlayerMessage o) {
        internal.displayClientMessage(o.internal, false);
    }

    public void sendActionBarMessage(PlayerMessage o){
        internal.displayClientMessage(o.internal, true);
    }

    public boolean isCrouching() {
        return internal.isCrouching();
    }

    public boolean isCreative() {
        return internal.isCreative();
    }

    @Deprecated
    public float getYawHead() {
        return internal.yHeadRot;
    }

    public void setHeldItem(Hand hand, ItemStack stack) {
        internal.setItemInHand(hand.internal, stack.internal());
    }

    public int getFoodLevel() {
        return internal.getFoodData().getFoodLevel() + (int)(internal.getFoodData().getSaturationLevel());
    }

    public void useFood(int i) {
        internal.causeFoodExhaustion(i);
    }

    public IInventory getInventory() {
        return IInventory.from(internal./*? if >=1.17 {*/getInventory()/*?} else {*//*inventory*//*?}*/);
    }

    /** Force the player to click a block */
    public ClickResult clickBlock(Hand hand, Vec3i pos, Vec3d hit) {
        return ClickResult.from(getHeldItem(hand).internal().useOn(new UseOnContext(internal, hand.internal, new BlockHitResult(hit.internal(), Direction.DOWN, pos.internal(), false))));
    }

    /** What direction the player is trying to move and how fast */
    public Vec3d getMovementInput() {
        return new Vec3d(internal.xxa, internal.yya, internal.zza).scale(internal.isSprinting() ? 0.4 : 0.2);
    }

    public boolean hasPermission(PermissionAction action) {
        // TODO 1.18.2 true is probably overly permissive
        if (internal instanceof ServerPlayer player) {
            boolean fallback = !action.opRequired || /*? if >=1.21.11 {*//*player.level().getServer().getPlayerList().isOp(player.nameAndId())*//*?} else {*/player.server.getPlayerList().isOp(player.getGameProfile())/*?}*/;
            //? if >=26.4 {
            /*// Fabric has permissions of its own now, and the library for them was given up
            int dot = action.node.indexOf('.');
            return player.checkPermission(net.minecraft.resources.Identifier.fromNamespaceAndPath(action.node.substring(0, dot), action.node.substring(dot + 1)), fallback);
            *///?} else {
            return /*? if >=1.16 {*/Permissions.check(player, action.node, fallback)/*?} else {*//*fallback*//*?}*/;
            //?}
        }
        return true;
    }

    public static class PermissionAction {
        private final String node;
        private final boolean opRequired;

        private PermissionAction(String node, boolean opRequiredDefault) {
            this.node = node;
            this.opRequired = opRequiredDefault;
        }
    }

    public static PermissionAction registerAction(String name, String description, boolean opRequiredDefault) {
        return new PermissionAction(name, opRequiredDefault);
    }

    public enum Hand {
        PRIMARY(MAIN_HAND),
        SECONDARY(OFF_HAND),
        ;

        public final InteractionHand internal;

        Hand(InteractionHand internal) {
            this.internal = internal;
        }

        public static Hand from(InteractionHand hand) {
            return switch (hand) {
                case MAIN_HAND -> PRIMARY;
                case OFF_HAND -> SECONDARY;
            };
        }
    }
}
