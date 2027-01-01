package cam72cam.immersiverailroading.net;

import cam72cam.immersiverailroading.IRItems;
import cam72cam.immersiverailroading.entity.EntityRollingStock;
import cam72cam.immersiverailroading.items.ItemWirelessRemoteControl;
import cam72cam.mod.entity.Entity;
import cam72cam.mod.entity.Player;
import cam72cam.mod.item.CustomItem;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.math.Vec3i;

import java.util.UUID;

/** What the server checks before it does what a client asks for, as the client may be a modified one */
public class PacketChecks {
	/** More than players can reach, as they or the stock may have moved since the GUI was opened */
	private static final double REACH = 16;

	/** Check this before asking for the block, which would load its chunk */
	public static boolean isNear(Player player, Vec3i pos) {
		return pos != null && player.getPosition().distanceTo(new Vec3d(pos).add(0.5, 0.5, 0.5)) <= REACH;
	}

	public static boolean isNear(Player player, EntityRollingStock stock) {
		if (stock == null) {
			return false;
		}
		Entity riding = player.getRiding();
		if (riding != null && riding.getUUID().equals(stock.getUUID())) {
			return true;
		}
		return player.getPosition().distanceTo(stock.getPosition()) <= stock.getDefinition().getLength(stock.gauge) / 2 + REACH;
	}

	/** Many packets come from the GUI of an item, which has to be still there */
	public static boolean isHolding(Player player, CustomItem item) {
		return player.getHeldItem(Player.Hand.PRIMARY).is(item) || player.getHeldItem(Player.Hand.SECONDARY).is(item);
	}

	/** The remote control works from any distance, but only for the locomotive that it is linked to */
	public static boolean isRemoteControlling(Player player, UUID loco) {
		ItemStack held = player.getHeldItem(Player.Hand.SECONDARY);
		return loco != null && held.is(IRItems.ITEM_WIRELESS_REMOTECONTROL) && loco.equals(new ItemWirelessRemoteControl.Data(held).linked);
	}
}
