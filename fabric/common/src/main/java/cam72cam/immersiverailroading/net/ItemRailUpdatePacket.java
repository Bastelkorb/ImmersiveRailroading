package cam72cam.immersiverailroading.net;

import cam72cam.immersiverailroading.IRItems;
import cam72cam.immersiverailroading.items.ItemTrackBlueprint;
import cam72cam.immersiverailroading.items.nbt.RailSettings;
import cam72cam.immersiverailroading.tile.TileRailPreview;
import cam72cam.mod.entity.Player;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.net.Packet;
import cam72cam.mod.serialization.TagField;

public class ItemRailUpdatePacket extends Packet {
	@TagField
	private RailSettings settings;
	@TagField
	private Vec3i pos;
	@TagField
	private int guiOpenType;
	@TagField
	public boolean unlockGuiTurnDegree;

	public ItemRailUpdatePacket() { }

	public ItemRailUpdatePacket(RailSettings settings, int guiOpenType, boolean unlockGuiTurnDegree) {
		this.settings = settings;
		this.guiOpenType = guiOpenType;
		this.unlockGuiTurnDegree = unlockGuiTurnDegree;
	}

	public ItemRailUpdatePacket(Vec3i tilePreviewPos, RailSettings settings, int guiOpenType, boolean unlockGuiTurnDegree) {
		this.pos = tilePreviewPos;
		this.settings = settings;
		this.guiOpenType = guiOpenType;
		this.unlockGuiTurnDegree = unlockGuiTurnDegree;
	}

	@Override
	public void handle() {
		if (settings == null) {
			return;
		}
		if (pos != null) {
			if (!PacketChecks.isNear(getPlayer(), pos)) {
				return;
			}
			TileRailPreview tile = this.getWorld().getBlockEntity(pos, TileRailPreview.class);
			if (tile != null) {
				ItemStack stack = tile.getItem();
				if (!isValid(settings, RailSettings.from(stack))) {
					return;
				}
				settings.write(stack);
				ItemTrackBlueprint.Data.writeTo(stack, guiOpenType, unlockGuiTurnDegree);
				tile.setItem(stack, getPlayer());
			}
		} else {
			Player player = this.getPlayer();
			ItemStack stack = player.getHeldItem(Player.Hand.PRIMARY);
			if (!stack.is(IRItems.ITEM_TRACK_BLUEPRINT) || !isValid(settings, RailSettings.from(stack))) {
				return;
			}
			settings.write(stack);
			ItemTrackBlueprint.Data.writeTo(stack, guiOpenType, unlockGuiTurnDegree);
			player.setHeldItem(Player.Hand.PRIMARY, stack);
		}
	}

	/** Endless tracks would stop the server. The limits are those of the GUI, older values of the item may stay. */
	private static boolean isValid(RailSettings wanted, RailSettings current) {
		return wanted.gauge != null && wanted.track != null && wanted.type != null && wanted.pickType != null
				&& wanted.smoothing != null && wanted.direction != null && wanted.trackFaceTransSetting != null
				&& wanted.nearPointData != null && wanted.farPointData != null
				&& wanted.rollAndOffsetInfo != null && wanted.pickRollAndOffsetInfo != null
				&& wanted.railBed != null && wanted.railBedFill != null
				&& isValid(wanted.length, current.length, 1, 1000)
				&& isValid(wanted.degrees, current.degrees, 0, 360)
				&& isValid(wanted.curvosity, current.curvosity, 0, 10)
				&& isValid(wanted.nearPointData.radius(), current.nearPointData.radius(), 0, 1000)
				&& isValid(wanted.farPointData.radius(), current.farPointData.radius(), 0, 1000)
				&& isValid(wanted.transfertableEntryCount, current.transfertableEntryCount, 1, 71)
				&& isValid(wanted.transfertableEntrySpacing, current.transfertableEntrySpacing, 1, 15);
	}

	private static boolean isValid(float wanted, float current, float min, float max) {
		return wanted == current || wanted >= min && wanted <= max;
	}
}
