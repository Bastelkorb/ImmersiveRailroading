package cam72cam.immersiverailroading.gametest;

import cam72cam.immersiverailroading.IRItems;
import cam72cam.immersiverailroading.entity.Freight;
import cam72cam.mod.entity.Player;
import cam72cam.mod.platform.item.SlotItemHandler;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory./*? if >=26.1 {*//*ContainerInput*//*?} else {*/ClickType/*?}*/;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.function.BiConsumer;

/** Moving items in the menus of stock, with the clicks the server gets from a player */
public class MenuTests implements FabricGameTest {
    private static final int X = 25;

    private static void withMenu(GameTestHelper helper, String definition, BiConsumer<Site, Freight> test) {
        Site site = new Site(helper, 60, 5);
        site.track(0, 0, s -> s.length = 50);
        Freight stock = site.stock(IRItems.ITEM_ROLLING_STOCK, definition, Freight.class, X, 0);
        site.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        // The first click gets on, the second opens the menu
        Player player = new Player(site.player);
        helper.runAfterDelay(10, () -> stock.onClick(player, Player.Hand.PRIMARY));
        helper.runAfterDelay(20, () -> {
            Player.Hand hand = Player.Hand.PRIMARY;
            String before = "riding " + site.player.getVehicle() + ", hand " + player.getHeldItem(hand) + ", built " + stock.isBuilt()
                    + ", known " + (site.world.getEntity(stock.internal.getId(), Freight.class) == stock);
            Object result = stock.onClick(player, hand);
            Site.check(menu(site) != site.player.inventoryMenu, "No menu opened: " + result + ", " + before);
            test.accept(site, stock);
        });
    }

    private static AbstractContainerMenu menu(Site site) {
        return site.player.containerMenu;
    }

    private static void click(Site site, int slot, int button, boolean shift) {
        menu(site).clicked(slot, button, shift ? /*? if >=26.1 {*//*ContainerInput*//*?} else {*/ClickType/*?}*/.QUICK_MOVE : /*? if >=26.1 {*//*ContainerInput*//*?} else {*/ClickType/*?}*/.PICKUP, site.player);
    }

    private static int count(Freight stock, Item item) {
        int count = 0;
        for (int i = 0; i < stock.cargoItems.getSlotCount(); i++) {
            ItemStack stack = stock.cargoItems.get(i).internal();
            count += stack.getItem() == item ? stack.getCount() : 0;
        }
        return count;
    }

    /** The first slot of the player, those of the stock can be before and after them */
    private static int playerSlot(Site site) {
        for (int i = 0; i < menu(site).slots.size(); i++) {
            if (!(menu(site).getSlot(i) instanceof SlotItemHandler)) {
                return i;
            }
        }
        throw Site.failure("No slots of the player");
    }

    private static String contents(Site site) {
        StringBuilder contents = new StringBuilder();
        for (Slot slot : menu(site).slots) {
            if (!slot.getItem().isEmpty()) {
                contents.append(slot instanceof SlotItemHandler ? "own " : "player ").append(menu(site).slots.indexOf(slot)).append(": ").append(slot.getItem()).append(", ");
            }
        }
        return contents.toString();
    }

    private static int countPlayer(Site site, Item item) {
        int count = 0;
        for (Slot slot : menu(site).slots) {
            count += !(slot instanceof SlotItemHandler) && slot.getItem().getItem() == item ? slot.getItem().getCount() : 0;
        }
        return count;
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void itemsMoveBetweenPlayerAndWagon(GameTestHelper helper) {
        withMenu(helper, StockTests.BOXCAR, (site, wagon) -> {
            int own = playerSlot(site);
            Site.check(own == wagon.cargoItems.getSlotCount() && own > 0, own + " slots for " + wagon.cargoItems.getSlotCount());
            menu(site).getSlot(own).set(new ItemStack(Items.COBBLESTONE, 64));

            // Half of them on the mouse, one into the last slot, the rest into the first
            click(site, own, 1, false);
            click(site, own - 1, 1, false);
            click(site, 0, 0, false);
            Site.check(count(wagon, Items.COBBLESTONE) == 32 && wagon.cargoItems.get(own - 1).getCount() == 1 && menu(site).getSlot(own).getItem().getCount() == 32,
                    count(wagon, Items.COBBLESTONE) + " in the wagon, " + menu(site).getSlot(own).getItem().getCount() + " left");
            // The others with shift, they fill up the first slot
            click(site, own, 0, true);
            Site.check(count(wagon, Items.COBBLESTONE) == 64 && !menu(site).getSlot(own).hasItem(), count(wagon, Items.COBBLESTONE) + " after moving all");
            // And everything back
            click(site, 0, 0, true);
            click(site, own - 1, 0, true);
            int back = countPlayer(site, Items.COBBLESTONE);
            Site.check(count(wagon, Items.COBBLESTONE) == 0 && back == 64, back + " came back, " + count(wagon, Items.COBBLESTONE) + " are left");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void locomotivesOnlyTakeWhatTheyNeed(GameTestHelper helper) {
        withMenu(helper, StockTests.DIESEL, (site, loco) -> {
            int own = playerSlot(site);
            ItemStack cobblestone = new ItemStack(Items.COBBLESTONE, 64);
            menu(site).getSlot(own).set(cobblestone);
            click(site, own, 0, true);
            Site.check(menu(site).getSlot(own).getItem().getCount() == 64, "Shift has moved what the locomotive does not take: " + contents(site));
            for (int i = 0; i < menu(site).slots.size(); i++) {
                if (menu(site).getSlot(i) instanceof SlotItemHandler) {
                    click(site, own, 0, false);
                    click(site, i, 0, false);
                    click(site, own, 0, false);
                }
            }
            Site.check(count(loco, Items.COBBLESTONE) == 0 && menu(site).getSlot(own).getItem().getCount() == 64,
                    count(loco, Items.COBBLESTONE) + " in the locomotive, " + menu(site).getSlot(own).getItem().getCount() + " left");

            menu(site).getSlot(own).set(new ItemStack(Items.SAND, 64));
            click(site, own, 0, true);
            Site.check(loco.cargoItems.get(2).getCount() == 64 && countPlayer(site, Items.SAND) == 0,
                    loco.cargoItems.get(2).getCount() + " sand in the locomotive, " + countPlayer(site, Items.SAND) + " left");
            for (int i = 0; i < menu(site).slots.size(); i++) {
                if (menu(site).getSlot(i) instanceof SlotItemHandler) {
                    click(site, i, 0, true);
                }
            }
            Site.check(count(loco, Items.SAND) == 0 && countPlayer(site, Items.SAND) == 64, countPlayer(site, Items.SAND) + " sand came back");
            helper.succeed();
        });
    }

    /** Otherwise items put into it would be lost */
    @GameTest(template = EMPTY_STRUCTURE)
    public void menuClosesWithoutTheWagon(GameTestHelper helper) {
        withMenu(helper, StockTests.BOXCAR, (site, wagon) -> {
            AbstractContainerMenu menu = menu(site);
            Site.check(menu.stillValid(site.player), "Closes at once");
            wagon.kill();
            helper.runAfterDelay(5, () -> {
                Site.check(!menu.stillValid(site.player), "The menu of a wagon that is gone can still be used");
                helper.succeed();
            });
        });
    }
}
