package cam72cam.mod.render;

import cam72cam.mod.ModCore;
import cam72cam.mod.block.BlockEntity;
import cam72cam.mod.block.BlockType;
import cam72cam.mod.block.BlockTypeEntity;
import cam72cam.mod.block.tile.TileEntity;
import cam72cam.mod.event.CommonEvents;
import cam72cam.mod.platform.client.Batches;
import cam72cam.mod.render.opengl.RenderContext;
import cam72cam.mod.render.opengl.RenderState;
import cam72cam.mod.resource.BuiltinPack;
import cam72cam.mod.resource.Identifier;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.GrassColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Registry for block rendering (and internal implementation)
 *
 * Currently only supports TE's, not standard blocks
 */
public class BlockRender {
    // BlockEntity type -> BlockEntity Renderer
    private static final Map<Identifier, Function<BlockEntity, StandardModel>> renderers = new HashMap<>();
    /** What is part of the world itself, see {@link Model} */
    private static final Map<BlockType, Function<BlockEntity, StandardModel>> models = new HashMap<>();

    static {
        ModelLoadingPlugin.register(context -> models.forEach((type, model) -> context.registerBlockStateResolver(type.internal, states -> {
            for (BlockState state : type.internal.getStateDefinition().getPossibleStates()) {
                states.setModel(state, new Model(type.internal, model));
            }
        })));
    }

    /** Internal, do not use.  Is fired by UMC directly once all blocks are registered */
    public static void registerClientEvents() {
        renderers.forEach((type, render) -> BlockEntityRenderers.register(/*? if >=26.4 {*//*(net.minecraft.core.WritableRegistry<net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<?, ?>>) net.minecraft.client.core.registries.BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, *//*?}*/TileEntity.getType(type), context -> new Renderer(render)));
    }

    private static class State extends BlockEntityRenderState {
        private BlockEntity instance;
        private float partialTicks;
    }

    private record Renderer(Function<BlockEntity, StandardModel> render) implements BlockEntityRenderer<TileEntity, State> {
        @Override
        public State createRenderState() {
            return new State();
        }

        @Override
        public void extractRenderState(TileEntity te, State state, float partialTicks, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay crumbling) {
            BlockEntityRenderer.super.extractRenderState(te, state, partialTicks, camera, crumbling);
            state.instance = te.instance();
            state.partialTicks = partialTicks;
        }

        @Override
        public boolean shouldRender(TileEntity te, Vec3 camera) {
            return te.instance() == null || Vec3.atCenterOf(te.getBlockPos()).closerThan(camera, te.instance().getRenderDistance());
        }

        @Override
        public boolean shouldRenderOffScreen() {
            return true;
        }

        @Override
        public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            if (ModCore.isInReload() || state.instance == null) {
                return;
            }

            StandardModel model = render.apply(state.instance);
            if (model == null || !model.hasCustom()) {
                return;
            }

            float block = state.lightCoords % 65536 / 240f;
            float sky = state.lightCoords / 65536 / 240f;
            float partialTicks = state.partialTicks;
            Batches.submit(collector, pose, matrices ->
                    model.renderCustom(new RenderState(matrices).lightmap(block, sky).stage(RenderContext.Stage.BLOCK), partialTicks));
        }
    }

    // TODO version for non TE blocks

    public static <T extends BlockEntity> void register(BlockType block, Function<T, StandardModel> model, Class<T> cls) {
        renderers.put(((BlockTypeEntity)block).id, (te) -> model.apply(cls.cast(te)));
        models.put(block, te -> cls.isInstance(te) ? model.apply(cls.cast(te)) : null);

        CommonEvents.Block.REGISTER.post(() -> {
            // The layer is known by each quad since 26.1
            //? if >=26.1 {
            /*BlockColorRegistry.register(List.of(net.minecraft.client.color.block.BlockTintSources.grassBlock()), block.internal);
            *///?} else {
            ColorProviderRegistry.BLOCK.register((state, worldIn, pos, tintIndex) -> worldIn != null && pos != null ? BiomeColors.getAverageGrassColor(worldIn, pos) : GrassColor.get(0.5D, 1.0D), block.internal);
            BlockRenderLayerMap.putBlock(block.internal, ChunkSectionLayer.CUTOUT);
            //?}
        });

        // This keeps minecraft from complaining, the real model is put in place above
        BuiltinPack.addNamespace(block.id.getDomain());
        BuiltinPack.put(new Identifier(block.id.getDomain(), "blockstates/" + block.id.getPath() + ".json"),
                        "{\"variants\": {\"\": {\"model\": \"minecraft:block/air\"}}}".getBytes(StandardCharsets.UTF_8));
    }

    private record Model(Block block, Function<BlockEntity, StandardModel> model) implements BlockStateModel, BlockStateModel.UnbakedRoot {
        @Override
        public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, Predicate<Direction> cullTest) {
            if (!(level.getBlockEntityRenderData(pos) instanceof TileEntity data)) {
                return;
            }

            StandardModel out = model.apply(data.instance());
            if (out == null) {
                return;
            }
            for (int i = 0; i <= Direction.values().length; i++) {
                // One last pass for the quads that do not belong to a side
                Direction side = i < Direction.values().length ? Direction.values()[i] : null;
                for (BakedQuad quad : out.getQuads(side, random)) {
                    emitter.fromBakedQuad(quad);
                    emitter.cullFace(side);
                    emitter.emit();
                }
            }
        }

        @Override
        public void collectParts(RandomSource random, List<BlockModelPart> parts) {
            // Depends on the block entity
        }

        //? if >=26.1 {
        /*@Override
        public net.minecraft.client.resources.model.sprite.Material.Baked particleMaterial() {
            Block similar = block.defaultMapColor() == MapColor.METAL ? Blocks.IRON_BLOCK : Blocks.STONE;
            return Minecraft.getInstance().getModelManager().getBlockStateModelSet().getParticleMaterial(similar.defaultBlockState());
        }

        @Override
        public int materialFlags() {
            return 0;
        }
        *///?} else {
        @Override
        public TextureAtlasSprite particleIcon() {
            Block similar = block.defaultMapColor() == MapColor.METAL ? Blocks.IRON_BLOCK : Blocks.STONE;
            return Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getBlockModel(similar.defaultBlockState()).particleIcon();
        }
        //?}

        @Override
        public BlockStateModel bake(BlockState state, ModelBaker baker) {
            return this;
        }

        @Override
        public Object visualEqualityGroup(BlockState state) {
            return this;
        }

        @Override
        public void resolveDependencies(ResolvableModel.Resolver resolver) {
        }
    }
}
