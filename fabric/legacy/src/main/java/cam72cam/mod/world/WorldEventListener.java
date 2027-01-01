package cam72cam.mod.world;

import net.minecraft.block.BlockState;
import net.minecraft.client.sound.SoundCategory;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.Sound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import org.jetbrains.annotations.Nullable;

/** Used for world event handling, internal */
class WorldEventListener implements net.minecraft.world.WorldEventListener {
    private final cam72cam.mod.world.World world;

    public WorldEventListener(cam72cam.mod.world.World worldWrap) {
        this.world = worldWrap;
    }

    @Override
    public void method_11493(World worldIn, BlockPos pos, BlockState oldState, BlockState newState, int flags) {

    }

    @Override
    public void onLightUpdate(BlockPos pos) {

    }

    @Override
    public void onRenderRegionUpdate(int x1, int y1, int z1, int x2, int y2, int z2) {

    }

    @Override
    public void method_3747(@Nullable PlayerEntity player, Sound soundIn, SoundCategory category, double x, double y, double z, float volume, float pitch) {

    }

    @Override
    public void method_8572(Sound soundIn, BlockPos pos) {

    }

    @Override
    public void addParticle(int particleID, boolean ignoreRange, double xCoord, double yCoord, double zCoord, double xSpeed, double ySpeed, double zSpeed, int... parameters) {

    }

    @Override
    public void method_13696(int id, boolean ignoreRange, boolean p_190570_3_, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, int... parameters) {

    }

    @Override
    public void onEntitySpawned(Entity entityIn) {
        world.onEntityAdded(entityIn);
    }

    @Override
    public void onEntityRemoved(Entity entityIn) {
        world.onEntityRemoved(entityIn);
    }

    @Override
    public void processGlobalEvent(int soundID, BlockPos pos, int data) {

    }

    @Override
    public void processWorldEvent(PlayerEntity player, int type, BlockPos blockPosIn, int data) {

    }

    @Override
    public void setBlockBreakInfo(int breakerId, BlockPos pos, int progress) {

    }
}
