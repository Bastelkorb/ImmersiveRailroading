package cam72cam.mod.mixin.fabric;

import cam72cam.mod.item.WearableItem;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.slot.Slot;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Items may decide on their own where they can be worn */
@Mixin(targets = "net.minecraft.screen.PlayerScreenHandler$1")
public abstract class MixinArmorSlot extends Slot {
    private MixinArmorSlot(Inventory inventory, int index, int x, int y) {
        super(inventory, index, x, y);
    }

    @Inject(method = "canInsert", at = @At("HEAD"), cancellable = true)
    private void canWear(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack.getItem() instanceof WearableItem && this.inventory instanceof PlayerInventory) {
            // The slots of the inventory are in the order of the armor, from the feet on
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                if (slot.getType() == EquipmentSlot.Type.ARMOR && ((PlayerInventory) this.inventory).field_15082.size() + slot.method_13032() == ((SlotAccessor) this).getInvSlot()) {
                    cir.setReturnValue(((WearableItem) stack.getItem()).isValidArmor(stack, slot, ((PlayerInventory) this.inventory).player));
                }
            }
        }
    }
}
