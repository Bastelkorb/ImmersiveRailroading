package cam72cam.immersiverailroading.gametest;

import cam72cam.immersiverailroading.Config;
import cam72cam.immersiverailroading.IRItems;
import cam72cam.immersiverailroading.entity.EntityRollingStock;
import cam72cam.immersiverailroading.entity.LocomotiveDiesel;
import cam72cam.immersiverailroading.entity.LocomotiveSteam;
import cam72cam.immersiverailroading.items.ItemManual;
import cam72cam.immersiverailroading.library.GuiTypes;
import cam72cam.immersiverailroading.library.KeyTypes;
import cam72cam.immersiverailroading.library.TrackItems;
import cam72cam.immersiverailroading.multiblock.Multiblock;
import cam72cam.immersiverailroading.multiblock.MultiblockRegistry;
import cam72cam.immersiverailroading.net.KeyPressPacket;
import cam72cam.immersiverailroading.tile.TileMultiblock;
import cam72cam.immersiverailroading.tile.TileRailBase;
import cam72cam.mod.gui.GuiRegistry;
import cam72cam.mod.item.CustomItem;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.world.World;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.multiplayer.ServerData;
//? if >=1.17
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
//? if >=1.19.3 {
import net.minecraft.core.registries.Registries;
//?}
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
//? if >=1.19.3 {
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
//?}
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Plays through the mod in a real client and takes screenshots, see the task runClientTest.
 * runHostTest and runGuestTest are two clients in the same game, start both at the same time.
 */
public class ClientScenario implements ClientModInitializer {
    private static final Logger LOGGER = LogManager.getLogger("ClientScenario");
    private static final int PORT = Integer.getInteger("immersiverailroading.port", 25699);
    private final Minecraft mc = Minecraft.getInstance();
    private final String world = "scenario-" + System.currentTimeMillis();
    private final EntityRollingStock[] stock = new EntityRollingStock[5];
    private final String mode = System.getProperty("immersiverailroading.scenario", "");
    private int failures = 0;

    @Override
    public void onInitializeClient() {
        if (mode.isEmpty()) {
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
            prepare();
            switch (mode) {
                case "host" -> host();
                case "guest" -> guest();
                case "watcher" -> watcher();
                case "gallery" -> gallery();
                case "walk" -> {
                    createWorld();
                    new WalkScenario(this, stock).run();
                }
                case "glass" -> {
                    createWorld();
                    new GlassScenario(this, stock).run();
                }
                case "input" -> {
                    createWorld();
                    new InputScenario(this).run();
                }
                case "menus" -> {
                    createWorld();
                    new MenuScenario(this).run();
                }
                case "hill" -> {
                    createWorld();
                    WalkScenario hill = new WalkScenario(this, stock);
                    step("hill and curve", hill::hill);
                }
                //? if <1.17
                /*case "gametests" -> gametests();*/
                default -> play();
            }
        } catch (Throwable e) {
            failures++;
            LOGGER.error("SCENARIO failed", e);
        }
        LOGGER.info("SCENARIO finished with {} failures", failures);
        Site.failProcessAtExit(failures);
        mc.execute(mc::stop);
    }

    void leaveWorld() {
        Thread guard = new Thread(ClientScenario::hangs, "Guard");
        guard.setDaemon(true);
        guard.start();
        try {
            leave();
        } finally {
            guard.interrupt();
        }
    }

    /** Ends the game with a trace of all threads, its window would stay open for ever otherwise */
    private static void hangs() {
        try {
            sleep(120000);
        } catch (InterruptedException e) {
            return;
        }
        Thread.getAllStackTraces().forEach((thread, trace) -> LOGGER.error("SCENARIO hangs, {}:\n\tat {}", thread.getName(),
                String.join("\n\tat ", java.util.Arrays.stream(trace).map(String::valueOf).toList())));
        LOGGER.error("SCENARIO failed, the world can not be left");
        Runtime.getRuntime().halt(1);
    }

    private void leave() {
        client(() -> {
            mc.level.disconnect(/*? if >=1.21.11 {*//*net.minecraft.client.multiplayer.ClientLevel.DEFAULT_QUIT_MESSAGE*//*?}*/);
            mc./*? if >=1.20.2 {*/disconnect/*?} else {*//*clearLevel*//*?}*/(new TitleScreen()/*? if >=1.21.11 {*//*, false*//*?}*/);
            return null;
        });
    }

    /** The same world once more */
    void openWorld() throws InterruptedException {
        sleep(1000);
        client(() -> {
            mc./*? if >=1.20.5 {*/createWorldOpenFlows().openWorld(world, () -> { })/*?} else if >=1.20.3 {*//*createWorldOpenFlows().checkForBackupAndLoad(world, () -> { })*//*?} else if >=1.19 {*//*createWorldOpenFlows().loadLevel(new TitleScreen(), world)*//*?} else if >=1.16 {*//*loadLevel(world)*//*?} else {*//*selectLevel(world, world, null)*//*?}*/;
            return null;
        });
        waitFor("world or warning", 60, () -> mc.screen instanceof BackupConfirmScreen || mc.player != null && mc.screen == null);
        if (mc.screen instanceof BackupConfirmScreen warning) {
            // Vanilla does not consider flat worlds as stable
            client(() -> {
                ((Button) warning.children().get(1)).onPress(/*? if >=1.21.11 {*//*null*//*?}*/);
                return null;
            });
        }
        waitFor("world", 60, () -> mc.player != null && mc.screen == null && mc.level != null);
    }

    private void prepare() throws Exception {
        client(() -> {
            mc.options.pauseOnLostFocus = false;
            // Somebody may be typing when the window opens in front of their work
            for (var key : new net.minecraft.client.KeyMapping[]{mc.options.keyUp, mc.options.keyDown, mc.options.keyLeft, mc.options.keyRight, mc.options.keyJump, mc.options./*? if >=1.15 {*/keyShift/*?} else {*//*keySneak*//*?}*/,
                    mc.options.keySprint, mc.options.keyInventory, mc.options.keyDrop, mc.options.keyChat, mc.options.keyCommand}) {
                key.setKey(com.mojang.blaze3d.platform.InputConstants.UNKNOWN);
            }
            net.minecraft.client.KeyMapping.resetMapping();
            //? if >=1.19.4 {
            mc.options.onboardAccessibility = false;
            //?}
            mc.options.tutorialStep = net.minecraft.client.tutorial.TutorialSteps.NONE;
            //? if >=1.19 {
            mc.options.renderDistance().set(8);
            mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).set(0.05);
            //?} else {
            /*mc.options.renderDistance = 8;
            mc.options.setSoundCategoryVolume(net.minecraft.sounds.SoundSource.MASTER, 0.05f);
            *///?}
            return null;
        });
        waitFor("title screen", 120, () -> mc.getOverlay() == null && mc.screen != null);
    }

    net.minecraft.world.InteractionResult interact(net.minecraft.world.entity.Entity entity) {
        return mc.gameMode.interact(mc.player, entity, /*? if >=26.1 {*//*new net.minecraft.world.phys.EntityHitResult(entity), *//*?}*/InteractionHand.MAIN_HAND);
    }

    private void createWorld() throws Exception {
        client(() -> {
            //? if <26.1 {
            GameRules rules = new GameRules(/*? if >=1.21.4 {*//*WorldDataConfiguration.DEFAULT.enabledFeatures()*//*?}*/);
            //? if >=1.21.11 {
            /*rules.set(GameRules.SPAWN_MOBS, false, null);
            rules.set(GameRules.ADVANCE_TIME, false, null);
            rules.set(GameRules.ADVANCE_WEATHER, false, null);
            *///?} else {
            rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
            rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
            rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
            //?}
            //?}
            //? if >=26.1 {
            /*LevelSettings settings = new LevelSettings("scenario", GameType.CREATIVE, new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel(world, settings, new WorldOptions(0, false, false),
                    access -> access.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), new TitleScreen());
            *///?} else if >=1.19.3 {
            LevelSettings settings = new LevelSettings("scenario", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel(world, settings, new WorldOptions(0, false, false),
                    access -> access./*? if >=1.21.4 {*//*lookupOrThrow(Registries.WORLD_PRESET).getOrThrow*//*?} else {*/registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow/*?}*/(WorldPresets.FLAT).value().createWorldDimensions()
                    /*? if >=1.20.3 {*/, new TitleScreen()/*?}*/);
            //?} else if <1.16 {
            /*mc.selectLevel(world, "scenario", new LevelSettings(0, GameType.CREATIVE, false, false, net.minecraft.world.level.LevelType.FLAT).enableSinglePlayerCommands());
            for (var rule : java.util.List.of(GameRules.RULE_DOMOBSPAWNING, GameRules.RULE_DAYLIGHT, GameRules.RULE_WEATHER_CYCLE)) {
                mc.getSingleplayerServer().getGameRules().getRule(rule).set(false, mc.getSingleplayerServer());
            }
            mc.getSingleplayerServer().setDifficulty(Difficulty.PEACEFUL, true);
            *///?} else {
            /*LevelSettings settings = new LevelSettings("scenario", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, net.minecraft.world.level.DataPackConfig.DEFAULT);
            //? if >=1.18.2 {
            net.minecraft.core.RegistryAccess access = net.minecraft.core.RegistryAccess.builtinCopy().freeze();
            mc.createLevel(world, settings, access, net.minecraft.world.level.levelgen.WorldGenSettings.create(access,
                    new net.minecraft.server.dedicated.DedicatedServerProperties.WorldGenProperties("0", new com.google.gson.JsonObject(), false, "flat")));
            //?} else {
            /^java.util.Properties properties = new java.util.Properties();
            properties.setProperty("level-seed", "0");
            properties.setProperty("generate-structures", "false");
            properties.setProperty("level-type", "flat");
            net.minecraft.core.RegistryAccess.RegistryHolder access = net.minecraft.core.RegistryAccess.builtin();
            mc.createLevel(world, settings, access, net.minecraft.world.level.levelgen.WorldGenSettings.create(access, properties));
            ^///?}
            *///?}
            return null;
        });
        waitFor("world", 60, () -> mc.player != null && mc.screen == null && mc.level != null);
        //? if >=26.1 {
        /*server(site -> {
            GameRules rules = site.level.getGameRules();
            rules.set(GameRules.SPAWN_MOBS, false, site.level.getServer());
            rules.set(GameRules.ADVANCE_TIME, false, site.level.getServer());
            rules.set(GameRules.ADVANCE_WEATHER, false, site.level.getServer());
            return null;
        });
        *///?}
        sleep(3000);
    }

    /** Opens its world for a second client, which drives a locomotive */
    private void host() throws Exception {
        createWorld();
        server(site -> {
            Site.setTime(site.level, 6000);
            Config.ConfigBalance.FuelRequired = false;
            site.track(0, 0, s -> s.length = 120);
            stock[0] = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.DIESEL, LocomotiveDiesel.class, 40, 0);
            LocomotiveDiesel loco = (LocomotiveDiesel) stock[0];
            loco.setTrainBrake(0);
            loco.setIndependentBrake(0);
            loco.setHandBrake(0);
            loco.setReverser(1);
            // Reachable from this computer only
            site.level.getServer().setUsesAuthentication(false);
            try {
                site.level.getServer().getConnection().startTcpServerListener(InetAddress.getLoopbackAddress(), PORT);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            return null;
        });
        look(32, 5, -15, -25, 10);

        step("guest joins", () -> {
            waitFor("guest", 240, () -> mc.getSingleplayerServer().getPlayerList().getPlayerCount() == 2);
            server(site -> {
                ServerPlayer guest = site.level.getServer().getPlayerList().getPlayers().get(1);
                guest.setGameMode(GameType.CREATIVE);
                guest.getAbilities().flying = true;
                guest.onUpdateAbilities();
                guest.teleportTo(site.level, stock[0].getPosition().x, Site.GRASS + 2, -3.5/*? if >=1.21.4 {*//*, java.util.Set.of()*//*?}*/, 0, 0/*? if >=1.21.4 {*//*, true*//*?}*/);
                return null;
            });
        });

        step("guest drives", () -> {
            double start = stock[0].getPosition().x;
            int id = stock[0].internal.getId();
            // Passengers sit on a seat entity in between, so ask the mod
            waitFor("passenger", 60, () -> client(() -> {
                LocomotiveDiesel seen = World.get(mc.level).getEntity(stock[0].getUUID(), LocomotiveDiesel.class);
                return seen != null && seen.getPassengerCount() == 1;
            }));
            waitFor("movement", 60, () -> stock[0].getPosition().x - start > 10);
            double end = server(site -> stock[0].getPosition().x);
            double seen = client(() -> mc.level.getEntity(id).getX());
            LOGGER.info("SCENARIO guest drove from {} to {}, client of the host {}", start, end, seen);
            check(Math.abs(end - seen) < 5, "Client is not in sync");
            look((int) end - 8, 5, -15, -25, 10);
            shot("host_sees_guest");
        });

        step("host builds", () -> {
            server(site -> {
                site.track(40, 12, s -> s.length = 20);
                return null;
            });
            waitFor("guest leaves", 90, () -> mc.getSingleplayerServer().getPlayerList().getPlayerCount() == 1);
            sleep(1000);
            check(server(site -> stock[0].internal.isAlive() && stock[0].getPassengerCount() == 0), "Stock is gone or still has a passenger");
        });
    }

    private void join() throws Exception {
        client(() -> {
            String address = "127.0.0.1:" + PORT;
            //? if >=1.17 {
            ConnectScreen.startConnecting(new TitleScreen(), mc, ServerAddress.parseString(address), new ServerData("host", address, /*? if >=1.20.2 {*/ServerData.Type.OTHER/*?} else {*//*false*//*?}*/)/*? if >=1.20 {*/, false/*?}*//*? if >=1.20.5 {*/, null/*?}*/);
            //?} else {
            /*mc.setScreen(new ConnectScreen(new TitleScreen(), mc, "127.0.0.1", PORT));
            *///?}
            return null;
        });
        waitFor("world", 60, () -> mc.player != null && mc.screen == null && mc.level != null);
    }

    private void guest() throws Exception {
        join();
        // The server also moves the player next to the track while it builds and couples the train, which is too early to get on
        waitFor("locomotive", 180, () -> !guestLocos().isEmpty() && mc.player.distanceTo(guestLocos().getFirst().internal) < 15 && Math.abs(new cam72cam.mod.entity.Player(mc.player).getPosition().z + 3.5) < 0.5);
        LocomotiveDiesel loco = guestLocos().getFirst();
        sleep(1500);

        step("ride", () -> {
            client(() -> interact(loco.internal));
            waitFor("riding", 10, () -> client(() -> new cam72cam.mod.entity.Player(mc.player).getRiding() == loco));
        });

        step("drive", () -> {
            double start = loco.getPosition().x;
            for (KeyTypes key : new KeyTypes[]{KeyTypes.START_STOP_ENGINE, KeyTypes.THROTTLE_UP, KeyTypes.THROTTLE_UP, KeyTypes.THROTTLE_UP, KeyTypes.THROTTLE_UP, KeyTypes.THROTTLE_UP}) {
                client(() -> {
                    new KeyPressPacket(key).sendToServer();
                    return null;
                });
                sleep(500);
            }
            check(loco.isTurnedOn() && loco.getThrottle() > 0, "Client does not know: on " + loco.isTurnedOn() + ", throttle " + loco.getThrottle());
            waitFor("movement", 60, () -> loco.getPosition().x - start > 10);
            shot("guest_drives");
        });

        step("sees new track", () -> waitFor("track", 30, () -> client(() -> World.get(mc.level).getBlockEntity(new Vec3i(45, Site.GRASS + 1, 12), TileRailBase.class) != null)));
        if (client(() -> mc.level.players().stream().anyMatch(player -> player.getScoreboardName().equals("Watcher")))) {
            step("sees passenger walk", () -> {
                waitFor("passenger", 60, () -> client(() -> passenger() != null));
                java.util.Set<Long> places = new java.util.TreeSet<>();
                Vec3d last = client(this::passenger);
                long lastTick = client(() -> mc.level.getGameTime());
                double jump = 0;
                long end = System.currentTimeMillis() + 15000;
                while (System.currentTimeMillis() < end) {
                    Vec3d now = client(this::passenger);
                    long tick = client(() -> mc.level.getGameTime());
                    if (now != null) {
                        // What someone walks while this client has been too slow to look is no jump
                        jump = Math.max(jump, now.distanceTo(last) - 0.22 * Math.max(0, tick - lastTick - 2));
                        places.add(Math.round(now.z));
                        last = now;
                        lastTick = tick;
                    }
                    sleep(50);
                }
                LOGGER.info("SCENARIO the passenger has been at {} m, largest jump {}", places, jump);
                check(places.size() > 4, "The passenger has only been at " + places);
                check(jump < 0.9, "The passenger jumps by " + jump);
            });
        }

        sleep(3000);
        leaveWorld();
    }

    /** Second player on a dedicated server, watches the first one */
    private void watcher() throws Exception {
        join();
        waitFor("locomotive", 60, () -> !guestLocos().isEmpty());
        LocomotiveDiesel loco = guestLocos().getFirst();
        double start = loco.getPosition().x;
        step("sees driver", () -> waitFor("driver", 240, () -> client(() -> loco.getPassengerCount() == 1)));
        step("sees movement", () -> {
            waitFor("movement", 60, () -> loco.getPosition().x - start > 5);
            shot("watcher_sees_driver");
            check(loco.isTurnedOn() && loco.getThrottle() > 0, "Client does not know: on " + loco.isTurnedOn() + ", throttle " + loco.getThrottle());
        });
        step("walks in the coach", () -> new WalkScenario(this, stock).guest());
        client(() -> {
            press(mc.options./*? if >=1.15 {*/keyShift/*?} else {*//*keySneak*//*?}*/, true);
            return null;
        });
        step("gets off", () -> waitFor("ground", 20, () -> mc.player.getVehicle() == null));
        client(() -> {
            press(mc.options./*? if >=1.15 {*/keyShift/*?} else {*//*keySneak*//*?}*/, false);
            return null;
        });
        step("driver leaves", () -> waitFor("empty seat", 90, () -> client(() -> loco.getPassengerCount() == 0)));
        leaveWorld();
    }

    /** Where the other player is in the coach, as this client knows it */
    private Vec3d passenger() {
        for (var player : mc.level.players()) {
            if (player.getScoreboardName().equals("Watcher") && new cam72cam.mod.entity.Player(player).getRiding() instanceof EntityRollingStock coach) {
                return new cam72cam.mod.entity.Player(player).getPosition().subtract(coach.getPosition()).rotateYaw(coach.getRotationYaw());
            }
        }
        return null;
    }

    private List<LocomotiveDiesel> guestLocos() {
        return client(() -> World.get(mc.level).getEntities(LocomotiveDiesel.class));
    }

    private net.minecraft.client.renderer.texture.TextureAtlasSprite particle(net.minecraft.world.item.Item item) {
        //? if >=1.21.4 {
        /*var state = new net.minecraft.client.renderer.item.ItemStackRenderState();
        mc.getItemModelResolver().updateForTopItem(state, new net.minecraft.world.item.ItemStack(item), net.minecraft.world.item.ItemDisplayContext.GROUND, /^? if <1.21.11 {^/false, /^?}^/mc.level, null, 0);
        /^? if >=26.1 {^/
        /^var material = state.pickParticleMaterial(net.minecraft.util.RandomSource.create());
        return material == null ? null : material.sprite();
        ^//^?} else {^/
        return state.pickParticleIcon(net.minecraft.util.RandomSource.create());
        /^?}^/
        *///?} else {
        return mc.getItemRenderer().getItemModelShaper().getItemModel(item).getParticleIcon();
        //?}
    }

    /** Pictures of every rolling stock with every texture and of all items, to find wrong textures */
    private void gallery() throws Exception {
        createWorld();
        step("blocks", () -> client(() -> {
            //? if >=26.1 {
            /*var models = mc.getModelManager().getBlockStateModelSet();
            var missing = models.missingModel().particleMaterial().sprite();
            *///?} else {
            var missing = mc.getModelManager()./*? if >=1.21.11 {*//*getMissingBlockStateModel().particleIcon*//*?} else {*/getMissingModel().getParticleIcon/*?}*/();
            //?}
            BuiltInRegistries.BLOCK.keySet().stream()
                    .filter(id -> id.getNamespace().equals("immersiverailroading"))
                    .forEach(id -> check(/*? if >=26.1 {*//*models.getParticleMaterial*//*?} else {*/mc.getBlockRenderer().getBlockModelShaper().getParticleIcon/*?}*/(BuiltInRegistries.BLOCK.get(id).defaultBlockState())/*? if >=26.1 {*//*.sprite()*//*?}*/ != missing,
                            "No particle texture for " + id));
            BuiltInRegistries.ITEM.keySet().stream()
                    .filter(id -> id.getNamespace().equals("immersiverailroading"))
                    .forEach(id -> check(particle(BuiltInRegistries.ITEM.get(id)) != missing,
                            "No particle texture for item " + id));
            return null;
        }));
        step("track styles", () -> {
            List<String> tracks = cam72cam.immersiverailroading.registry.DefinitionManager.getTrackIDs();
            var beds = List.of(Items.AIR, Items.GRAVEL, Items.GRASS_BLOCK, Items.OAK_PLANKS, Items.PODZOL);
            server(site -> {
                Site.setTime(site.level, 6000);
                for (int i = 0; i < tracks.size() * beds.size(); i++) {
                    int index = i;
                    // Other ground than grass, or a missing face does not show
                    net.minecraft.core.BlockPos.betweenClosed(site.ground.offset(-4, 0, 18 + i * 5), site.ground.offset(14, 0, 22 + i * 5))
                            .forEach(pos -> site.level.setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.SANDSTONE.defaultBlockState()));
                    site.track(0, 20 + i * 5, s -> {
                        s.length = 10;
                        s.track = tracks.get(index / beds.size());
                        s.railBed = new ItemStack(beds.get(index % beds.size()).getDefaultInstance());
                    });
                }
                return null;
            });
            for (int i = 0; i < tracks.size(); i++) {
                look(-3, 4, 20 + i * 5 * beds.size() + 7, -90, 30);
                LOGGER.info("SCENARIO picture style_{} is {}", i, tracks.get(i));
                shot("style_" + i);
                look(-2, 0, 20 + i * 5 * beds.size() + 10, -90, 25);
                shot("style_" + i + "_grass");
            }
        });
        server(site -> {
            Site.setTime(site.level, 6000);
            Config.ConfigBalance.FuelRequired = false;
            site.track(0, -30, s -> s.length = 120);
            return null;
        });
        look(60, 5, -45, 0, 10);
        shot("empty");
        List<String> ids = cam72cam.immersiverailroading.registry.DefinitionManager.getDefinitionNames().stream()
                .filter(id -> java.util.Arrays.stream(System.getProperty("immersiverailroading.gallery", "").split(",")).anyMatch(id::contains)).sorted().toList();
        LOGGER.info("SCENARIO {} definitions", ids.size());
        for (String id : ids) {
            step(id, () -> {
                var definition = Site.definition(id);
                List<String> textures = new ArrayList<>(definition.textureNames.keySet());
                server(site -> {
                    if (stock[0] != null) {
                        site.world.removeEntity(stock[0]);
                    }
                    return null;
                });
                // The old one still collides until it is gone from the world
                sleep(500);
                Vec3d placed = server(site -> {
                    stock[0] = site.stock(IRItems.ITEM_ROLLING_STOCK, id, EntityRollingStock.class, 60, -30);
                    return stock[0].getPosition();
                });
                double length = definition.getLength(stock[0].gauge);
                double distance = Math.max(4, length * 0.65);
                look((int) stock[0].getPosition().x, 1 + length * 0.08, -30 - distance, 0, 5);
                waitFor("stock on the client", 20, () -> client(() -> mc.level.getEntity(stock[0].internal.getId()) != null));
                sleep(1500);
                Vec3d there = server(site -> stock[0].getPosition());
                Vec3d here = client(() -> World.get(mc.level).getEntity(stock[0].getUUID(), EntityRollingStock.class).getPosition());
                LOGGER.info("SCENARIO position of {}: server {}, client {}, player {}", id, there, here, client(() -> mc.player.position()));
                check(there.distanceTo(placed) < 0.5, "Stock moved on its own from " + placed + " to " + there);
                check(there.distanceTo(here) < 0.5, "Client shows the stock at " + here + " instead of " + there);
                for (int i = 0; i < Math.max(1, textures.size()); i++) {
                    String texture = textures.isEmpty() ? null : textures.get(i);
                    if (texture != null) {
                        server(site -> {
                            stock[0].setTexture(texture);
                            return null;
                        });
                        sleep(700);
                        String seen = client(() -> World.get(mc.level).getEntity(stock[0].getUUID(), EntityRollingStock.class).getTexture());
                        check(texture.equals(seen), "Client shows texture '" + seen + "' instead of '" + texture + "'");
                    }
                    String name = id.replaceAll(".*/|[.].*", "") + "_" + i;
                    LOGGER.info("SCENARIO picture {} is {} '{}'", name, id, texture);
                    shot(name);
                }
            });
        }
        step("items", () -> {
            int count = 0;
            prepareTabs();
            for (CreativeModeTab tab : modTabs()) {
                selectTab(tab);
                showPage(tab);
                client(() -> {
                    mc.setScreen(inventory());
                    return null;
                });
                int rows = (displayItems(tab) + 8) / 9;
                int pages = Math.max(1, (rows + 4) / 5);
                for (int page = 0; page < pages; page++) {
                    float scroll = rows <= 5 ? 0 : Math.min(1, page * 5f / (rows - 5));
                    client(() -> {
                        ((CreativeModeInventoryScreen) mc.screen).getMenu().scrollTo(scroll);
                        return null;
                    });
                    sleep(1500);
                    shot("items_" + count + "_" + page);
                }
                closeScreen();
                count++;
            }
        });
    }

    //? if <1.17 {
    /*private void gametests() throws Exception {
        createWorld();
        failures += cam72cam.immersiverailroading.gametest.framework.GameTestRunner.run(mc.getSingleplayerServer(), mc.getSingleplayerServer().getPlayerList().getPlayers().get(0).getLevel(),
                RegistryTests.class, TrackTests.class, StockTests.class, PhysicsTests.class, FeatureTests.class, AugmentTests.class, ProductionTests.class).get(15, java.util.concurrent.TimeUnit.MINUTES);
    }
    *///?}

    private void play() throws Exception {
        createWorld();

        step("tracks", () -> {
            server(site -> {
                Site.setTime(site.level, 6000);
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
            look(4, 1, -3, 0, 35);
            client(() -> {
                // The particles of a broken rail, minecraft shows them with the texture of the block
                net.minecraft.core.BlockPos.betweenClosedStream(mc.player.blockPosition().offset(-6, -3, -2), mc.player.blockPosition().offset(6, 1, 6))
                        .filter(pos -> BuiltInRegistries.BLOCK.getKey(mc.level.getBlockState(pos).getBlock()).getNamespace().equals("immersiverailroading"))
                        .forEach(pos -> mc./*? if >=1.21.11 {*//*level.addDestroyBlockEffect*//*?} else {*/particleEngine.destroy/*?}*/(pos, mc.level.getBlockState(pos)));
                return null;
            });
            sleep(100);
            shot("track_particles");
        });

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
        if (mode.equals("stock")) {
            sleep(1000);
            return;
        }

        step("riding", () -> {
            for (int i : new int[]{0, 2}) {
                server(site -> {
                    site.player.startRiding(stock[i].internal, true/*? if >=1.21.11 {*//*, true*//*?}*/);
                    return null;
                });
                waitFor("riding", 10, () -> mc.player.getVehicle() != null);
                sleep(1000);
                shot("cab_" + i);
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
            server(site -> {
                ((LocomotiveDiesel) stock[0]).setThrottle(0);
                ((LocomotiveDiesel) stock[0]).setTrainBrake(1);
                return null;
            });
            sleep(5000);
        });

        step("lights", () -> {
            double front = server(site -> {
                Site.setTime(site.level, 18000);
                LocomotiveDiesel loco = (LocomotiveDiesel) stock[0];
                loco.setTurnedOn(true);
                // The switch in the cab
                loco.setControlPosition("HEADLIGHTS", 1);
                return loco.getPosition().x;
            });
            look((int) front + 24, 5, -44, 45, 15);
            sleep(3000);
            shot("night_lights_on");
            server(site -> {
                ((LocomotiveDiesel) stock[0]).setControlPosition("HEADLIGHTS", 0);
                return null;
            });
            sleep(3000);
            shot("night_lights_off");
            server(site -> {
                Site.setTime(site.level, 6000);
                return null;
            });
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
            // Only the part of the track that is in the way of something is red
            server(site -> site.level.setBlockAndUpdate(site.ground.offset(5, 1, -60), net.minecraft.world.level.block.Blocks.SANDSTONE.defaultBlockState()));
            sleep(2500);
            shot("blueprint_blocked");
            server(site -> site.level.removeBlock(site.ground.offset(5, 1, -60), false));
            // The bed has to lie along the track
            server(site -> {
                ItemStack blueprint = new ItemStack(IRItems.ITEM_TRACK_BLUEPRINT, 1);
                cam72cam.immersiverailroading.items.nbt.RailSettings.from(blueprint)
                        .with(settings -> settings.railBed = new ItemStack(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GRAVEL))).write(blueprint);
                site.player.setItemInHand(InteractionHand.MAIN_HAND, blueprint.internal());
                return null;
            });
            sleep(1500);
            shot("blueprint_bed");
        });

        step("inventories", () -> {
            for (int i = 0; i < stock.length; i++) {
                EntityRollingStock current = stock[i];
                double x = server(site -> current.getPosition().x);
                look((int) x, 1, -33, 0, 10);
                client(() -> {
                    Entity entity = mc.level.getEntity(current.internal.getId());
                    interact(entity);
                    return null;
                });
                sleep(1200);
                if (mc.player.getVehicle() != null && i != 4) {
                    // The first click enters, the second one opens. The game has to find the vehicle from the inside.
                    // Only between two frames, the game looks for a block first
                    Entity hit = client(() -> mc.hitResult instanceof EntityHitResult found ? found.getEntity() : null);
                    check(hit != null, "Vehicle can not be clicked");
                    check(hit.getId() == current.internal.getId(), "Clicked " + hit + " instead of " + current.internal + ", in " + mc.player.getVehicle());
                    // Like a real click. The mod takes over when the game itself finds the middle of the vehicle too far away
                    client(() -> {
                        // The number of the button is not the same in all versions
                        int button = mc.options.keyUse.getDefaultKey().getValue();
                        boolean vanilla = cam72cam.mod.event.ClientEvents.Hooks.click(button, true);
                        cam72cam.mod.event.ClientEvents.Hooks.click(button, false);
                        return vanilla ? interact(hit) : null;
                    });
                    sleep(1200);
                }
                // The passenger car has none
                check(i == 4 ? mc.player.getVehicle() != null : mc.screen != null, "Nothing opened for " + i + ", player at " + mc.player.position() + ", stock at " + mc.level.getEntity(current.internal.getId()).getBoundingBox());
                shot("inventory_" + i);
                closeScreen();
                server(site -> {
                    site.player.stopRiding();
                    return null;
                });
                // Older clients would ignore the next teleport until they know that they have got off
                waitFor("getting off", 10, () -> mc.player.getVehicle() == null);
                sleep(200);
            }
        });

        step("controls", () -> {
            server(site -> {
                LocomotiveDiesel loco = (LocomotiveDiesel) stock[0];
                loco.setThrottle(0);
                loco.setTurnedOn(false);
                return site.player.startRiding(loco.internal, true/*? if >=1.21.11 {*//*, true*//*?}*/);
            });
            waitFor("riding", 10, () -> mc.player.getVehicle() != null);
            for (KeyTypes key : new KeyTypes[]{KeyTypes.START_STOP_ENGINE, KeyTypes.THROTTLE_UP, KeyTypes.HORN}) {
                client(() -> {
                    new KeyPressPacket(key).sendToServer();
                    return null;
                });
                sleep(700);
            }
            Set<String> sounds = client(this::playing);
            LOGGER.info("SCENARIO playing {}", sounds);
            check(sounds.stream().anyMatch(sound -> sound.contains("horn")), "No horn");
            float throttle = server(site -> ((LocomotiveDiesel) stock[0]).getThrottle());
            boolean on = server(site -> ((LocomotiveDiesel) stock[0]).isTurnedOn());
            check(throttle > 0 && on, "Throttle " + throttle + ", on " + on);
            server(site -> {
                ((LocomotiveDiesel) stock[0]).setThrottle(0);
                ((LocomotiveDiesel) stock[0]).setTrainBrake(1);
                site.player.stopRiding();
                return null;
            });
        });

        step("machines", () -> {
            List<Multiblock> machines = MultiblockRegistry.registered();
            for (int i = 0; i < machines.size(); i++) {
                Multiblock machine = machines.get(i);
                int x = -60 - 40 * i;
                BlockPos part = server(site -> {
                    ItemStack manual = new ItemStack(IRItems.ITEM_MANUAL, 1);
                    ItemManual.Data data = new ItemManual.Data(manual);
                    data.multiblock = machine;
                    data.write();
                    site.level.getChunk(x >> 4, 0);
                    site.move(x, 0);
                    site.use(manual, site.ground.offset(x, 0, 0));
                    BlockPos first = null;
                    for (BlockPos pos : BlockPos.betweenClosed(site.ground.offset(x - 35, 1, -10), site.ground.offset(x + 35, 9, 10))) {
                        if (!site.level.getBlockState(pos).isAir()) {
                            first = pos.immutable();
                            break;
                        }
                    }
                    site.use(new ItemStack(IRItems.ITEM_LARGE_WRENCH, 1), first);
                    // Machines with an inventory open at that part only
                    for (BlockPos pos : BlockPos.betweenClosed(site.ground.offset(x - 35, 1, -10), site.ground.offset(x + 35, 9, 10))) {
                        TileMultiblock tile = site.world.getBlockEntity(new Vec3i(pos), TileMultiblock.class);
                        if (tile != null && tile.getContainer().getSlotCount() > 0) {
                            return pos.immutable();
                        }
                    }
                    return first;
                });
                look(x, 10, -14, 40, 30);
                sleep(1500);
                shot("machine_" + machine.getName().toLowerCase());
                look(part.getX(), 2, part.getZ() - 3, 0, 40);
                client(() -> mc.gameMode.useItemOn(mc.player, /*? if <1.19 {*//*mc.level, *//*?}*/InteractionHand.MAIN_HAND, new BlockHitResult(new Vec3(part.getX() + 0.5, part.getY() + 0.5, part.getZ() + 0.5), Direction.UP, part, false)));
                sleep(1000);
                LOGGER.info("SCENARIO {} opens {}", machine.getName(), mc.screen);
                if (mc.screen != null) {
                    shot("machine_gui_" + machine.getName().toLowerCase());
                }
                closeScreen();
            }
        });

        step("other screens", () -> {
            for (Map.Entry<String, GuiRegistry.GUI> gui : Map.of("config", GuiTypes.CONFIG, "paint_brush", GuiTypes.PAINT_BRUSH, "track_exchanger", GuiTypes.TRACK_EXCHANGER).entrySet()) {
                CustomItem item = switch (gui.getKey()) {
                    case "paint_brush" -> IRItems.ITEM_PAINT_BRUSH;
                    case "track_exchanger" -> IRItems.ITEM_TRACK_EXCHANGER;
                    default -> IRItems.ITEM_LARGE_WRENCH;
                };
                if (item == IRItems.ITEM_PAINT_BRUSH) {
                    look((int) stock[1].getPosition().x, 1, -33, 0, 10);
                    sleep(2000);
                }
                server(site -> {
                    site.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 1).internal());
                    return null;
                });
                sleep(500);
                client(() -> {
                    if (item == IRItems.ITEM_PAINT_BRUSH) {
                        interact(mc.level.getEntity(stock[1].internal.getId()));
                    } else {
                        gui.getValue().open(new cam72cam.mod.entity.Player(mc.player));
                    }
                    return null;
                });
                sleep(800);
                check(mc.screen != null, gui.getKey() + " opens nothing");
                LOGGER.info("SCENARIO {} opens {}", gui.getKey(), mc.screen);
                shot("gui_" + gui.getKey());
                closeScreen();
            }
        });

        step("creative tabs", () -> {
            List<CreativeModeTab> tabs = modTabs();
            LOGGER.info("SCENARIO {} tabs", tabs.size());
            check(!tabs.isEmpty(), "No tabs");
            prepareTabs();
            for (int i = 0; i < tabs.size(); i++) {
                selectTab(tabs.get(i));
                showPage(tabs.get(i));
                client(() -> {
                    mc.setScreen(inventory());
                    return null;
                });
                sleep(1000);
                shot("tab_" + i);
                closeScreen();
            }
        });

        step("reload", () -> {
            Vec3d before = server(site -> stock[2].getPosition());
            UUID id = stock[2].getUUID();
            look((int) before.x - 8, 5, -45, -25, 10);
            leaveWorld();
            openWorld();
            //? if >=1.19.3 {
            String experimental = server(site -> site.level.getServer().registryAccess().registries()
                    .filter(entry -> entry.value().registryLifecycle() != com.mojang.serialization.Lifecycle.stable()).map(entry -> entry.key()./*? if >=1.21.11 {*//*identifier*//*?} else {*/location/*?}*/().toString()).toList().toString());
            check(experimental.equals("[]"), "Experimental registries: " + experimental);
            //?}
            sleep(4000);
            shot("reloaded");
            EntityRollingStock after = server(site -> site.world.getEntity(id, EntityRollingStock.class));
            check(after != null, "Stock is gone");
            check(after.getPosition().distanceTo(before) < 1, "Moved from " + before + " to " + after.getPosition());
            check(client(() -> mc.level.getEntity(after.internal.getId())) != null, "Not on the client");
        });
        new InputScenario(this).run();
    }

    private void closeScreen() throws InterruptedException {
        client(() -> {
            if (mc.screen != null) {
                mc.screen.onClose();
            }
            mc.setScreen(null);
            return null;
        });
        sleep(200);
    }

    /** Finds it by a part of its type, as the names are different outside of the development environment */
    private static Field field(Class<?> owner, String type) {
        for (Field field : owner.getDeclaredFields()) {
            if (field.getGenericType().getTypeName().contains(type)) {
                field.setAccessible(true);
                return field;
            }
        }
        throw new IllegalStateException("No " + type + " in " + owner);
    }

    @SuppressWarnings("unchecked")
    private Set<String> playing() {
        try {
            Field engine = field(SoundManager.class, SoundEngine.class.getName());
            Field playing = field(SoundEngine.class, ChannelAccess.ChannelHandle.class.getName());
            Set<String> names = new TreeSet<>();
            for (SoundInstance sound : ((Map<SoundInstance, ?>) playing.get(engine.get(mc.getSoundManager()))).keySet()) {
                names.add(sound./*? if >=1.21.11 {*//*getIdentifier*//*?} else {*/getLocation/*?}*/().toString());
            }
            return names;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    static void press(net.minecraft.client.KeyMapping key, boolean down) {
        //? if >=1.15 {
        key.setDown(down);
        //?} else {
        /*try {
            for (Field field : net.minecraft.client.KeyMapping.class.getDeclaredFields()) {
                // There is only one of them
                if (field.getType() == boolean.class) {
                    field.setAccessible(true);
                    field.set(key, down);
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        *///?}
    }

    interface Action {
        void run() throws Exception;
    }

    void step(String name, Action action) {
        try {
            LOGGER.info("SCENARIO step {}", name);
            action.run();
        } catch (Throwable e) {
            failures++;
            LOGGER.error("SCENARIO step " + name + " failed", e);
        }
    }

    static void check(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }

    <T> T client(Supplier<T> action) {
        return mc.submit(action).join();
    }

    <T> T server(Function<Site, T> action) {
        return mc.getSingleplayerServer().submit(() -> {
            ServerPlayer player = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
            // Grass of the flat world
            Site site = new Site(player./*? if >=1.21.11 {*//*level*//*?} else if >=1.20 {*/serverLevel/*?} else {*//*getLevel*//*?}*/(), new BlockPos(0, Site.GRASS, 0), player);
            for (int i = 0; i < stock.length; i++) {
                if (stock[i] != null) {
                    EntityRollingStock current = site.world.getEntity(stock[i].getUUID(), EntityRollingStock.class);
                    if (current != stock[i]) {
                        LOGGER.warn("SCENARIO stock {} at {} is now {}, removed: {}, player at {}", i, stock[i].getPosition(), current, stock[i].internal./*? if >=1.17 {*/getRemovalReason()/*?} else {*//*removed*//*?}*/, player.position());
                        stock[i] = current == null ? stock[i] : current;
                    }
                }
            }
            return action.apply(site);
        }).join();
    }

    void look(double x, double y, double z, float yaw, float pitch) throws InterruptedException {
        server(site -> {
            site.player.setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
            site.player.getAbilities().flying = true;
            site.player.onUpdateAbilities();
            site.player.teleportTo(site.level, x + 0.5, site.ground.getY() + 1 + y, z + 0.5/*? if >=1.21.4 {*//*, java.util.Set.of()*//*?}*/, yaw, pitch/*? if >=1.21.4 {*//*, true*//*?}*/);
            return null;
        });
        sleep(1500);
    }

    void shot(String name) throws InterruptedException {
        client(() -> {
            Screenshot.grab(mc.gameDirectory, name + ".png", /*? if <1.17 {*//*mc.getMainRenderTarget().width, mc.getMainRenderTarget().height, *//*?}*/mc.getMainRenderTarget()/*? if >=1.21.11 {*//*, 1*//*?}*/, message -> { });
            return null;
        });
        sleep(300);
    }

    static void sleep(int millis) throws InterruptedException {
        Thread.sleep(millis);
    }

    void waitFor(String what, int seconds, BooleanSupplier condition) throws InterruptedException {
        long end = System.currentTimeMillis() + seconds * 1000L;
        while (!condition.getAsBoolean()) {
            if (System.currentTimeMillis() > end) {
                shot("timeout");
                throw new IllegalStateException("Timeout: " + what + ", screen: " + mc.screen);
            }
            sleep(100);
        }
    }

    /** Fabric API only spreads the tabs over pages when the menu is opened for the first time */
    private void prepareTabs() throws Exception {
        client(() -> {
            mc.setScreen(inventory());
            return null;
        });
        sleep(500);
        closeScreen();
    }

    private static List<CreativeModeTab> modTabs() {
        //? if >=1.20 {
        return BuiltInRegistries.CREATIVE_MODE_TAB.entrySet().stream()
                .filter(entry -> entry.getKey()./*? if >=1.21.11 {*//*identifier*//*?} else {*/location/*?}*/().toString().contains("immersiverailroading"))
                .map(java.util.Map.Entry::getValue).toList();
        //?} else if >=1.19.3 {
        /*return net.minecraft.world.item.CreativeModeTabs.allTabs().stream()
                .filter(tab -> tab.getDisplayName().getString().contains("Immersive Railroading")).toList();
        *///?} else {
        /*return java.util.Arrays.stream(CreativeModeTab.TABS)
                .filter(tab -> /^? if >=1.16 {^/tab.getDisplayName().getString()/^?} else {^//^net.minecraft.client.resources.language.I18n.get(tab.getName())^//^?}^/.contains("Immersive Railroading")).toList();
        *///?}
    }

    private CreativeModeInventoryScreen inventory() {
        return new CreativeModeInventoryScreen(mc.player/*? if >=1.19.3 {*/, mc.player.connection.enabledFeatures(), false/*?}*/);
    }

    private static int displayItems(CreativeModeTab tab) {
        //? if >=1.19.3 {
        return tab.getDisplayItems().size();
        //?} else {
        /*net.minecraft.core.NonNullList<net.minecraft.world.item.ItemStack> items = net.minecraft.core.NonNullList.create();
        tab.fillItemList(items);
        return items.size();
        *///?}
    }

    private static void selectTab(CreativeModeTab tab) throws ReflectiveOperationException {
        //? if >=1.19.3 {
        field(CreativeModeInventoryScreen.class, CreativeModeTab.class.getName()).set(null, tab);
        //?} else {
        /*for (Field field : CreativeModeInventoryScreen.class.getDeclaredFields()) {
            int modifiers = field.getModifiers();
            if (field.getType() == int.class && java.lang.reflect.Modifier.isStatic(modifiers)
                    && !java.lang.reflect.Modifier.isFinal(modifiers) && !field.getName().endsWith("currentPage")) {
                field.setAccessible(true);
                field.set(null, tab.getId());
            }
        }
        *///?}
    }

    /** Older versions of Fabric API do not turn to the page of the selected tab on their own */
    private static void showPage(CreativeModeTab tab) throws ReflectiveOperationException {
        for (Field field : CreativeModeInventoryScreen.class.getDeclaredFields()) {
            if (field.getName().endsWith("currentPage") && field.getType() == int.class) {
                //? if <1.19.3 {
                /*// The first page has 12 tabs, the others keep three of them
                field.setAccessible(true);
                field.set(null, tab.getId() < 12 ? 0 : 1 + (tab.getId() - 12) / 9);
                *///?}
                for (java.lang.reflect.Method method : tab.getClass().getMethods()) {
                    if (method.getName().endsWith("getPage") && method.getParameterCount() == 0) {
                        field.setAccessible(true);
                        field.set(null, method.invoke(tab));
                        return;
                    }
                }
            }
        }
    }
}
