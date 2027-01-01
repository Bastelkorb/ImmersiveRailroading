package cam72cam.mod.mixin.fabric;

import cam72cam.mod.render.BlockRender;
import java.util.Map;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** The game only knows renderers for its own block entities */
@Mixin(BlockEntityRenderDispatcher.class)
public class MixinBlockEntityRenderDispatcher implements BlockRender.BlockEntityRenderers {
    @Shadow
    @Final
    private Map<Class<? extends BlockEntity>, BlockEntityRenderer<? extends BlockEntity>> renderers;

    @Override
    public void umc$register(Class<? extends BlockEntity> type, BlockEntityRenderer<?> renderer) {
        this.renderers.put(type, renderer);
        renderer.setDispatcher((BlockEntityRenderDispatcher) (Object) this);
    }
}
