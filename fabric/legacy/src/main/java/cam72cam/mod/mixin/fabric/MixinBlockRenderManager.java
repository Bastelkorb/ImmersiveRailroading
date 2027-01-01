package cam72cam.mod.mixin.fabric;

import cam72cam.mod.render.BlockRender;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.texture.Sprite;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;

/** Our models depend on the block entity, while the game only tells them the state */
@Mixin(BlockRenderManager.class)
public class MixinBlockRenderManager {
    @WrapMethod(method = "renderBlock")
    private boolean renderBlock(BlockState state, BlockPos pos, BlockView world, BufferBuilder buffer, Operation<Boolean> original) {
        BlockRender.beginBlock(world.getBlockEntity(pos));
        try {
            return original.call(state, pos, world, buffer);
        } finally {
            BlockRender.endBlock();
        }
    }

    @WrapMethod(method = "renderDamage")
    private void renderDamage(BlockState state, BlockPos pos, Sprite sprite, BlockView world, Operation<Void> original) {
        BlockRender.beginBlock(world.getBlockEntity(pos));
        try {
            original.call(state, pos, sprite, world);
        } finally {
            BlockRender.endBlock();
        }
    }
}
