package cam72cam.mod.mixin.fabric;

import cam72cam.mod.platform.transfer.BlockStorages;
import net.minecraft.block.entity.HopperBlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets hoppers use the items of our blocks */
@Mixin(HopperBlockEntity.class)
public class MixinHopperBlockEntity {
    @Inject(method = "getInventoryAt", at = @At("HEAD"), cancellable = true)
    private static void findContainer(World world, double x, double y, double z, CallbackInfoReturnable<Inventory> cir) {
        Inventory container = BlockStorages.container(world.getBlockEntity(new BlockPos(x, y, z)));
        if (container != null) {
            cir.setReturnValue(container);
        }
    }
}
