package cam72cam.immersiverailroading.gametest;

import cam72cam.immersiverailroading.IRItems;
import cam72cam.immersiverailroading.entity.EntityCoupleableRollingStock.CouplerType;
import cam72cam.immersiverailroading.entity.EntityScriptableRollingStock;
import cam72cam.immersiverailroading.entity.LocomotiveDiesel;
import cam72cam.immersiverailroading.library.KeyTypes;
import cam72cam.immersiverailroading.registry.EntityRollingStockDefinition;
import cam72cam.immersiverailroading.script.sound.SoundConfig;
import cam72cam.immersiverailroading.textfield.TextFieldConfig;
import cam72cam.mod.entity.Player;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.model.mesh.ModelGroup;
import cam72cam.immersiverailroading.gametest.framework.FabricGameTest;
import cam72cam.immersiverailroading.gametest.framework.GameTest;
import cam72cam.immersiverailroading.gametest.framework.GameTestHelper;
import net.minecraft.block.Blocks;
import org.luaj.vm2.Globals;

import java.util.List;
import java.util.Map;

/** What scripts of resource packs can do, see lua-api */
public class ScriptTests implements FabricGameTest {
    private static EntityScriptableRollingStock car(Site site, int x) {
        return site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.BOXCAR, EntityScriptableRollingStock.class, x, 0);
    }

    private static void run(EntityScriptableRollingStock stock, String script) {
        stock.getGlobals().load(script, "test").call();
    }

    private static void value(EntityScriptableRollingStock stock, String name, String expected) {
        String value = stock.getGlobals().get(name).tojstring();
        Site.check(value.equals(expected), stock.getDefinitionID() + ": " + name + " is " + value + " instead of " + expected);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void scriptsWriteTexts(GameTestHelper helper) {
        Site site = new Site(helper, 60, 5);
        site.track(0, 0, s -> s.length = 50);
        EntityScriptableRollingStock car = car(site, 25);
        // None of the vehicles in the game has a field
        Map<String, ModelGroup> groups = car.getDefinition().getModel().model.getGroups();
        groups.put("TEXTFIELD_SCRIPT", groups.values().iterator().next());
        try {
            run(car, """
                    field = IR.initTextField("SCRIPT", 64, 16)
                    field.setText("Hello").setColor("#FF0000").setAlign("right").setVerticalAlign("bottom").setGap(2).setSpacing(3).setScale(0.5).setFullbright(true).setGlobal(false).update()
                    again = IR.initTextField("SCRIPT", 1, 1)
                    again.setFullbright(false)
                    missing = IR.initTextField("MISSING", 64, 16)
                    """);
        } finally {
            groups.remove("TEXTFIELD_SCRIPT");
        }
        EntityScriptableRollingStock loaded = StockTests.reload(helper, site, car, EntityScriptableRollingStock.class);
        TextFieldConfig field = loaded.textFields.get("TEXTFIELD_SCRIPT");
        Site.check(loaded.textFields.size() == 1 && field != null, "Fields " + loaded.textFields.keySet());
        Site.check(field.getText().equals("Hello") && field.getResolutionX() == 64 && field.getResolutionY() == 16, "Text " + field.getText() + ", " + field.getResolutionX() + "x" + field.getResolutionY());
        Site.check(field.getAlign() == TextFieldConfig.Align.RIGHT && field.getVerticalAlign() == TextFieldConfig.VerticalAlign.BOTTOM, "Alignment " + field.getAlign() + " " + field.getVerticalAlign());
        Site.check(field.getGap() == 2 && field.getOffset() == 3 && field.getScale() == 0.5f && !field.isFullbright() && !field.isSelectable(), "Gap " + field.getGap() + ", spacing " + field.getOffset() + ", scale " + field.getScale());
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void scriptsPlaySounds(GameTestHelper helper) {
        Site site = new Site(helper, 60, 5);
        site.track(0, 0, s -> s.length = 50);
        EntityScriptableRollingStock car = car(site, 25);
        run(car, """
                IR.playSound("sounds/conductor_whistle.ogg", vec.new(0, 1, 0), 0.5)
                IR.playSound("sounds/conductor_whistle.ogg")
                IR.playSound("sounds/does_not_exist.ogg", vec.new(0, 1, 0), 0.5)
                sound = IR.initSound("immersiverailroading:sounds/conductor_whistle.ogg", true, 30)
                sound:setVolume(0.5):setPitch(1.5):setPosition(vec.new(1, 2, 3)):setVelocity():play()
                """);
        Site.check(car.sounds.size() == 1, "Sounds " + car.sounds.keySet());
        SoundConfig sound = car.sounds.get("immersiverailroading:sounds/conductor_whistle.ogg");
        Site.check(sound.repeats && sound.distance == 30 && sound.volume == 0.5f && sound.pitch == 1.5f && sound.pos.equals(new Vec3d(1, 2, 3)), "Repeats " + sound.repeats + ", distance " + sound.distance + ", volume " + sound.volume + ", pitch " + sound.pitch + ", at " + sound.pos);
        Site.check(sound.isPlaying, "Does not play");
        run(car, "sound:stop()");
        Site.check(!sound.isPlaying, "Does not stop");
        run(car, "IR.initSound(\"immersiverailroading:sounds/conductor_whistle.ogg\"):play(vec.new(4, 5, 6))");
        Site.check(car.sounds.size() == 1 && sound.isPlaying && sound.pos.equals(new Vec3d(4, 5, 6)), "Another sound");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void scriptsReceiveEvents(GameTestHelper helper) {
        Site site = new Site(helper, 100, 5);
        site.track(0, 0, s -> s.length = 90);
        LocomotiveDiesel loco = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.DIESEL, LocomotiveDiesel.class, 60, 0);
        EntityScriptableRollingStock middle = car(site, 40);
        EntityScriptableRollingStock last = car(site, 20);
        EntityScriptableRollingStock[] all = {loco, middle, last};
        String listen = """
                log = ""
                function listen(name)
                    Events.registerEvent(name, function(a, b, c) log = log .. name .. "(" .. tostring(a) .. "," .. tostring(b) .. "," .. tostring(c) .. ")" end)
                end
                listen("own") listen("onControlGroupChange") listen("onKeyPress")
                """;
        for (EntityScriptableRollingStock stock : all) {
            run(stock, listen);
        }

        // Without a train
        run(loco, "assert(IR.getCoupled(\"front\") == nil and IR.getCoupled(\"back\") == nil) assert(#IR.getTrain() == 1) Events.triggerCouplerEvent(\"own\", \"back\", 1)");
        TextFieldTests.couple(middle, loco);
        last.setCoupledUUID(CouplerType.FRONT, middle.getUUID());
        middle.setCoupledUUID(CouplerType.BACK, last.getUUID());
        Site.check(loco.getTrain().size() == 3, "Train of " + loco.getTrain().size());

        Site.check(loco.getTrain(false).size() == 3, "Coupled are " + loco.getTrain(false).size());
        run(loco, "Events.triggerEvent(\"own\", 1, \"two\", true)");
        for (EntityScriptableRollingStock stock : all) {
            value(stock, "log", "own(1,two,true)");
            run(stock, "log = \"\"");
        }
        run(loco, "Events.triggerCouplerEvent(\"own\", \"back\", 2) Events.triggerCouplerEvent(\"own\", \"front\", 3) Events.triggerEvent(\"onTick\")");
        value(loco, "log", "");
        value(middle, "log", "own(2,nil,nil)");
        value(last, "log", "");

        run(middle, "IR.setTag(\"wagon\")");
        run(loco, """
                local car = IR.getCoupled("back")
                assert(car.tag == "wagon" and car.defID == "%s" and car.coupler == "BACK", car.tag .. car.defID .. car.coupler)
                assert(car.uuid == "%s")
                for _, train in ipairs({IR.getTrain(), IR.getTrainConsist()}) do
                    assert(#train == 3, "Train of " .. #train)
                end
                assert(IR.getPaint() == nil or type(IR.getPaint()) == "string")
                """.replaceFirst("%s", middle.getDefinitionID()).replaceFirst("%s", middle.getUUID().toString()));

        loco.setControlPosition("OWN", 0.5f);
        value(loco, "log", "onControlGroupChange(OWN,0.5,nil)");
        run(loco, "log = \"\"");
        // Locomotives only tell about keys that they have no use for
        run(middle, "log = \"\"");
        Player player = new Player(site.player);
        PacketTests.withoutPermission(site, "LOCOMOTIVE_CONTROL", () -> middle.handleKeyPress(player, KeyTypes.BELL, false));
        middle.handleKeyPress(player, KeyTypes.BELL, false);
        value(middle, "log", "onKeyPress(BELL,false,nil)onKeyPress(BELL,true,nil)");
        helper.succeed();
    }

    /** Each tick and later on, but only when the definition has a script */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void scriptsRunEachTick(GameTestHelper helper) {
        Site site = new Site(helper, 100, 5);
        site.track(0, 0, s -> s.length = 90);
        EntityScriptableRollingStock without = car(site, 20);
        EntityScriptableRollingStock with = car(site, 60);
        without.onTick();
        EntityRollingStockDefinition definition = with.getDefinition();
        List<String> before = definition.addScripts;
        definition.addScripts = List.of("test.lua");
        try {
            with.onTick();
        } finally {
            definition.addScripts = before;
        }
        for (EntityScriptableRollingStock car : new EntityScriptableRollingStock[]{without, with}) {
            run(car, """
                    ticks = 0
                    Events.registerEvent("onTick", function() ticks = ticks + 1 end)
                    wait(2, function() waited = ticks end)
                    """);
        }
        int age = with.getTickCount();
        long start = site.world.getTicks();
        // How soon the world starts to tick a new car depends on the load of the computer
        helper.succeedWhen(() -> {
            Globals globals = with.getGlobals();
            int ticks = with.getTickCount() - age;
            Site.check(ticks > 45 && Math.abs(globals.get("ticks").toint() - ticks) <= 1, "Called " + globals.get("ticks") + " times in " + ticks + " ticks of the car and " + (site.world.getTicks() - start) + " of the world");
            Site.check(Math.abs(globals.get("waited").toint() - 40) < 3, "Waits " + globals.get("waited") + " ticks");
            value(without, "ticks", "0");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void scriptsReadTheWorld(GameTestHelper helper) {
        Site site = new Site(helper, 60, 20);
        site.track(0, 0, s -> s.length = 50);
        EntityScriptableRollingStock car = car(site, 25);
        site.level.setBlockState(site.ground.add(10, 3, 3), Blocks.GLOWSTONE.getDefaultState());
        site.level.setBlockState(site.ground.add(20, 1, 3), Blocks.SNOW.getDefaultState());
        helper.runAfterDelay(20, () -> {
            Vec3i pos = new Vec3i(site.ground);
            run(car, "x, y, z = " + pos.x + ", " + pos.y + ", " + pos.z + "\n" + """
                    block = World.getBlock(vec.new(x + 20, y + 1, z + 3))
                    air = World.getBlock(vec.new(x + 20, y + 4, z + 3))
                    snow = World.getSnowLevelAt(vec.new(x + 20, y + 1, z + 3))
                    lamp = World.getBlockLightAt(vec.new(x + 10, y + 4, z + 3))
                    dark = World.getBlockLightAt(vec.new(x + 40, y + 4, z + 3))
                    assert(World.isSkyVisible(vec.new(x, y + 9, z)) and not World.isSkyVisible(vec.new(x, y - 1, z)))
                    assert(World.getSkyLightAt(vec.new(x, y + 9, z)) == 1, "sky " .. World.getSkyLightAt(vec.new(x, y + 9, z)))
                    dimension = World.getDimension()
                    time = World.getTime()
                    ticks = World.getTicks()
                    celsius = World.getTemperatureCelsius(vec.new(x, y, z))
                    biome = World.getBiomeTemperature(vec.new(x, y, z))
                    assert(type(World.isRainingAt(vec.new(x, y + 9, z))) == "boolean" and type(World.isSnowingAt(vec.new(x, y + 9, z))) == "boolean")
                    """);
            Globals globals = car.getGlobals();
            value(car, "block", site.world.getItemStack(pos.add(20, 1, 3)).getDisplayName());
            Site.check(!globals.get("block").tojstring().equals(globals.get("air").tojstring()), "Block " + globals.get("block") + ", air " + globals.get("air"));
            value(car, "snow", "8");
            Site.check(globals.get("lamp").todouble() > 0.9 && globals.get("dark").todouble() == 0, "Light " + globals.get("lamp") + " " + globals.get("dark"));
            value(car, "ticks", String.valueOf(site.world.getTicks()));
            value(car, "time", String.valueOf(site.world.getTime()));
            Site.check(globals.get("dimension").tojstring().equals(String.valueOf(site.world.getId())), "Dimension " + globals.get("dimension"));
            Site.check(Math.abs(globals.get("celsius").todouble() - site.world.getTemperature(pos)) < 0.01 && Math.abs(globals.get("celsius").todouble() - 7.088 - 13.6485 * globals.get("biome").todouble()) < 0.01, "Temperature " + globals.get("celsius") + ", " + globals.get("biome"));
            helper.succeed();
        });
    }
}
