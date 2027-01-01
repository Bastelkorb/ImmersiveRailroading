package cam72cam.mod.gui;

import cam72cam.mod.net.Packet;
import cam72cam.mod.serialization.TagField;

/** Tells the client which container the server has opened for it */
class OpenContainerPacket extends Packet {
    @TagField
    private int gui;
    @TagField
    private int syncId;
    @TagField
    private int entityIDorX;
    @TagField
    private int y;
    @TagField
    private int z;

    public OpenContainerPacket() {
    }

    OpenContainerPacket(int gui, int syncId, int entityIDorX, int y, int z) {
        this.gui = gui;
        this.syncId = syncId;
        this.entityIDorX = entityIDorX;
        this.y = y;
        this.z = z;
    }

    @Override
    protected void handle() {
        GuiRegistry.openOnClient(gui, syncId, getPlayer(), entityIDorX, y, z);
    }
}
