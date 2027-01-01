package cam72cam.immersiverailroading.net;

import cam72cam.immersiverailroading.IRItems;
import cam72cam.immersiverailroading.ImmersiveRailroading;
import cam72cam.immersiverailroading.items.ItemPlate;
import cam72cam.immersiverailroading.items.ItemRollingStock;
import cam72cam.immersiverailroading.items.ItemRollingStockComponent;
import cam72cam.immersiverailroading.library.CraftingMachineMode;
import cam72cam.immersiverailroading.library.CraftingType;
import cam72cam.immersiverailroading.library.Permissions;
import cam72cam.immersiverailroading.multiblock.CastingMultiblock;
import cam72cam.immersiverailroading.multiblock.PlateRollerMultiblock;
import cam72cam.immersiverailroading.tile.TileMultiblock;
import cam72cam.immersiverailroading.util.ItemCastingCost;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.net.Packet;
import cam72cam.mod.serialization.TagField;

public class MultiblockSelectCraftPacket extends Packet {
	@TagField
	private Vec3i pos;
	@TagField
	private ItemStack stack;
	@TagField
	private CraftingMachineMode mode;

	public MultiblockSelectCraftPacket() { }

	public MultiblockSelectCraftPacket(Vec3i tilePreviewPos, ItemStack selected, CraftingMachineMode mode) {
		this.pos = tilePreviewPos;
		this.stack = selected;
		this.mode = mode;
	}

	@Override
	public void handle() {
		if (mode == null || !getPlayer().hasPermission(Permissions.MACHINIST) || !PacketChecks.isNear(getPlayer(), pos)) {
			return;
		}
		TileMultiblock tile = getWorld().getBlockEntity(pos, TileMultiblock.class);
		if (tile == null) {
			ImmersiveRailroading.warn("Got invalid craft update packet at %s", pos);
			return;
		}
		ItemStack checked = check(tile, stack);
		if (checked == null) {
			ImmersiveRailroading.warn("Ignoring an item that the machine at %s can not make", pos);
			return;
		}
		tile.setCraftItem(checked);
		tile.setCraftMode(mode);
	}

	/**
	 * The plate roller and the casting basin make whatever is set here
	 *
	 * @return The item with the values of the GUI, or null if the machine does not make it
	 */
	private static ItemStack check(TileMultiblock tile, ItemStack wanted) {
		if (wanted == null || wanted.isEmpty()) {
			return ItemStack.EMPTY;
		}
		ItemStack item = wanted.copy();
		if (PlateRollerMultiblock.NAME.equals(tile.getName())) {
			if (!item.is(IRItems.ITEM_PLATE)) {
				return null;
			}
			ItemPlate.Data data = new ItemPlate.Data(item);
			item.setCount(data.type.platesPerBlock(data.gauge));
			return item;
		}
		if (CastingMultiblock.NAME.equals(tile.getName())) {
			item.setCount(1);
			if (item.is(IRItems.ITEM_ROLLING_STOCK)) {
				return new ItemRollingStock.Data(item).def == null ? null : item;
			}
			if (item.is(IRItems.ITEM_ROLLING_STOCK_COMPONENT)) {
				ItemRollingStockComponent.Data data = new ItemRollingStockComponent.Data(item);
				if (data.def == null || !data.def.getItemComponents().contains(data.componentType) || !data.componentType.crafting.isCasting()) {
					return null;
				}
				data.rawCast = data.componentType.crafting == CraftingType.CASTING_HAMMER;
				data.write();
				return item;
			}
			return ItemCastingCost.getCastCost(item.copy()) == ItemCastingCost.BAD_CAST_COST ? null : item;
		}
		return null;
	}
}
