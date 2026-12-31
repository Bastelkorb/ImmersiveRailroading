package cam72cam.immersiverailroading.gametest;

import cam72cam.immersiverailroading.Config;
import cam72cam.immersiverailroading.IRItems;
import cam72cam.immersiverailroading.entity.EntityRollingStock;
import cam72cam.immersiverailroading.entity.LocomotiveDiesel;
import cam72cam.immersiverailroading.entity.LocomotiveSteam;
import cam72cam.immersiverailroading.library.GuiTypes;
import cam72cam.immersiverailroading.library.TrackItems;
import cam72cam.mod.item.ItemStack;
import com.mojang.logging.LogUtils;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.slf4j.Logger;

import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Supplier;

/** Plays through the mod in a real client and takes screenshots, see the task runClientTest */
public class ClientScenario implements ClientModInitializer {
    private static final Logger LOGGER = LogUtils.getLogger();
    private final Minecraft mc = Minecraft.getInstance();
    private int failures = 0;

    @Override
    public void onInitializeClient() {
        if (!Boolean.getBoolean("immersiverailroading.scenario")) {
            return;
        }
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            Thread thread = new Thread(this::run, "Scenario");
            thread.setDaemon(true);
            thread.start();
        });
    }

    private void run() {
        try {
            play();
        } catch (Throwable e) {
            failures++;
            LOGGER.error("SCENARIO failed", e);
        }
        LOGGER.info("SCENARIO finished with {} failures", failures);
        mc.execute(mc::stop);
    }

    private void play() throws Exception {
        client(() -> {
            mc.options.pauseOnLostFocus = false;
            mc.options.onboardAccessibility = false;
            mc.options.tutorialStep = net.minecraft.client.tutorial.TutorialSteps.NONE;
            mc.options.renderDistance().set(8);
            mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).set(0.05);
            return null;
        });
        waitFor("title screen", 120, () -> mc.getOverlay() == null && mc.screen != null);
        client(() -> {
            GameRules rules = new GameRules();
            rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
            rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
            rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
            LevelSettings settings = new LevelSettings("scenario", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel("scenario-" + System.currentTimeMillis(), settings, new WorldOptions(0, false, false),
                    access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                    new TitleScreen());
            return null;
        });
        waitFor("world", 60, () -> mc.player != null && mc.screen == null && mc.level != null);
        sleep(3000);

        step("tracks", () -> {
            server(site -> {
                site.level.setDayTime(6000);
                int z = 0;
                for (TrackItems type : TrackItems.values()) {
                    int row = z;
                    site.track(0, row, s -> {
                        s.type = type;
                        s.length = type.isTable() ? 8 : 15;
                        s.railBedFill = new ItemStack(Items.DIRT.getDefaultInstance());
                    });
                    z += 25;
                }
                site.player.getAbilities().flying = true;
                site.player.onUpdateAbilities();
                return null;
            });
            for (int i = 0; i < TrackItems.values().length; i++) {
                look(-6, 9, i * 25 - 6, -60, 35);
                shot("track_" + TrackItems.values()[i].name().toLowerCase());
            }
        });

        EntityRollingStock[] stock = new EntityRollingStock[5];
        step("stock", () -> {
            server(site -> {
                Config.ConfigBalance.FuelRequired = false;
                site.track(0, -30, s -> s.length = 120);
                stock[0] = site.stock(IRItems.ITEM_ROLLING_STOCK, "rolling_stock/locomotives/ge_b40_8.json", LocomotiveDiesel.class, 80, -30);
                stock[1] = site.stock(IRItems.ITEM_ROLLING_STOCK, "rolling_stock/freight/boxcar_x26.json", EntityRollingStock.class, 60, -30);
                stock[2] = site.stock(IRItems.ITEM_ROLLING_STOCK, "rolling_stock/locomotives/k4_pacific.json", LocomotiveSteam.class, 40, -30);
                stock[3] = site.stock(IRItems.ITEM_ROLLING_STOCK, "rolling_stock/tender/k4_tender.json", EntityRollingStock.class, 22, -30);
                stock[4] = site.stock(IRItems.ITEM_ROLLING_STOCK, "rolling_stock/passenger/p70coach1.json", EntityRollingStock.class, 5, -30);
                return null;
            });
            sleep(4000);
            for (int i = 0; i < stock.length; i++) {
                int x = (int) stock[i].getPosition().x;
                look(x - 8, 5, -45, -25, 10);
                shot("stock_" + i);
            }
        });

        step("riding", () -> {
            for (int i : new int[]{0, 2}) {
                server(site -> {
                    site.player.startRiding(stock[i].internal, true);
                    return null;
                });
                waitFor("riding", 10, () -> mc.player.getVehicle() != null);
                sleep(1000);
                shot("cab_" + i);
                client(() -> {
                    mc.player.sendOpenInventory();
                    return null;
                });
                sleep(1000);
                shot("inventory_" + i);
                client(() -> {
                    if (mc.screen != null) {
                        mc.screen.onClose();
                    }
                    return null;
                });
                server(site -> {
                    site.player.stopRiding();
                    return null;
                });
                waitFor("not riding", 10, () -> mc.player.getVehicle() == null);
            }
        });

        step("driving", () -> {
            double start = server(site -> {
                LocomotiveDiesel loco = (LocomotiveDiesel) stock[0];
                loco.setTurnedOn(true);
                loco.setTrainBrake(0);
                loco.setIndependentBrake(0);
                loco.setHandBrake(0);
                loco.setReverser(1);
                loco.setThrottle(0.5f);
                return loco.getPosition().x;
            });
            sleep(6000);
            double end = server(site -> stock[0].getPosition().x);
            double seen = client(() -> mc.level.getEntity(stock[0].internal.getId()).getX());
            LOGGER.info("SCENARIO drove from {} to {}, client {}", start, end, seen);
            check(end - start > 3, "Did not drive");
            check(Math.abs(end - seen) < 5, "Client is not in sync");
            look((int) end - 8, 5, -45, -25, 10);
            shot("driving");
        });

        step("screens", () -> {
            server(site -> {
                site.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(IRItems.ITEM_TRACK_BLUEPRINT, 1).internal());
                return null;
            });
            sleep(500);
            client(() -> {
                GuiTypes.RAIL.open(new cam72cam.mod.entity.Player(mc.player));
                return null;
            });
            sleep(1000);
            check(mc.screen != null, "No track screen");
            shot("gui_track");
            client(() -> {
                mc.setScreen(null);
                return null;
            });
            look(-3, 1, -60, -90, 35);
            server(site -> {
                site.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(IRItems.ITEM_TRACK_BLUEPRINT, 1).internal());
                return null;
            });
            sleep(1000);
            shot("blueprint_ghost");
        });
    }

    private interface Action {
        void run() throws Exception;
    }

    private void step(String name, Action action) {
        try {
            LOGGER.info("SCENARIO step {}", name);
            action.run();
        } catch (Throwable e) {
            failures++;
            LOGGER.error("SCENARIO step " + name + " failed", e);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }

    private <T> T client(Supplier<T> action) {
        return mc.submit(action).join();
    }

    private <T> T server(Function<Site, T> action) {
        return mc.getSingleplayerServer().submit(() -> {
            ServerPlayer player = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
            // Grass of the flat world
            return action.apply(new Site(player.serverLevel(), new BlockPos(0, -61, 0), player));
        }).join();
    }

    private void look(double x, double y, double z, float yaw, float pitch) throws InterruptedException {
        server(site -> {
            site.player.setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
            site.player.getAbilities().flying = true;
            site.player.onUpdateAbilities();
            site.player.teleportTo(site.level, x + 0.5, site.ground.getY() + 1 + y, z + 0.5, yaw, pitch);
            return null;
        });
        sleep(1500);
    }

    private void shot(String name) throws InterruptedException {
        client(() -> {
            Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), message -> { });
            return null;
        });
        sleep(300);
    }

    private static void sleep(int millis) throws InterruptedException {
        Thread.sleep(millis);
    }

    private static void waitFor(String what, int seconds, BooleanSupplier condition) throws InterruptedException {
        long end = System.currentTimeMillis() + seconds * 1000L;
        while (!condition.getAsBoolean()) {
            if (System.currentTimeMillis() > end) {
                throw new IllegalStateException("Timeout: " + what);
            }
            sleep(100);
        }
    }
}
