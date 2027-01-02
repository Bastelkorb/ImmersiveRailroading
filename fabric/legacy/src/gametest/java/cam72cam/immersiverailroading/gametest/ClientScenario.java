package cam72cam.immersiverailroading.gametest;

import net.minecraft.item.Item;
import net.minecraft.block.Blocks;
import net.minecraft.block.Block;
import net.minecraft.world.level.LevelGeneratorType;
import net.minecraft.world.level.LevelInfo;
import net.minecraft.item.itemgroup.ItemGroup;
import net.minecraft.client.sound.SoundSystem;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ConnectScreen;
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
import net.legacyfabric.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.world.Difficulty;
import net.minecraft.util.Hand;
import net.minecraft.entity.Entity;
import net.minecraft.item.Items;
import net.minecraft.world.GameMode;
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
    static final Logger LOGGER = LogManager.getLogger("ClientScenario");
    private static final int PORT = Integer.getInteger("immersiverailroading.port", 25699);
    private final MinecraftClient mc = MinecraftClient.getInstance();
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
                case "gametests" -> gametests();
                default -> play();
            }
        } catch (Throwable e) {
            failures++;
            LOGGER.error("SCENARIO failed", e);
        }
        LOGGER.info("SCENARIO finished with {} failures", failures);
        Site.failProcessAtExit(failures);
        mc.submit(mc::scheduleStop);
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
        // Minecraft locks its queue of tasks while it runs one. Leaving waits for the network thread, which may wait for that lock.
        java.util.concurrent.FutureTask<Void> leave = new java.util.concurrent.FutureTask<>(() -> {
            // The menu of the game disconnects first. The server sometimes stops because of that before it gets the task that the client then waits for.
            mc.connect(null);
            mc.setScreen(new TitleScreen());
        }, null);
        client(() -> {
            cam72cam.mod.event.ClientEvents.TICK.subscribe(leave);
            return null;
        });
        com.google.common.util.concurrent.Futures.getUnchecked(leave);
    }

    /** The same world once more */
    void openWorld() throws InterruptedException {
        sleep(1000);
        client(() -> {
            mc.startIntegratedServer(world, "scenario", new LevelInfo(0, GameMode.CREATIVE, false, false, LevelGeneratorType.FLAT).enableCommands());
            return null;
        });
        waitFor("world", 60, () -> mc.player != null && mc.currentScreen == null && mc.world != null);
    }

    private void prepare() throws Exception {
        client(() -> {
            mc.options.pauseOnLostFocus = false;
            // Somebody may be typing when the window opens in front of their work. No keyboard has these keys.
            int code = 240;
            for (var key : List.of(mc.options.forwardKey, mc.options.backKey, mc.options.leftKey, mc.options.rightKey, mc.options.jumpKey, mc.options.sneakKey, mc.options.sprintKey,
                    mc.options.inventoryKey, mc.options.dropKey, mc.options.chatKey, mc.options.commandKey)) {
                key.setCode(code++);
            }
            net.minecraft.client.option.KeyBinding.updateKeysByCode();
            mc.options.field_15878 = net.minecraft.class_3319.NONE;
            mc.options.viewDistance = 8;
            mc.options.setSoundVolume(net.minecraft.client.sound.SoundCategory.MASTER, 0.05f);
            return null;
        });
        waitFor("title screen", 120, () -> mc.currentScreen != null);
    }

    net.minecraft.util.ActionResult interact(net.minecraft.entity.Entity entity) {
        return mc.interactionManager.method_12235(mc.player, entity, Hand.MAIN_HAND);
    }

    private void createWorld() throws Exception {
        client(() -> {
            mc.startIntegratedServer(world, "scenario", new LevelInfo(0, GameMode.CREATIVE, false, false, LevelGeneratorType.FLAT).enableCommands());
            for (var rule : List.of("doMobSpawning", "doDaylightCycle", "doWeatherCycle")) {
                mc.getServer().worlds[0].getGameRules().setGameRule(rule, "false");
            }
            mc.getServer().setDifficulty(Difficulty.PEACEFUL);
            return null;
        });
        waitFor("world", 60, () -> mc.player != null && mc.currentScreen == null && mc.world != null);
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
            site.level.getServer().setOnlineMode(false);
            try {
                site.level.getServer().getNetworkIo().bind(InetAddress.getLoopbackAddress(), PORT);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            return null;
        });
        look(32, 5, -15, -25, 10);

        step("guest joins", () -> {
            waitFor("guest", 240, () -> mc.getServer().getPlayerManager().getCurrentPlayerCount() == 2);
            server(site -> {
                ServerPlayerEntity guest = site.level.getServer().getPlayerManager().getPlayers().get(1);
                guest.method_3170(GameMode.CREATIVE);
                guest.abilities.flying = true;
                guest.sendAbilitiesUpdate();
                guest.networkHandler.requestTeleport(stock[0].getPosition().x, Site.GRASS + 2, -3.5, 0, 0);
                return null;
            });
        });

        step("guest drives", () -> {
            double start = stock[0].getPosition().x;
            int id = stock[0].internal.getEntityId();
            // Passengers sit on a seat entity in between, so ask the mod
            waitFor("passenger", 60, () -> client(() -> {
                LocomotiveDiesel seen = World.get(mc.world).getEntity(stock[0].getUUID(), LocomotiveDiesel.class);
                return seen != null && seen.getPassengerCount() == 1;
            }));
            waitFor("movement", 60, () -> stock[0].getPosition().x - start > 10);
            double end = server(site -> stock[0].getPosition().x);
            double seen = client(() -> mc.world.getEntityById(id).x);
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
            waitFor("guest leaves", 90, () -> mc.getServer().getPlayerManager().getCurrentPlayerCount() == 1);
            sleep(1000);
            check(server(site -> stock[0].internal.isAlive() && stock[0].getPassengerCount() == 0), "Stock is gone or still has a passenger");
        });
    }

    private void join() throws Exception {
        client(() -> {
            String address = "127.0.0.1:" + PORT;
            mc.setScreen(new ConnectScreen(new TitleScreen(), mc, "127.0.0.1", PORT));
            return null;
        });
        waitFor("world", 60, () -> mc.player != null && mc.currentScreen == null && mc.world != null);
    }

    private void guest() throws Exception {
        join();
        // The server also moves the player next to the track while it builds and couples the train, which is too early to get on
        waitFor("locomotive", 180, () -> !guestLocos().isEmpty() && mc.player.distanceTo(guestLocos().get(0).internal) < 15 && Math.abs(new cam72cam.mod.entity.Player(mc.player).getPosition().z + 3.5) < 0.5);
        LocomotiveDiesel loco = guestLocos().get(0);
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

        step("sees new track", () -> waitFor("track", 30, () -> client(() -> World.get(mc.world).getBlockEntity(new Vec3i(45, Site.GRASS + 1, 12), TileRailBase.class) != null)));
        if (client(() -> mc.world.playerEntities.stream().anyMatch(player -> player.getGameProfile().getName().equals("Watcher")))) {
            step("sees passenger walk", () -> {
                waitFor("passenger", 60, () -> client(() -> passenger() != null));
                java.util.Set<Long> places = new java.util.TreeSet<>();
                Vec3d last = client(this::passenger);
                double jump = 0;
                long end = System.currentTimeMillis() + 15000;
                while (System.currentTimeMillis() < end) {
                    Vec3d now = client(this::passenger);
                    if (now != null) {
                        jump = Math.max(jump, now.distanceTo(last));
                        places.add(Math.round(now.z));
                        last = now;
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
        LocomotiveDiesel loco = guestLocos().get(0);
        double start = loco.getPosition().x;
        step("sees driver", () -> waitFor("driver", 240, () -> client(() -> loco.getPassengerCount() == 1)));
        step("sees movement", () -> {
            waitFor("movement", 60, () -> loco.getPosition().x - start > 5);
            shot("watcher_sees_driver");
            check(loco.isTurnedOn() && loco.getThrottle() > 0, "Client does not know: on " + loco.isTurnedOn() + ", throttle " + loco.getThrottle());
        });
        step("walks in the coach", () -> new WalkScenario(this, stock).guest());
        client(() -> {
            net.minecraft.client.option.KeyBinding.setKeyPressed(mc.options.sneakKey.getCode(), true);
            return null;
        });
        step("gets off", () -> waitFor("ground", 20, () -> mc.player.getVehicle() == null));
        client(() -> {
            net.minecraft.client.option.KeyBinding.setKeyPressed(mc.options.sneakKey.getCode(), false);
            return null;
        });
        step("driver leaves", () -> waitFor("empty seat", 90, () -> client(() -> loco.getPassengerCount() == 0)));
        leaveWorld();
    }

    /** Where the other player is in the coach, as this client knows it */
    private Vec3d passenger() {
        for (var player : mc.world.playerEntities) {
            if (player.getGameProfile().getName().equals("Watcher") && new cam72cam.mod.entity.Player(player).getRiding() instanceof EntityRollingStock coach) {
                return new Vec3d(player.x, player.y, player.z).subtract(coach.getPosition()).rotateYaw(coach.getRotationYaw());
            }
        }
        return null;
    }

    private List<LocomotiveDiesel> guestLocos() {
        return client(() -> World.get(mc.world).getEntities(LocomotiveDiesel.class));
    }

    private net.minecraft.client.texture.Sprite particle(net.minecraft.item.Item item) {
        return mc.getItemRenderer().getModels().getSprite(item);
    }

    /** Pictures of every rolling stock with every texture and of all items, to find wrong textures */
    private void gallery() throws Exception {
        createWorld();
        step("blocks", () -> client(() -> {
            var missing = mc.getSpriteAtlasTexture().getTexture();
            stream(Block.REGISTRY).map(Block.REGISTRY::getIdentifier)
                    .filter(id -> id.getNamespace().equals("immersiverailroading"))
                    .forEach(id -> check(mc.getBlockRenderManager().getModels().getParticleSprite(Block.REGISTRY.get(id).getDefaultState()) != missing,
                            "No particle texture for " + id));
            stream(Item.REGISTRY).map(Item.REGISTRY::getIdentifier)
                    .filter(id -> id.getNamespace().equals("immersiverailroading"))
                    .forEach(id -> check(particle(Item.REGISTRY.get(id)) != missing,
                            "No particle texture for item " + id));
            return null;
        }));
        step("track styles", () -> {
            List<String> tracks = cam72cam.immersiverailroading.registry.DefinitionManager.getTrackIDs();
            var beds = List.of(new net.minecraft.item.ItemStack(Blocks.AIR), new net.minecraft.item.ItemStack(Blocks.GRAVEL), new net.minecraft.item.ItemStack(Blocks.GRASS), new net.minecraft.item.ItemStack(Blocks.PLANKS), new net.minecraft.item.ItemStack(Blocks.DIRT, 1, 2));
            server(site -> {
                Site.setTime(site.level, 6000);
                for (int i = 0; i < tracks.size() * beds.size(); i++) {
                    int index = i;
                    // Other ground than grass, or a missing face does not show
                    net.minecraft.util.math.BlockPos.iterate(site.ground.add(-4, 0, 18 + i * 5), site.ground.add(14, 0, 22 + i * 5))
                            .forEach(pos -> site.level.setBlockState(pos, net.minecraft.block.Blocks.SANDSTONE.getDefaultState()));
                    site.track(0, 20 + i * 5, s -> {
                        s.length = 10;
                        s.track = tracks.get(index / beds.size());
                        s.railBed = new ItemStack(beds.get(index % beds.size()));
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
                waitFor("stock on the client", 20, () -> client(() -> mc.world.getEntityById(stock[0].internal.getEntityId()) != null));
                sleep(1500);
                Vec3d there = server(site -> stock[0].getPosition());
                Vec3d here = client(() -> World.get(mc.world).getEntity(stock[0].getUUID(), EntityRollingStock.class).getPosition());
                LOGGER.info("SCENARIO position of {}: server {}, client {}, player {}", id, there, here, client(() -> mc.player.getPos()));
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
                        String seen = client(() -> World.get(mc.world).getEntity(stock[0].getUUID(), EntityRollingStock.class).getTexture());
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
            for (ItemGroup tab : modTabs()) {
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
                        ((CreativeInventoryScreen.CreativeScreenHandler) ((CreativeInventoryScreen) mc.currentScreen).screenHandler).scrollItems(scroll);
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

    private void gametests() throws Exception {
        createWorld();
        failures += cam72cam.immersiverailroading.gametest.framework.GameTestRunner.run(mc.getServer(), mc.getServer().getPlayerManager().getPlayers().get(0).getServerWorld(),
                RegistryTests.class, TrackTests.class, StockTests.class, PhysicsTests.class, FeatureTests.class, AugmentTests.class, ProductionTests.class).get(15, java.util.concurrent.TimeUnit.MINUTES);
    }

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
                        s.railBedFill = new ItemStack(new net.minecraft.item.ItemStack(net.minecraft.block.Blocks.DIRT));
                    });
                    z += 25;
                }
                site.player.abilities.flying = true;
                site.player.sendAbilitiesUpdate();
                return null;
            });
            for (int i = 0; i < TrackItems.values().length; i++) {
                look(-6, 9, i * 25 - 6, -60, 35);
                shot("track_" + TrackItems.values()[i].name().toLowerCase());
            }
            look(4, 1, -3, 0, 35);
            client(() -> {
                // The particles of a broken rail, minecraft shows them with the texture of the block
                stream(BlockPos.iterate(new BlockPos(mc.player.x, mc.player.y, mc.player.z).add(-6, -3, -2), new BlockPos(mc.player.x, mc.player.y, mc.player.z).add(6, 1, 6)))
                        .filter(pos -> Block.REGISTRY.getIdentifier(mc.world.getBlockState(pos).getBlock()).getNamespace().equals("immersiverailroading"))
                        .forEach(pos -> mc.particleManager.addBlockBreakParticles(pos, mc.world.getBlockState(pos)));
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

        step("riding", () -> {
            for (int i : new int[]{0, 2}) {
                server(site -> {
                    site.player.startRiding(stock[i].internal, true);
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
            double seen = client(() -> mc.world.getEntityById(stock[0].internal.getEntityId()).x);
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
                site.player.equipStack(Hand.MAIN_HAND, new ItemStack(IRItems.ITEM_TRACK_BLUEPRINT, 1).internal);
                return null;
            });
            sleep(500);
            client(() -> {
                GuiTypes.RAIL.open(new cam72cam.mod.entity.Player(mc.player));
                return null;
            });
            sleep(1000);
            check(mc.currentScreen != null, "No track screen");
            shot("gui_track");
            client(() -> {
                mc.setScreen(null);
                return null;
            });
            look(-3, 1, -60, -90, 35);
            server(site -> {
                site.player.equipStack(Hand.MAIN_HAND, new ItemStack(IRItems.ITEM_TRACK_BLUEPRINT, 1).internal);
                return null;
            });
            sleep(1000);
            shot("blueprint_ghost");
            // Only the part of the track that is in the way of something is red
            server(site -> site.level.setBlockState(site.ground.add(5, 1, -60), net.minecraft.block.Blocks.SANDSTONE.getDefaultState()));
            sleep(2500);
            shot("blueprint_blocked");
            server(site -> site.level.setAir(site.ground.add(5, 1, -60)));
            // The bed has to lie along the track
            server(site -> {
                ItemStack blueprint = new ItemStack(IRItems.ITEM_TRACK_BLUEPRINT, 1);
                cam72cam.immersiverailroading.items.nbt.RailSettings.from(blueprint)
                        .with(settings -> settings.railBed = new ItemStack(new net.minecraft.item.ItemStack(Blocks.GRAVEL))).write(blueprint);
                site.player.equipStack(Hand.MAIN_HAND, blueprint.internal);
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
                    Entity entity = mc.world.getEntityById(current.internal.getEntityId());
                    interact(entity);
                    return null;
                });
                sleep(1200);
                if (mc.player.getVehicle() != null && i != 4) {
                    // The first click enters, the second one opens. The game has to find the vehicle from the inside.
                    // Only between two frames, the game looks for a block first
                    Entity hit = client(() -> mc.result == null ? null : mc.result.entity);
                    check(hit != null, "Vehicle can not be clicked: " + mc.result);
                    check(hit.getEntityId() == current.internal.getEntityId(), "Clicked " + hit + " instead of " + current.internal + ", in " + mc.player.getVehicle());
                    // The mod sends the click itself, the server would ignore the long vehicles as too far away
                    client(() -> cam72cam.mod.event.ClientEvents.Hooks.click(cam72cam.mod.entity.Player.Hand.PRIMARY) ? interact(hit) : null);
                    sleep(1200);
                }
                // The passenger car has none
                check(i == 4 ? mc.player.getVehicle() != null : mc.currentScreen != null, "Nothing opened for " + i + ", player at " + mc.player.getPos() + ", stock at " + mc.world.getEntityById(current.internal.getEntityId()).getBoundingBox());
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
                return site.player.startRiding(loco.internal, true);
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
                    site.use(manual, site.ground.add(x, 0, 0));
                    BlockPos first = null;
                    for (BlockPos pos : BlockPos.iterate(site.ground.add(x - 35, 1, -10), site.ground.add(x + 35, 9, 10))) {
                        if (site.level.getBlockState(pos).getBlock() != Blocks.AIR) {
                            first = pos.toImmutable();
                            break;
                        }
                    }
                    site.use(new ItemStack(IRItems.ITEM_LARGE_WRENCH, 1), first);
                    // Machines with an inventory open at that part only
                    for (BlockPos pos : BlockPos.iterate(site.ground.add(x - 35, 1, -10), site.ground.add(x + 35, 9, 10))) {
                        TileMultiblock tile = site.world.getBlockEntity(new Vec3i(pos), TileMultiblock.class);
                        if (tile != null && tile.getContainer().getSlotCount() > 0) {
                            return pos.toImmutable();
                        }
                    }
                    return first;
                });
                look(x, 10, -14, 40, 30);
                sleep(1500);
                shot("machine_" + machine.getName().toLowerCase());
                look(part.getX(), 2, part.getZ() - 3, 0, 40);
                client(() -> mc.interactionManager.method_13842(mc.player, mc.world, part, Direction.UP, new net.minecraft.util.math.Vec3d(part.getX() + 0.5, part.getY() + 0.5, part.getZ() + 0.5), Hand.MAIN_HAND));
                sleep(1000);
                LOGGER.info("SCENARIO {} opens {}", machine.getName(), mc.currentScreen);
                if (mc.currentScreen != null) {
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
                    site.player.equipStack(Hand.MAIN_HAND, new ItemStack(item, 1).internal);
                    return null;
                });
                sleep(500);
                client(() -> {
                    if (item == IRItems.ITEM_PAINT_BRUSH) {
                        interact(mc.world.getEntityById(stock[1].internal.getEntityId()));
                    } else {
                        gui.getValue().open(new cam72cam.mod.entity.Player(mc.player));
                    }
                    return null;
                });
                sleep(800);
                check(mc.currentScreen != null, gui.getKey() + " opens nothing");
                LOGGER.info("SCENARIO {} opens {}", gui.getKey(), mc.currentScreen);
                shot("gui_" + gui.getKey());
                closeScreen();
            }
        });

        step("creative tabs", () -> {
            List<ItemGroup> tabs = modTabs();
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
            sleep(4000);
            shot("reloaded");
            EntityRollingStock after = server(site -> site.world.getEntity(id, EntityRollingStock.class));
            check(after != null, "Stock is gone");
            check(after.getPosition().distanceTo(before) < 1, "Moved from " + before + " to " + after.getPosition());
            check(client(() -> mc.world.getEntityById(after.internal.getEntityId())) != null, "Not on the client");
        });
        new InputScenario(this).run();
    }

    private static <T> java.util.stream.Stream<T> stream(Iterable<T> all) {
        return java.util.stream.StreamSupport.stream(all.spliterator(), false);
    }

    private void closeScreen() throws InterruptedException {
        client(() -> {
            if (mc.currentScreen != null) {
                mc.player.closeHandledScreen();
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
            Field engine = field(SoundManager.class, SoundSystem.class.getName());
            Field playing = field(SoundSystem.class, SoundInstance.class.getName() + ">");
            Set<String> names = new TreeSet<>();
            for (SoundInstance sound : ((Map<?, SoundInstance>) playing.get(engine.get(mc.getSoundManager()))).values()) {
                names.add(sound.getIdentifier().toString());
            }
            return names;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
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
        return com.google.common.util.concurrent.Futures.getUnchecked(mc.execute(action::get));
    }

    <T> T server(Function<Site, T> action) {
        return com.google.common.util.concurrent.Futures.getUnchecked(mc.getServer().method_10815(() -> {
            ServerPlayerEntity player = mc.getServer().getPlayerManager().getPlayers().get(0);
            // Grass of the flat world
            Site site = new Site(player.getServerWorld(), new BlockPos(0, Site.GRASS, 0), player);
            for (int i = 0; i < stock.length; i++) {
                if (stock[i] != null) {
                    EntityRollingStock current = site.world.getEntity(stock[i].getUUID(), EntityRollingStock.class);
                    if (current != stock[i]) {
                        LOGGER.warn("SCENARIO stock {} at {} is now {}, removed: {}, player at {}", i, stock[i].getPosition(), current, stock[i].internal.removed, player.getPos());
                        stock[i] = current == null ? stock[i] : current;
                    }
                }
            }
            return action.apply(site);
        }));
    }

    void look(double x, double y, double z, float yaw, float pitch) throws InterruptedException {
        server(site -> {
            site.player.equipStack(Hand.MAIN_HAND, net.minecraft.item.ItemStack.EMPTY);
            site.player.abilities.flying = true;
            site.player.sendAbilitiesUpdate();
            site.player.networkHandler.requestTeleport(x + 0.5, site.ground.getY() + 1 + y, z + 0.5, yaw, pitch);
            return null;
        });
        sleep(1500);
    }

    void shot(String name) throws InterruptedException {
        client(() -> {
            net.minecraft.client.util.ScreenshotUtils.method_12154(mc.runDirectory, name + ".png", mc.width, mc.height, mc.getFramebuffer());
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
                throw new IllegalStateException("Timeout: " + what + ", screen: " + mc.currentScreen);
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

    private static List<ItemGroup> modTabs() {
        return java.util.Arrays.stream(ItemGroup.itemGroups)
                .filter(tab -> net.minecraft.client.resource.language.I18n.translate(tab.getTranslationKey()).contains("Immersive Railroading")).toList();
    }

    private CreativeInventoryScreen inventory() {
        return new CreativeInventoryScreen(mc.player);
    }

    private static int displayItems(ItemGroup tab) {
        net.minecraft.util.collection.DefaultedList<net.minecraft.item.ItemStack> items = net.minecraft.util.collection.DefaultedList.of();
        Item.REGISTRY.forEach(item -> item.appendToItemGroup(tab, items));
        return items.size();
    }

    private static void selectTab(ItemGroup tab) throws ReflectiveOperationException {
        for (Field field : CreativeInventoryScreen.class.getDeclaredFields()) {
            int modifiers = field.getModifiers();
            if (field.getType() == int.class && java.lang.reflect.Modifier.isStatic(modifiers)
                    && !java.lang.reflect.Modifier.isFinal(modifiers) && !field.getName().endsWith("currentPage")) {
                field.setAccessible(true);
                field.set(null, tab.getIndex());
            }
        }
    }

    /** Older versions of Fabric API do not turn to the page of the selected tab on their own */
    private static void showPage(ItemGroup tab) throws ReflectiveOperationException {
        for (Field field : CreativeInventoryScreen.class.getDeclaredFields()) {
            if (field.getName().endsWith("currentPage") && field.getType() == int.class) {
                // The first page has 12 tabs, the others keep three of them
                field.setAccessible(true);
                field.set(null, tab.getIndex() < 12 ? 0 : 1 + (tab.getIndex() - 12) / 9);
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
