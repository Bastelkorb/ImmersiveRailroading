package cam72cam.mod.render;

import net.fabricmc.fabric.api.renderer.v1.model.FabricBakedModel;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.RandomSource;

/** Fabric adds its interface to all models by itself, but older versions do not show that to the compiler */
abstract class EmittedModel implements BakedModel, FabricBakedModel {
    //? if <1.19.4 {
    /*@Override
    public void emitItemQuads(net.minecraft.world.item.ItemStack stack, java.util.function.Supplier<RandomSource> randomSupplier,
                              net.fabricmc.fabric.api.renderer.v1.render.RenderContext context) {
        context.fallbackConsumer().accept(this);
    }
    *///?}
}
