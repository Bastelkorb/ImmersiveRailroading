package cam72cam.immersiverailroading.gametest;

import cam72cam.immersiverailroading.Config;
import cam72cam.immersiverailroading.ConfigGraphics;
import cam72cam.immersiverailroading.IRItems;
import cam72cam.immersiverailroading.entity.EntityRollingStock;
import cam72cam.immersiverailroading.entity.LocomotiveDiesel;
import cam72cam.immersiverailroading.items.ItemRollingStock;
import cam72cam.mod.entity.Player;
import cam72cam.mod.item.ItemStack;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Hand;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Locale;

/**
 * Looks at and out of vehicles with windows. Every picture of the test coach is taken with and without its panes.
 * What is behind them has to shine through as much as their alpha value says.
 */
class GlassScenario {
    private static final Logger LOGGER = LogManager.getLogger("GlassScenario");
    private static final String COACH = "rolling_stock/passenger/glass_coach.json";
    /** Vehicles which come with the mod, their windows are holes in the texture */
    private static final List<String> OTHERS = List.of("rolling_stock/passenger/p70coach1.json", "rolling_stock/locomotives/class_38.json", "rolling_stock/locomotives/k4_pacific.json");

    private final ClientScenario game;
    private final MinecraftClient mc = MinecraftClient.getInstance();
    private final EntityRollingStock[] stock;

    GlassScenario(ClientScenario game, EntityRollingStock[] stock) {
        this.game = game;
        this.stock = stock;
    }

    void run() throws Exception {
        game.step("build", this::build);
        game.step("one behind the other", () -> {
            game.look(64, 1, -23, 180, 3);
            compare("glass_outside", 2, 0.25, 0.85);
        });
        game.step("from the other side", () -> {
            game.look(66, 1, -41, 0, 3);
            compare("glass_other_side", 2, 0.25, 0.85);
        });
        game.step("along the train", () -> {
            game.look(57, 1.5, -25, -135, 5);
            compare("glass_angle", 1, 0.25, 0.85);
        });
        game.step("water behind", () -> {
            game.look(104, 2.5, -25, 180, 15);
            compare("glass_water", 1, 0.25, 0.85);
        });
        game.step("inside", () -> {
            ride(0);
            turn(150, 5);
            compare("glass_inside", 5, 0.25, 0.85);
            turn(30, 5);
            compare("glass_inside_back", 5, 0.25, 0.85);
            getOff();
        });
        game.step("item", () -> {
            game.client(() -> mc.options.hudHidden = false);
            game.look(57, 1, -60, 180, 0);
            game.server(site -> {
                ItemStack stack = new ItemStack(IRItems.ITEM_ROLLING_STOCK, 1);
                ItemRollingStock.Data data = new ItemRollingStock.Data(stack);
                data.def = Site.definition(COACH);
                data.write();
                site.player.equipStack(Hand.MAIN_HAND, stack.internal);
                return null;
            });
            ClientScenario.sleep(2000);
            game.shot("glass_item");
            game.client(() -> mc.options.hudHidden = true);
        });
        for (String id : OTHERS) {
            String name = id.replaceAll(".*/|[.].*", "");
            game.step(name, () -> {
                game.server(site -> {
                    if (stock[3] != null) {
                        site.world.removeEntity(stock[3]);
                    }
                    return null;
                });
                ClientScenario.sleep(500);
                game.server(site -> stock[3] = site.stock(IRItems.ITEM_ROLLING_STOCK, id, EntityRollingStock.class, 20, -30));
                game.look(20, 2, -22, 180, 5);
                ClientScenario.sleep(3000);
                game.shot("glass_" + name);
                ride(3);
                turn(180, 5);
                game.shot("glass_" + name + "_inside");
                getOff();
            });
        }
        // The light in front of the windows must not get lost
        game.step("headlights", () -> {
            game.server(site -> {
                site.world.removeEntity(stock[3]);
                return null;
            });
            ClientScenario.sleep(500);
            game.server(site -> {
                Site.setTime(site.level, 18000);
                Config.ConfigBalance.FuelRequired = false;
                LocomotiveDiesel loco = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.DIESEL, LocomotiveDiesel.class, 20, -30);
                loco.setTurnedOn(true);
                loco.setControlPosition("HEADLIGHTS", 1);
                return stock[3] = loco;
            });
            game.look(-5, 2, -28, -90, 0);
            ClientScenario.sleep(3000);
            game.shot("glass_night_west");
            game.look(45, 2, -28, 90, 0);
            ClientScenario.sleep(1000);
            game.shot("glass_night_east");
        });
    }

    private void build() throws Exception {
        game.server(site -> {
            Site.setTime(site.level, 6000);
            site.track(0, -30, s -> s.length = 120);
            site.track(40, -35, s -> s.length = 45);
            Block[] stripes = {Blocks.STONE, Blocks.SANDSTONE, Blocks.BRICKS, Blocks.SNOW};
            for (int x = 40; x <= 80; x++) {
                for (int y = 1; y <= 6; y++) {
                    set(site, x, y, -46, stripes[x / 2 % stripes.length]);
                    set(site, x, y, -14, stripes[x / 2 % stripes.length]);
                }
            }
            for (int x = 90; x <= 110; x++) {
                for (int z = -40; z <= -34; z++) {
                    set(site, x, 0, z, Blocks.WATER);
                }
            }
            BlockState glass = Blocks.STAINED_GLASS.stateFromData(11);
            // The game blends these itself, in front of and behind the coaches
            for (int y = 1; y <= 4; y++) {
                set(site, 61, y, -26, glass);
                set(site, 64, y, -41, glass);
                set(site, 65, y, -41, glass);
            }
            stock[0] = site.stock(IRItems.ITEM_ROLLING_STOCK, COACH, EntityRollingStock.class, 60, -30);
            stock[1] = site.stock(IRItems.ITEM_ROLLING_STOCK, COACH, EntityRollingStock.class, 62, -35);
            stock[2] = site.stock(IRItems.ITEM_ROLLING_STOCK, COACH, EntityRollingStock.class, 100, -30);
            return null;
        });
        game.client(() -> mc.options.hudHidden = true);
        ClientScenario.sleep(4000);
    }

    private static void set(Site site, int x, int y, int z, Block block) {
        set(site, x, y, z, block.getDefaultState());
    }

    private static void set(Site site, int x, int y, int z, BlockState state) {
        site.level.setBlockState(site.ground.add(x, y, z), state, 3);
    }

    private void ride(int index) throws Exception {
        game.server(site -> site.player.startRiding(stock[index].internal, true));
        game.waitFor("riding", 10, () -> mc.player.getVehicle() != null);
        ClientScenario.sleep(1000);
    }

    private void getOff() throws Exception {
        game.server(site -> {
            site.player.stopRiding();
            return null;
        });
        game.waitFor("getting off", 10, () -> mc.player.getVehicle() == null);
    }

    private void turn(float yaw, float pitch) throws Exception {
        game.client(() -> {
            mc.focused = false;
            Player player = new Player(mc.player);
            player.setRotationYaw(yaw);
            player.setRotationPitch(pitch);
            mc.player.setHeadYaw(yaw);
            return null;
        });
        ClientScenario.sleep(700);
    }

    /**
     * @param percent how much of the picture has to be covered by glass at least
     * @param least   how much has to shine through at least
     * @param most    and at most
     */
    private void compare(String name, double percent, double least, double most) throws Exception {
        BufferedImage without;
        BufferedImage with;
        game.client(() -> ConfigGraphics.RenderSemiTransparentParts = false);
        try {
            ClientScenario.sleep(500);
            without = picture(name + "_without");
        } finally {
            game.client(() -> ConfigGraphics.RenderSemiTransparentParts = true);
        }
        ClientScenario.sleep(500);
        with = picture(name);

        long count = 0;
        double sumA = 0, sumB = 0, sumAA = 0, sumAB = 0;
        for (int y = 0; y < with.getHeight(); y++) {
            for (int x = 0; x < with.getWidth(); x++) {
                int a = without.getRGB(x, y);
                int b = with.getRGB(x, y);
                int difference = 0;
                for (int shift = 0; shift <= 16; shift += 8) {
                    difference += Math.abs((a >> shift & 0xFF) - (b >> shift & 0xFF));
                }
                if (difference > 20) {
                    // Both kinds of glass have little green
                    double green = a >> 8 & 0xFF;
                    double tinted = b >> 8 & 0xFF;
                    count++;
                    sumA += green;
                    sumB += tinted;
                    sumAA += green * green;
                    sumAB += green * tinted;
                }
            }
        }
        double covered = 100.0 * count / with.getWidth() / with.getHeight();
        double through = count == 0 ? 1 : (sumAB - sumA * sumB / count) / (sumAA - sumA * sumA / count);
        LOGGER.info(String.format(Locale.ROOT, "SCENARIO GLASS %s: covers %.1f %%, %.2f of what is behind shines through", name, covered, through));
        ClientScenario.check(covered >= percent, name + ": glass only covers " + covered + " %");
        ClientScenario.check(through >= least && through <= most, name + ": " + through + " of what is behind the glass shines through");
    }

    private BufferedImage picture(String name) throws Exception {
        File file = new File(new File(mc.runDirectory, "screenshots"), name + ".png");
        file.delete();
        game.shot(name);
        // Is written by another thread
        for (int i = 0; i < 50; i++) {
            try {
                BufferedImage image = file.exists() ? ImageIO.read(file) : null;
                if (image != null) {
                    return image;
                }
            } catch (IOException | RuntimeException e) {
                LOGGER.debug("Not complete yet", e);
            }
            ClientScenario.sleep(100);
        }
        throw new IllegalStateException("No picture " + file);
    }
}
