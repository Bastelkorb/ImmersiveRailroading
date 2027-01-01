package cam72cam.mod.entity;

import net.legacyfabric.fabric.api.permission.v1.PermissionsApiHolder;
import net.minecraft.entity.player.ServerPlayerEntity;
import cam72cam.mod.item.ClickResult;
import cam72cam.mod.item.IInventory;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.text.PlayerMessage;
import cam72cam.mod.util.Facing;
import net.minecraft.entity.player.PlayerEntity;

/** Wrapper around EntityPlayer */
public class Player extends Entity {
    public final PlayerEntity internal;

    public Player(PlayerEntity player) {
        super(player);
        this.internal = player;
    }

    public ItemStack getHeldItem(Hand hand) {
        return new ItemStack(internal.getStackInHand(hand.internal));
    }

    public void sendMessage(PlayerMessage o) {
        internal.sendMessage(o.internal);
    }

    public void sendActionBarMessage(PlayerMessage o){
        internal.sendMessage(o.internal, true);
    }

    public boolean isCrouching() {
        return internal.isSneaking();
    }

    public boolean isCreative() {
        return internal.isCreative();
    }

    @Deprecated
    public float getYawHead() {
        return internal.headYaw;
    }

    public void setHeldItem(Hand hand, ItemStack stack) {
        internal.equipStack(hand.internal, stack.internal);
    }

    public int getFoodLevel() {
        return internal.getHungerManager().getFoodLevel() + (int)(internal.getHungerManager().getSaturationLevel());
    }

    public void useFood(int i) {
        internal.addExhaustion(i);
    }

    public IInventory getInventory() {
        return IInventory.from(internal.inventory);
    }

    /** Force the player to click a block */
    public ClickResult clickBlock(Hand hand, Vec3i pos, Vec3d hit) {
        return ClickResult.from(getHeldItem(hand).internal.use(internal, getWorld().internal, pos.internal(), hand.internal, Facing.DOWN.internal, (float) hit.x, (float) hit.y, (float) hit.z));
    }

    /** What direction the player is trying to move and how fast */
    public Vec3d getMovementInput() {
        return new Vec3d(internal.sidewaysSpeed, internal.forwardSpeed, internal.field_16513).scale(internal.isSprinting() ? 0.4 : 0.2);
    }

    public boolean hasPermission(PermissionAction action) {
        if (internal instanceof ServerPlayerEntity) {
            ServerPlayerEntity player = (ServerPlayerEntity) internal;
            // Mods for permissions can only say yes or no here, so they can give a permission but not take it away
            return !action.opRequired || player.server.getPlayerManager().isOperator(player.getGameProfile())
                    || PermissionsApiHolder.getPlayerPermissionsApi().hasPermission(player, action.node);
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
        PRIMARY(net.minecraft.util.Hand.MAIN_HAND),
        SECONDARY(net.minecraft.util.Hand.OFF_HAND),
        ;

        public final net.minecraft.util.Hand internal;

        Hand(net.minecraft.util.Hand internal) {
            this.internal = internal;
        }

        public static Hand from(net.minecraft.util.Hand hand) {
            switch (hand) {
                case MAIN_HAND:
                    return PRIMARY;
                case OFF_HAND:
                    return SECONDARY;
                default:
                    return null;
            }
        }
    }
}
