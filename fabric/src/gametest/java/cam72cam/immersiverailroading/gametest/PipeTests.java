package cam72cam.immersiverailroading.gametest;

import cam72cam.immersiverailroading.IRItems;
import cam72cam.immersiverailroading.entity.FreightTank;
import cam72cam.immersiverailroading.library.Augment;
import cam72cam.immersiverailroading.tile.TileRailBase;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
//? if >=1.17 {
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
//?}

/** Fluids between wagons and the tanks and pipes of other mods, which only know the interfaces of Fabric */
public class PipeTests implements FabricGameTest {
    private static final int X = 25;

    //? if >=1.17 {
    private static final Map<BlockPos, Tank> TANKS = new ConcurrentHashMap<>();

    static {
        // A block without a tank gets one for these tests
        FluidStorage.SIDED.registerForBlocks((level, pos, state, be, side) -> TANKS.get(pos), Blocks.SPONGE);
    }

    private static class Tank extends SingleVariantStorage<FluidVariant> {
        @Override
        protected FluidVariant getBlankVariant() {
            return FluidVariant.blank();
        }

        @Override
        protected long getCapacity(FluidVariant variant) {
            return 8 * FluidConstants.BUCKET;
        }
    }

    private static Tank tank(Site site, int buckets) {
        Tank tank = new Tank();
        tank.variant = buckets == 0 ? FluidVariant.blank() : FluidVariant.of(Fluids.WATER);
        tank.amount = buckets * FluidConstants.BUCKET;
        BlockPos pos = site.ground.offset(X, 0, 0);
        TANKS.put(pos, tank);
        site.level.setBlockAndUpdate(pos, Blocks.SPONGE.defaultBlockState());
        return tank;
    }
    //?}

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void wagonsUseTanksOfOtherMods(GameTestHelper helper) {
        //? if >=1.17 {
        Site site = new Site(helper, 60, 5);
        site.track(0, 0, s -> s.length = 50);
        TileRailBase rail = AugmentTests.augment(helper, site, X, Augment.FLUID_LOADER);
        FreightTank wagon = site.stock(IRItems.ITEM_ROLLING_STOCK, AugmentTests.TANK, FreightTank.class, X, 0);
        Tank tank = tank(site, 5);
        helper.runAfterDelay(120, () -> {
            Site.check(tank.amount == 0 && wagon.theTank.getContents().getAmount() == 5000,
                    "Loaded " + wagon.theTank.getContents().getAmount() + " mB, left " + tank.amount);
            rail.setAugment(Augment.FLUID_UNLOADER);
        });
        helper.runAfterDelay(300, () -> {
            Site.check(tank.amount == 5 * FluidConstants.BUCKET && wagon.theTank.getContents().getAmount() == 0,
                    "Unloaded " + tank.amount + ", left " + wagon.theTank.getContents().getAmount() + " mB");
            helper.succeed();
        });
        //?} else {
        /*helper.succeed();
        *///?}
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void pipesUseTheTrack(GameTestHelper helper) {
        //? if >=1.17 {
        Site site = new Site(helper, 60, 5);
        site.track(0, 0, s -> s.length = 50);
        BlockPos pos = site.ground.offset(X, 1, 0);
        Site.check(FluidStorage.SIDED.find(site.level, pos, Direction.DOWN) == null, "Plain track has a tank");
        TileRailBase rail = AugmentTests.augment(helper, site, X, Augment.FLUID_LOADER);
        FreightTank wagon = site.stock(IRItems.ITEM_ROLLING_STOCK, AugmentTests.TANK, FreightTank.class, X, 0);
        FluidVariant water = FluidVariant.of(Fluids.WATER);
        Storage<FluidVariant> track = FluidStorage.SIDED.find(site.level, pos, Direction.DOWN);
        Site.check(track != null, "No tank below the track");
        try (Transaction transaction = Transaction.openOuter()) {
            Site.check(track.insert(water, FluidConstants.BUCKET, transaction) > 0, "Takes nothing");
        }
        try (Transaction transaction = Transaction.openOuter()) {
            Site.check(track.extract(water, FluidConstants.BUCKET, transaction) == 0, "Kept what was taken back");
        }
        long[] inserted = new long[1];
        try (Transaction transaction = Transaction.openOuter()) {
            inserted[0] = track.insert(water, FluidConstants.BUCKET, transaction);
            transaction.commit();
        }
        helper.runAfterDelay(60, () -> {
            Site.check(inserted[0] > 0 && wagon.theTank.getContents().getAmount() == inserted[0] * 1000 / FluidConstants.BUCKET,
                    "Inserted " + inserted[0] + ", the wagon has " + wagon.theTank.getContents().getAmount() + " mB");
            rail.setAugment(Augment.FLUID_UNLOADER);
        });
        helper.runAfterDelay(120, () -> {
            try (Transaction transaction = Transaction.openOuter()) {
                long extracted = FluidStorage.SIDED.find(site.level, pos, Direction.DOWN).extract(water, FluidConstants.BUCKET, transaction);
                transaction.commit();
                Site.check(extracted == inserted[0], "Inserted " + inserted[0] + ", extracted " + extracted);
            }
            helper.succeed();
        });
        //?} else {
        /*helper.succeed();
        *///?}
    }
}
