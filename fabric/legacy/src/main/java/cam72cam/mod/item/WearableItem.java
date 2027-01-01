package cam72cam.mod.item;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;

/** Item which decides on its own where it can be worn */
public interface WearableItem {
    boolean isValidArmor(ItemStack stack, EquipmentSlot slot, Entity entity);
}
