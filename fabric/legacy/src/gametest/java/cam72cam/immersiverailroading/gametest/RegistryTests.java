package cam72cam.immersiverailroading.gametest;

import cam72cam.immersiverailroading.library.Augment;
import cam72cam.immersiverailroading.registry.DefinitionManager;
import cam72cam.immersiverailroading.gametest.framework.FabricGameTest;
import cam72cam.immersiverailroading.gametest.framework.GameTest;
import cam72cam.immersiverailroading.gametest.framework.GameTestHelper;
import net.minecraft.util.Identifier;

/** Everything that has to be there after the game has been started */
public class RegistryTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void contentIsRegistered(GameTestHelper helper) {
        for (String block : new String[]{"block_rail", "block_rail_gag", "block_rail_preview", "multiblock"}) {
            Identifier id = new Identifier("immersiverailroading", block);
            Site.check(net.minecraft.block.Block.REGISTRY.containsKey(id), "Missing block " + id);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void definitionsAreLoaded(GameTestHelper helper) {
        Site.check(DefinitionManager.getDefinitions().size() > 50, "Only " + DefinitionManager.getDefinitions().size() + " stock definitions");
        Site.check(!DefinitionManager.getTracks().isEmpty(), "No tracks");
        helper.succeed();
    }

    /** Also on a dedicated server, where only English is known */
    @GameTest(template = EMPTY_STRUCTURE)
    public void textsAreKnown(GameTestHelper helper) {
        Site.check(Augment.DETECTOR.toString().equals("Detector"), "It is called " + Augment.DETECTOR);
        helper.succeed();
    }
}
