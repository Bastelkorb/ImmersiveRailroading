package cam72cam.immersiverailroading.thirdparty;

import cam72cam.mod.platform.Platform;
import cam72cam.immersiverailroading.ImmersiveRailroading;
import cam72cam.mod.ModEvent;

public class CompatLoader {
	public static Object invokeStatic(String modID, String cname, String method, Object ...objects) {
		if (Platform.isModLoaded(modID)) {
			try {
				Class<?> cls = Class.forName(cname);
				return cls.getMethod(method).invoke(null, objects);
			} catch (Exception ex) {
				ImmersiveRailroading.catching(ex);
			}
		}
		return null;
	}

    public static boolean openWiki() {
		return false;
    }

	public static void common(ModEvent event) {
		switch (event) {
			case CONSTRUCT:
				// TODO 1.17.1 Legacy.registerBlocks();
				break;
			case INITIALIZE:
				break;
			case SETUP:
				invokeStatic("computercraft", "cam72cam.immersiverailroading.thirdparty.ComputerCraft", "init");
				break;
			case FINALIZE:
				break;
			case START:
				break;
			case RELOAD:
				break;
		}
	}
}
