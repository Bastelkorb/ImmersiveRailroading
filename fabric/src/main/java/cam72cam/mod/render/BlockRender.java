package cam72cam.mod.render;

import cam72cam.mod.event.CommonEvents;
import cam72cam.mod.resource.BuiltinPack;
//? if >=1.15 {
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
//?} else {
/*import net.fabricmc.fabric.api.client.render.ColorProviderRegistry;
*///?}
//? if <1.21.4
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import java.nio.charset.StandardCharsets;
import java.util.function.Supplier;
import cam72cam.mod.ModCore;
import cam72cam.mod.block.BlockEntity;
import cam72cam.mod.block.BlockType;
import cam72cam.mod.block.BlockTypeEntity;
import cam72cam.mod.block.tile.TileEntity;
import cam72cam.mod.event.ClientEvents;
import cam72cam.mod.render.opengl.RenderContext;
import cam72cam.mod.render.opengl.RenderState;
import cam72cam.mod.resource.Identifier;
import cam72cam.mod.render.opengl.RenderContext;
import cam72cam.mod.render.opengl.RenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
//? if <1.21.4
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
//? if >=1.17
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GrassColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
//? if >=1.20 {
import net.minecraft.world.level.material.MapColor;
//?} else {
/*import net.minecraft.world.level.material.MaterialColor;
*///?}
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.function.Function;

/**
 * Registry for block rendering (and internal implementation)
 *
 * Currently only supports TE's, not standard blocks
 */
public class BlockRender {
    // Don't need to return a *new* array list for no result
    private static final List<BakedQuad> EMPTY = Collections.emptyList();
    // BlockEntity type -> BlockEntity Renderer
    private static final Map<Identifier, Function<BlockEntity, StandardModel>> renderers = new HashMap<>();
    private static int ticks = 0;

    /**
     * Minecraft only learns about the block entities of a section once the section has been in view. A track would stay
     * invisible until somebody has looked at its first block, no matter how much of the rest is in view.
     */
    private static void showLarge() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            TileEntity.large.clear();
            return;
        }
        if (++ticks % 10 != 0) {
            return;
        }
        List<net.minecraft.world.level.block.entity.BlockEntity> gone = new ArrayList<>();
        List<net.minecraft.world.level.block.entity.BlockEntity> shown = new ArrayList<>();
        for (TileEntity te : TileEntity.large) {
            (te.getLevel() == mc.level && mc.level.getBlockEntity(te.getBlockPos()) == te ? shown : gone).add(te);
        }
        gone.forEach(TileEntity.large::remove);
        if (!gone.isEmpty() || !shown.isEmpty()) {
            mc.levelRenderer.updateGlobalBlockEntities(gone, shown);
        }
    }

    /** Internal, do not use.  Is fired by UMC directly once all blocks are registered */
    public static void registerClientEvents() {
        ClientEvents.TICK.subscribe(BlockRender::showLarge);
        //? if >=1.15 {
        renderers.forEach((type, render) -> {
            /*? if >=1.19.4 {*/BlockEntityRenderers/*?} else if >=1.17 {*//*net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry*//*?} else {*//*net.fabricmc.fabric.api.client.rendereregistry.v1.BlockEntityRendererRegistry.INSTANCE*//*?}*/.register(TileEntity.getType(type), (ted) -> new BlockEntityRenderer<TileEntity>(/*? if <1.17 {*//*ted*//*?}*/) {
        //?} else {
        /*{
            // There is one renderer for each class before 1.15, and all blocks have the same one
            Map<net.minecraft.world.level.block.entity.BlockEntityType<?>, Function<BlockEntity, StandardModel>> byType = new HashMap<>();
            renderers.forEach((type, render) -> byType.put(TileEntity.getType(type), render));
            net.fabricmc.fabric.api.client.render.BlockEntityRendererRegistry.INSTANCE.register(TileEntity.class, new BlockEntityRenderer<TileEntity>() {
        *///?}
                //? if >=1.17 {
                @Override
                public boolean shouldRender(TileEntity p_173568_, Vec3 p_173569_) {
                    return p_173568_.instance() == null || Vec3.atCenterOf(p_173568_.getBlockPos()).closerThan(p_173569_, p_173568_.instance().getRenderDistance());
                }
                //?}

                @Override
                //? if >=1.15 {
                public void render(TileEntity te, float partialTicks, PoseStack var3, MultiBufferSource var4, int combinedLightIn, int var6) {
                //?} else {
                /*public void render(TileEntity te, double x, double y, double z, float partialTicks, int destroyStage) {
                    Function<BlockEntity, StandardModel> render = byType.get(te.getType());
                    if (render == null) {
                        return;
                    }
                    PoseStack var3 = new PoseStack(x, y, z);
                    int combinedLightIn = te.getLevel().getLightColor(te.getBlockPos(), 0);
                *///?}
                    if (ModCore.isInReload()) {
                        return;
                    }

                    BlockEntity instance = te.instance();
                    if (instance == null) {
                        return;
                    }
                    StandardModel model = render.apply(instance);
                    if (model == null) {
                        return;
                    }

                    if (!model.hasCustom()) {
                        return;
                    }

                    RenderType.cutoutMipped().setupRenderState();

                    int j = combinedLightIn % 65536;
                    int k = combinedLightIn / 65536;
                    model.renderCustom(new RenderState(var3).lightmap(j/240f, k/240f).stage(RenderContext.Stage.BLOCK), partialTicks);

                    RenderType.cutoutMipped().clearRenderState();
                }

                @Override
                public boolean shouldRenderOffScreen(TileEntity te) {
                    return true;
                }
            });
        }/*? if >=1.15 {*/)/*?}*/;
    }

    // TODO version for non TE blocks

    public static <T extends BlockEntity> void register(BlockType block, Function<T, StandardModel> model, Class<T> cls) {
        renderers.put(((BlockTypeEntity)block).id, (te) -> model.apply(cls.cast(te)));

        CommonEvents.Block.REGISTER.post(() -> {
            ColorProviderRegistry.BLOCK.register((state, worldIn, pos, tintIndex) -> worldIn != null && pos != null ? BiomeColors.getAverageGrassColor(worldIn, pos) : GrassColor.get(0.5D, 1.0D), block.internal);
            //? if >=1.15
            BlockRenderLayerMap.INSTANCE.putBlock(block.internal, RenderType.cutoutMipped());
        });
        // The real model is put in place below, this keeps minecraft from complaining
        BuiltinPack.addNamespace(block.id.getDomain());
        BuiltinPack.put(new Identifier(block.id.getDomain(), "blockstates/" + block.id.getPath() + ".json"),
                        "{\"variants\": {\"\": {\"model\": \"minecraft:block/air\"}}}".getBytes(StandardCharsets.UTF_8));
        ClientEvents.MODEL_BAKE.subscribe(models -> {
            models.put(new ModelResourceLocation(block.id.internal, ""), new EmittedModel() {
                @Override
                public boolean isVanillaAdapter() {
                    return false;
                }

                @Override
                //? if >=1.21.4 {
                /*public void emitBlockQuads(QuadEmitter emitter, BlockAndTintGetter blockView, BlockState state, BlockPos pos, Supplier<RandomSource> randomSupplier, java.util.function.Predicate<Direction> cullTest) {
                *///?} else {
                public void emitBlockQuads(BlockAndTintGetter blockView, BlockState state, BlockPos pos, Supplier<RandomSource> randomSupplier, net.fabricmc.fabric.api.renderer.v1.render.RenderContext context) {
                //?}
                    if (!(/*? if >=1.20.1 {*/blockView.getBlockEntityRenderData(pos)/*?} else {*//*((net.fabricmc.fabric.api.rendering.data.v1.RenderAttachedBlockView) blockView).getBlockEntityRenderAttachment(pos)*//*?}*/ instanceof TileEntity data) || !cls.isInstance(data.instance())) {
                        return;
                    }
                    StandardModel out = model.apply(cls.cast(data.instance()));
                    if (out == null) {
                        return;
                    }
                    //? if >=1.21.4 {
                    /*RenderMaterial material = net.fabricmc.fabric.api.renderer.v1.Renderer.get().materialFinder().find();
                    *///?} else {
                    QuadEmitter emitter = context.getEmitter();
                    RenderMaterial material = Objects.requireNonNull(RendererAccess.INSTANCE.getRenderer()).materialFinder().find();
                    //?}
                    for (int i = 0; i <= Direction.values().length; i++) {
                        // One last pass for the quads that do not belong to a side
                        Direction side = i < Direction.values().length ? Direction.values()[i] : null;
                        for (BakedQuad quad : out.getQuads(side, randomSupplier.get())) {
                            //? if >=1.16 {
                            emitter.fromVanilla(quad, material, side);
                            //?} else {
                            /*emitter.fromVanilla(quad.getVertices(), 0, false).colorIndex(quad.getTintIndex()).material(material).cullFace(side).nominalFace(quad.getDirection());
                            *///?}
                            emitter.emit();
                        }
                    }
                }

                @Override
                public List<BakedQuad> getQuads(@org.jetbrains.annotations.Nullable BlockState p_235039_, @org.jetbrains.annotations.Nullable Direction p_235040_, RandomSource rand) {
                    return EMPTY;
                }

                @Override
                public boolean useAmbientOcclusion() {
                    return true;
                }

                @Override
                public boolean isGui3d() {
                    return true;
                }

                //? if >=1.15 {
                @Override
                public boolean usesBlockLight() {
                    return false;
                }
                //?}

                //? if <1.21.4 {
                @Override
                public boolean isCustomRenderer() {
                    return false;
                }

                @Override
                public ItemOverrides getOverrides() {
                    return ItemOverrides.EMPTY;
                }
                //?}

                @Override
                public TextureAtlasSprite getParticleIcon() {
                    if (block.internal./*? if >=1.20 {*/defaultMapColor() == MapColor.METAL/*?} else if >=1.16 {*//*defaultMaterialColor() == MaterialColor.METAL*//*?} else {*//*defaultBlockState().getMaterial().getColor() == MaterialColor.METAL*//*?}*/) {
                        return Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getBlockModel(Blocks.IRON_BLOCK.defaultBlockState()).getParticleIcon();
                    }
                    return Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getBlockModel(Blocks.STONE.defaultBlockState()).getParticleIcon();
                }

                @Override
                public ItemTransforms getTransforms() {
                    return ItemTransforms.NO_TRANSFORMS;
                }
            });
        });
    }
}
