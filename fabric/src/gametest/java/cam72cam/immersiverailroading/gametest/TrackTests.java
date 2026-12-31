package cam72cam.immersiverailroading.gametest;

import cam72cam.immersiverailroading.library.TrackItems;
import cam72cam.immersiverailroading.tile.TileRail;
import cam72cam.immersiverailroading.tile.TileRailBase;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.item.ItemStack;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Building, breaking and saving of all kinds of track */
public class TrackTests implements FabricGameTest {
    private static void place(GameTestHelper helper, TrackItems type, int length, int minimum) {
        Site site = new Site(helper, 45, 45);
        site.track(0, 0, s -> {
            s.type = type;
            s.length = length;
            if (type != TrackItems.CROSSING) {
                s.railBedFill = new ItemStack(Items.DIRT.getDefaultInstance());
            }
        });
        int count = site.countRails(-10, 45, -45, 45);
        Site.check(count >= minimum, type.name() + ": only " + count + " rail blocks");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void straight(GameTestHelper helper) {
        place(helper, TrackItems.STRAIGHT, 20, 60);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void crossing(GameTestHelper helper) {
        place(helper, TrackItems.CROSSING, 3, 9);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void slope(GameTestHelper helper) {
        place(helper, TrackItems.SLOPE, 20, 60);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void turn(GameTestHelper helper) {
        place(helper, TrackItems.TURN, 20, 60);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void turnV2(GameTestHelper helper) {
        place(helper, TrackItems.TURN_V2, 20, 60);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void cubicParabola(GameTestHelper helper) {
        place(helper, TrackItems.CUBICPARABOLA, 20, 10);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void switches(GameTestHelper helper) {
        place(helper, TrackItems.SWITCH, 20, 80);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void turntable(GameTestHelper helper) {
        place(helper, TrackItems.TURNTABLE, 10, 200);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void transferTable(GameTestHelper helper) {
        place(helper, TrackItems.TRANSFERTABLE, 10, 20);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void custom(GameTestHelper helper) {
        place(helper, TrackItems.CUSTOM, 20, 10);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void breaksCompletely(GameTestHelper helper) {
        Site site = new Site(helper, 30, 5);
        site.track(0, 0, s -> s.length = 15);
        Site.check(site.rail(7, 1, 0) != null, "No rail");
        Site.check(site.player.gameMode.destroyBlock(site.ground.offset(7, 1, 0)), "Not broken");
        helper.succeedWhen(() -> {
            int count = site.countRails(-10, 30, -5, 5);
            Site.check(count == 0, count + " rail blocks are left");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void survivesSaving(GameTestHelper helper) {
        Site site = new Site(helper, 30, 5);
        site.track(0, 0, s -> s.length = 15);
        TileRailBase any = site.rail(7, 1, 0);
        Site.check(any != null, "No rail");
        TileRail parent = any instanceof TileRail rail ? rail : any.getParentTile();

        BlockEntity internal = parent.internal;
        CompoundTag data = internal./*? if >=1.20.5 {*/saveWithFullMetadata(site.level.registryAccess())/*?} else if >=1.18 {*//*saveWithFullMetadata()*//*?} else {*//*save(new CompoundTag())*//*?}*/;
        BlockEntity loaded = BlockEntity.loadStatic(/*? if >=1.17 {*/internal.getBlockPos(), /*?}*//*? if >=1.16 {*/internal.getBlockState(), /*?}*/data/*? if >=1.20.5 {*/, site.level.registryAccess()/*?}*/);
        Site.check(loaded != null, "Not loaded");
        site.level.setBlockEntity(/*? if <1.17 {*//*internal.getBlockPos(), *//*?}*/loaded);

        TileRail again = site.world.getBlockEntity(new Vec3i(internal.getBlockPos()), TileRail.class);
        Site.check(again != null && again != parent, "Has not been replaced");
        Site.check(again.info.settings.length == 15 && again.info.uniqueID.equals(parent.info.uniqueID), "Differs: " + again.info.uniqueID);
        helper.succeed();
    }
}
