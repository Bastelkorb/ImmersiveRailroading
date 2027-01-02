package cam72cam.immersiverailroading.gametest;

import cam72cam.immersiverailroading.Config;
import cam72cam.immersiverailroading.ConfigGraphics;
import cam72cam.immersiverailroading.IRItems;
import cam72cam.immersiverailroading.entity.EntityRollingStock;
import cam72cam.immersiverailroading.entity.LocomotiveDiesel;
import cam72cam.immersiverailroading.items.ItemWirelessRemoteControl;
import cam72cam.immersiverailroading.library.ModelComponentType;
import cam72cam.immersiverailroading.library.ScrollMode;
import cam72cam.immersiverailroading.model.part.Control;
import cam72cam.immersiverailroading.remote_control.WirelessRemoteControlClient;
import cam72cam.mod.entity.Player;
import cam72cam.mod.event.ClientEvents;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.world.World;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/** Keys, levers in the cab and the remote control, from the input of the player to the locomotive on the server */
public class InputScenario {
    private static final Logger LOGGER = LogManager.getLogger("InputScenario");
    private static final Set<String> HELD = ConcurrentHashMap.newKeySet();
    private static final List<ModelComponentType> LEVERS = List.of(ModelComponentType.THROTTLE_X, ModelComponentType.REVERSER_X,
            ModelComponentType.TRAIN_BRAKE_X, ModelComponentType.INDEPENDENT_BRAKE_X);

    private final ClientScenario game;
    private final Minecraft mc = Minecraft.getInstance();
    private LocomotiveDiesel loco;

    InputScenario(ClientScenario game) {
        this.game = game;
    }

    /** Asked by MixinKeyboard */
    public static boolean isHeld(String key) {
        return HELD.contains(key);
    }

    void run() throws Exception {
        game.look(20, 3, -708, 0, 20);
        game.server(site -> {
            Config.ConfigBalance.FuelRequired = false;
            // Too far away for the chunks around the spawn, they are always loaded and up to 1.17 the spawn is anywhere within 256 blocks
            site.track(0, -700, s -> s.length = 60);
            return null;
        });
        game.server(site -> loco = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.DIESEL, LocomotiveDiesel.class, 25, -700));
        ClientScenario.sleep(4000);
        game.step("keys", this::keys);
        game.step("levers", this::levers);
        game.step("remote control", this::remote);
        new MenuScenario(game).run();
    }

    private void keys() throws Exception {
        game.server(site -> site.player.startRiding(loco.internal, true/*? if >=1.21.11 {*//*, true*//*?}*/));
        game.waitFor("riding", 10, () -> mc.player.getVehicle() != null);
        ClientScenario.sleep(500);
        boolean linked = Config.ImmersionConfig.disableIndependentThrottle;
        try {
            // Throttle and reverser on the same keys, as it is set by default
            Config.ImmersionConfig.disableIndependentThrottle = true;
            reset();
            hold("increase_throttle", l -> l.getThrottle() > 0.3 && l.getReverser() > 0);
            hold("decrease_throttle", l -> l.getThrottle() > 0.3 && l.getReverser() < 0);
            hold("zero_throttle", l -> l.getThrottle() == 0);
            Config.ImmersionConfig.disableIndependentThrottle = false;
            allKeys();
        } finally {
            Config.ImmersionConfig.disableIndependentThrottle = linked;
        }
        // The menu of the mod opens with a key as well
        HELD.add("ir_keys.config");
        game.waitFor("menu", 5, () -> mc.screen != null);
        HELD.clear();
        game.client(() -> {
            mc.setScreen(null);
            return null;
        });
        game.server(site -> {
            site.player.stopRiding();
            return null;
        });
        game.waitFor("not riding", 10, () -> mc.player.getVehicle() == null);
    }

    /** It may not drive away during the test */
    private void reset() {
        game.server(site -> {
            loco.setTurnedOn(false);
            loco.setThrottle(0);
            loco.setReverser(0);
            loco.setTrainBrake(0);
            loco.setIndependentBrake(0);
            loco.setHandBrake(1);
            loco.setBell(0);
            return null;
        });
    }

    /** So that the next key has something to do, the one before may have been held for longer than necessary */
    private void set(java.util.function.Consumer<LocomotiveDiesel> change) {
        game.server(site -> {
            change.accept(loco);
            return null;
        });
    }

    private void allKeys() throws Exception {
        reset();
        hold("start_stop_engine", l -> l.isTurnedOn());
        hold("increase_throttle", l -> l.getThrottle() > 0.3);
        hold("decrease_throttle", l -> l.getThrottle() < 0.3);
        set(l -> l.setThrottle(0.5f));
        hold("zero_throttle", l -> l.getThrottle() == 0);
        hold("increase_reverser", l -> l.getReverser() > 0);
        hold("decrease_reverser", l -> l.getReverser() < 0);
        hold("zero_reverser", l -> l.getReverser() == 0);
        hold("increase_brake", l -> l.getTrainBrakePos() > 0.3);
        hold("decrease_brake", l -> l.getTrainBrakePos() < 0.3);
        set(l -> l.setTrainBrake(0.5f));
        hold("zero_brake", l -> l.getTrainBrakePos() == 0);
        hold("increase_independent_brake", l -> l.getIndependentBrake() > 0.3);
        hold("decrease_independent_brake", l -> l.getIndependentBrake() < 0.3);
        set(l -> l.setIndependentBrake(0.5f));
        hold("zero_independent_brake", l -> l.getIndependentBrake() == 0);
        hold("zero_hand_brake", l -> l.getHandBrake() == 0);
        hold("increase_hand_brake", l -> l.getHandBrake() > 0.6);
        hold("decrease_hand_brake", l -> l.getHandBrake() < 0.5);
        hold("horn", l -> l.getHornTime() > 0);
        hold("bell", l -> l.getBell() > 0);
        reset();
    }

    /** Holds the key until the locomotive on the server does what it should */
    private void hold(String key, Predicate<LocomotiveDiesel> expected) throws Exception {
        ClientScenario.check(!game.<Boolean>server(site -> expected.test(loco)), key + " would change nothing");
        HELD.add("ir_keys." + key);
        try {
            game.waitFor("key " + key, 10, () -> game.<Boolean>server(site -> expected.test(loco)));
        } finally {
            HELD.remove("ir_keys." + key);
        }
        // Keys with a pause between two presses
        ClientScenario.sleep(700);
    }

    private void levers() throws Exception {
        reset();
        int found = 0;
        List<Control<?>> controls = new java.util.ArrayList<>(loco.getDefinition().getModel().getDraggable());
        for (Control<?> control : controls) {
            if (!LEVERS.contains(control.part.type) || control.disabled() || control.toggle || control.press) {
                continue;
            }
            found++;
            lever(control);
        }
        ClientScenario.check(found > 0, "No lever in " + loco.getDefinition().name());
        LOGGER.info("SCENARIO moved {} levers", found);
    }

    private void lever(Control<?> control) throws Exception {
        String name = control.part.key;
        game.server(site -> {
            loco.setControlPosition(control, 0.5f);
            loco.setIndependentBrake(0.5f);
            return null;
        });
        // Springs back into the middle, and changes the brake as long as it is held
        boolean spring = control.part.type == ModelComponentType.INDEPENDENT_BRAKE_X && !loco.getDefinition().isLinearBrakeControl();
        ClientScenario.sleep(500);
        ClientScenario.check(aim(control), "Nowhere to reach " + name + " from");
        int button = KeyBindingHelper.getBoundKeyOf(mc.options.keyAttack).getValue();

        // Look away from it in both directions, one of them has to pull it
        float before = position(control);
        float most = 0;
        float brake = 0;
        for (int[] way : new int[][]{{0, 1}, {1, 0}, {0, -1}, {-1, 0}}) {
            ClientScenario.check(!game.<Boolean>client(() -> ClientEvents.Hooks.click(button, true)), "The click on " + name + " went to the game");
            for (int i = 0; i < 12; i++) {
                game.client(() -> {
                    mc.player.turn(way[0] * 15, way[1] * 15);
                    return null;
                });
                ClientScenario.sleep(60);
                most = Math.max(most, Math.abs(position(control) - before));
                brake = Math.max(brake, game.<Float>server(site -> Math.abs(loco.getIndependentBrake() - 0.5f)));
            }
            // Held until the server had enough ticks for it, a busy computer takes longer
            for (int i = 0; spring && most > 0.1 && brake <= 0.02 && i < 50; i++) {
                ClientScenario.sleep(60);
                brake = Math.max(brake, game.<Float>server(site -> Math.abs(loco.getIndependentBrake() - 0.5f)));
            }
            game.client(() -> ClientEvents.Hooks.click(button, false));
            ClientScenario.sleep(300);
            if (most > 0.1) {
                break;
            }
            aim(control);
        }
        ClientScenario.check(most > 0.1, name + " only moved by " + most);
        if (spring) {
            ClientScenario.check(Math.abs(position(control) - 0.5) < 0.01, name + " does not spring back");
            ClientScenario.check(brake > 0.02, name + " only changes the brake by " + brake);
        }
        float there = position(control);
        float here = game.client(() -> seen().getControlPosition(control));
        ClientScenario.check(Math.abs(there - here) < 0.01, name + " is at " + there + " on the server and at " + here + " here");

        if (spring) {
            LOGGER.info("SCENARIO lever {} moved by {} and sprang back", name, most);
            return;
        }
        ScrollMode old = ConfigGraphics.scrollMode;
        ConfigGraphics.scrollMode = ScrollMode.ALL;
        try {
            ClientScenario.check(aim(control), "Nowhere to reach " + name + " from");
            float start = position(control);
            // Away from the closer end. The reverser of a diesel turns the other way.
            double direction = start > 0.5 == (control.part.type != ModelComponentType.REVERSER_X) ? 1 : -1;
            for (int i = 0; i < 5; i++) {
                ClientScenario.check(!game.<Boolean>client(() -> ClientEvents.Hooks.scroll(direction)), "The wheel on " + name + " went to the game");
                ClientScenario.sleep(100);
            }
            game.waitFor(name + " follows the wheel", 5, () -> Math.abs(position(control) - start) > 0.01);
        } finally {
            ConfigGraphics.scrollMode = old;
        }
        LOGGER.info("SCENARIO lever {} moved by {}", name, most);
    }

    private EntityRollingStock seen() {
        return World.get(mc.level).getEntity(loco.getUUID(), EntityRollingStock.class);
    }

    private float position(Control<?> control) {
        return game.server(site -> loco.getControlPosition(control));
    }

    /** Puts the player next to the lever, where nothing else is in front of it */
    private boolean aim(Control<?> control) throws Exception {
        for (double distance : new double[]{0.6, 1, 1.5}) {
            for (int height = 0; height < 3; height++) {
                for (int angle = 0; angle < 360; angle += 45) {
                    Vec3d center = game.client(() -> control.getBoundingBox(seen()).center());
                    double up = height * 0.4;
                    Vec3d eyes = center.add(Math.cos(Math.toRadians(angle)) * distance, up, Math.sin(Math.toRadians(angle)) * distance);
                    Vec3d way = center.subtract(eyes);
                    float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
                    float pitch = (float) -Math.toDegrees(Math.asin(way.y / way.length()));
                    double feet = eyes.y - mc.player.getEyeHeight();
                    game.server(site -> {
                        site.player.getAbilities().flying = true;
                        site.player.onUpdateAbilities();
                        site.player.teleportTo(site.level, eyes.x, feet, eyes.z/*? if >=1.21.4 {*//*, java.util.Set.of()*//*?}*/, yaw, pitch/*? if >=1.21.4 {*//*, true*//*?}*/);
                        return null;
                    });
                    ClientScenario.sleep(250);
                    if (game.client(() -> World.get(mc.level).getTicks() - control.lookedAt <= 1)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private void remote() throws Exception {
        reset();
        Vec3d pos = loco.getPosition();
        game.look(pos.x, 2, pos.z - 4, 0, 10);
        game.server(site -> {
            site.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(IRItems.ITEM_WIRELESS_REMOTECONTROL, 1).internal());
            return null;
        });
        ClientScenario.sleep(500);
        boolean needed = Config.ConfigBalance.RadioEquipmentRequired;
        Config.ConfigBalance.RadioEquipmentRequired = false;
        try {
            game.client(() -> game.interact(seen().internal));
            game.waitFor("link", 5, () -> loco.getUUID().equals(game.<UUID>server(site -> linked(site.player, InteractionHand.MAIN_HAND))));
        } finally {
            Config.ConfigBalance.RadioEquipmentRequired = needed;
        }
        game.server(site -> {
            site.player.setItemInHand(InteractionHand.OFF_HAND, site.player.getItemInHand(InteractionHand.MAIN_HAND).copy());
            site.player.setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
            return null;
        });
        // Too far away for anything but the remote control
        game.look(pos.x, 2, pos.z - 40, 0, 10);
        game.waitFor("state of the locomotive", 10, () -> WirelessRemoteControlClient.getData() != null);
        allKeys();
        game.shot("remote_control");
        farAway(pos);

        // Without a world there is nothing to control. The next server has to be told about it again.
        game.leaveWorld();
        ClientScenario.sleep(1000);
        ClientScenario.check(game.<Boolean>client(() -> WirelessRemoteControlClient.getLoco() == null), "Still controls a locomotive of the last world");
        ClientScenario.check(game.<Boolean>client(() -> WirelessRemoteControlClient.getData() == null), "Still shows a locomotive of the last world");
        game.openWorld();
        game.waitFor("state of the locomotive after joining again", 20, () -> WirelessRemoteControlClient.getData() != null);
        loco = game.server(site -> site.world.getEntity(loco.getUUID(), LocomotiveDiesel.class));
        hold("increase_throttle", l -> l.getThrottle() > 0.3);
        reset();
    }

    /** The locomotive stays loaded as long as it is controlled, even if nothing else does that */
    private void farAway(Vec3d pos) throws Exception {
        boolean keep = Config.ConfigDebug.keepStockLoaded;
        Config.ConfigDebug.keepStockLoaded = false;
        try {
            game.look(pos.x, 2, pos.z - 600, 0, 10);
            game.waitFor("nothing of the locomotive left here", 20, () -> game.<Boolean>client(() -> seen() == null));
            ClientScenario.sleep(5000);
            ClientScenario.check(isTicking(), "The controlled locomotive is no longer loaded");
            hold("increase_throttle", l -> l.getThrottle() > 0.3);
            reset();

            ItemStack remote = game.server(site -> {
                Player player = new Player(site.player);
                ItemStack held = player.getHeldItem(Player.Hand.SECONDARY).copy();
                player.setHeldItem(Player.Hand.SECONDARY, ItemStack.EMPTY);
                return held;
            });
            for (int i = 0; isTicking(); i++) {
                ClientScenario.check(i < 30, "Loaded without being controlled, the test shows nothing");
                // What keeps it loaded
                ClientScenario.LOGGER.info("SCENARIO still loaded, {}, controlled: {}", game.<String>server(site -> {
                    cam72cam.immersiverailroading.entity.physics.SimulationState state = loco.getCurrentState();
                    return state == null ? "not simulated" : "velocity " + state.velocity + ", at rest: " + state.atRest + ", forces " + state.forcesNewtons();
                }), game.<Boolean>client(() -> WirelessRemoteControlClient.getLoco() != null));
            }
            game.server(site -> {
                new Player(site.player).setHeldItem(Player.Hand.SECONDARY, remote);
                return null;
            });
        } finally {
            Config.ConfigDebug.keepStockLoaded = keep;
        }
        game.look(pos.x, 2, pos.z - 40, 0, 10);
        game.waitFor("locomotive loaded again", 20, () -> game.<Boolean>server(site -> site.world.getEntity(loco.getUUID(), LocomotiveDiesel.class) != null));
        loco = game.server(site -> site.world.getEntity(loco.getUUID(), LocomotiveDiesel.class));
        // Minecraft 1.21.1 itself often never ends saving if the world is left while chunks are still loading
        ClientScenario.sleep(5000);
    }

    private boolean isTicking() throws Exception {
        int before = game.server(site -> loco.getTickCount());
        ClientScenario.sleep(1000);
        return game.<Integer>server(site -> loco.getTickCount()) > before;
    }

    private static UUID linked(net.minecraft.world.entity.player.Player player, InteractionHand hand) {
        return new ItemWirelessRemoteControl.Data(new ItemStack(player.getItemInHand(hand))).linked;
    }
}
