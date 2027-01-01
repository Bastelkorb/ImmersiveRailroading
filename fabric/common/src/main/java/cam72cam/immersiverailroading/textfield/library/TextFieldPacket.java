package cam72cam.immersiverailroading.textfield.library;

import cam72cam.immersiverailroading.ImmersiveRailroading;
import cam72cam.immersiverailroading.entity.EntityRollingStock;
import cam72cam.immersiverailroading.entity.EntityScriptableRollingStock;
import cam72cam.immersiverailroading.library.Permissions;
import cam72cam.immersiverailroading.net.PacketChecks;
import cam72cam.immersiverailroading.textfield.TextFieldConfig;
import cam72cam.mod.net.Packet;
import cam72cam.mod.serialization.TagField;

public class TextFieldPacket extends Packet {
    @TagField
    private EntityRollingStock stock;
    @TagField
    private TextFieldConfig config;

    public TextFieldPacket() {}

    public TextFieldPacket(EntityRollingStock stock, TextFieldConfig config) {
        this.stock = stock;
        this.config = config;
    }

    @Override
    protected void handle() {
        if (!(stock instanceof EntityScriptableRollingStock) || config == null
                || !getPlayer().hasPermission(Permissions.LOCOMOTIVE_CONTROL) || !PacketChecks.isNear(getPlayer(), stock)) {
            return;
        }

        EntityScriptableRollingStock scriptableStock = (EntityScriptableRollingStock) stock;

        TextFieldConfig current = scriptableStock.textFields.get(config.getObject());
        if (current == null) {
            return;
        }

        TextFieldConfig changed = current.withChanges(config, stock);
        if (changed == null) {
            ImmersiveRailroading.warn("Ignoring invalid values for %s of %s", config.getObject(), stock.getDefinitionID());
        } else {
            // Scripts keep the object
            current.copyChanges(changed);
            scriptableStock.rememberUniqueText(current);
            scriptableStock.initTextField(current);
            current.markDirty(true);
        }

        // The client has already changed its own copies while the player was typing, also those of other vehicles
        scriptableStock.mapTrain(scriptableStock, false, car -> {
            for (TextFieldConfig field : ((EntityScriptableRollingStock) car).textFields.values()) {
                new TextFieldClientPacket(car, field).sendToPlayer(getPlayer());
            }
        });
    }
}
