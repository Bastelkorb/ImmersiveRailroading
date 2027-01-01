package cam72cam.mod.input;

import net.minecraft.client.gui.screen.Screen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/**
 * Utility class to interact with the system clipboard.
 */
@Environment(EnvType.CLIENT)
public class Clipboard {
    /**
     * Retrieves the current text content of the system clipboard.
     *
     * @return the clipboard string, or {@code ""} if the clipboard is empty or inaccessible
     */
    public static String getClipboard() {
        return Screen.getClipboard();
    }

    /**
     * Sets the system clipboard to the given text.
     *
     * @param newText the text to place on the clipboard
     */
    public static void setClipboard(String newText) {
        Screen.setClipboard(newText);
    }
}