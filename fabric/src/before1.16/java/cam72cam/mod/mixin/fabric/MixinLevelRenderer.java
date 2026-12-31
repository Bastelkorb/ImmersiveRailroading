package cam72cam.mod.mixin.fabric;

import cam72cam.mod.event.ClientEvents;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fabric has no event for the outline of blocks in these versions */
@Mixin(LevelRenderer.class)
public class MixinLevelRenderer {
    @Inject(method = "renderHitOutline", at = @At("HEAD"))
    private void onOutline(PoseStack pose, VertexConsumer buffer, Entity camera, double x, double y, double z, BlockPos pos, BlockState state, CallbackInfo ci) {
        ClientEvents.Hooks.mouseover(pose, Minecraft.getInstance().getFrameTime());
    }
}
