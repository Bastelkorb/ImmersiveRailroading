package cam72cam.mod.render;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.class_2876;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.ModelIdentifier;
import net.minecraft.util.math.Direction;
import cam72cam.mod.block.BlockEntity;
import cam72cam.mod.block.BlockType;
import cam72cam.mod.block.BlockTypeEntity;
import cam72cam.mod.block.tile.TileEntity;
import cam72cam.mod.event.ClientEvents;
import cam72cam.mod.render.opengl.RenderContext;
import cam72cam.mod.render.opengl.RenderState;
import net.minecraft.block.material.Material;
import net.minecraft.client.BlockColors;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.color.world.BiomeColors;
import net.minecraft.client.color.world.GrassColors;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.model.BakedQuad;

import org.jetbrains.annotations.Nullable;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Registry for block rendering (and internal implementation)
 *
 * Currently only supports TE's, not standard blocks
 */
public class BlockRender {
    // Don't need to return a *new* array list for no result
    private static final List<BakedQuad> EMPTY = Collections.emptyList();
    // Block coloring (grass) hooks
    private static final List<Runnable> colors = new ArrayList<>();
    // BlockEntity type -> BlockEntity Renderer
    private static final Map<Class<? extends BlockEntity>, Function<BlockEntity, StandardModel>> renderers = new HashMap<>();
    // Internal hack for globally rendered TE's
    private static List<net.minecraft.block.entity.BlockEntity> prev = new ArrayList<>();

    static {
        ClientEvents.TICK.subscribe(() -> {
            if (MinecraftClient.getInstance().world == null) {
                return;
            }
            /*
            Find all UMC TEs
            Create new array to prevent CME's with poorly behaving mods
            TODO: Opt out of renderGlobal!
             */
            List<net.minecraft.block.entity.BlockEntity> tes = new ArrayList<>(MinecraftClient.getInstance().world.blockEntities).stream()
                    .filter(x -> x instanceof TileEntity && ((TileEntity) x).isLoaded() && x.getSquaredRenderDistance() > 0)
                    .collect(Collectors.toList());
            if (MinecraftClient.getInstance().world.getLastUpdateTime() % 20 == 1) {
                prev = new ArrayList<>(MinecraftClient.getInstance().world.blockEntities).stream()
                        .filter(x -> x instanceof TileEntity)
                        .collect(Collectors.toList());
            }
            MinecraftClient.getInstance().worldRenderer.updateNoCullingBlockEntities(prev, tes);
            prev = tes;
        });
    }

    /** Internal, do not use.  Is fired by UMC directly */
    public static void onPostColorSetup() {
        colors.forEach(Runnable::run);

        ((BlockEntityRenderers) BlockEntityRenderDispatcher.INSTANCE).umc$register(TileEntity.class, new BlockEntityRenderer<TileEntity>() {
            @Override
            public void render(TileEntity te, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
                BlockEntity instance = te.instance();
                if (instance == null) {
                    return;
                }
                Class<? extends BlockEntity> cls = instance.getClass();
                Function<BlockEntity, StandardModel> renderer = renderers.get(cls);
                if (renderer == null) {
                    return;
                }

                StandardModel model = renderer.apply(instance);
                if (model == null) {
                    return;
                }

                if (!model.hasCustom()) {
                    return;
                }

                model.renderCustom(new RenderState().translate(x, y, z).stage(RenderContext.Stage.BLOCK), partialTicks);
            }

            /** Is it visible if its chunk is not? */
            @Override
            public boolean method_12410(TileEntity te) {
                return true;
            }
        });
    }

    /** Implemented by MixinBlockEntityRenderDispatcher */
    public interface BlockEntityRenderers {
        void umc$register(Class<? extends net.minecraft.block.entity.BlockEntity> type, BlockEntityRenderer<?> renderer);
    }

    /** The block whose quads are collected by this thread. Models only get to know the state of a block, see MixinBlockRenderManager */
    private static final ThreadLocal<BlockEntity> current = new ThreadLocal<>();

    public static void beginBlock(net.minecraft.block.entity.BlockEntity entity) {
        current.set(entity instanceof TileEntity && ((TileEntity) entity).isLoaded() ? ((TileEntity) entity).instance() : null);
    }

    public static void endBlock() {
        current.remove();
    }

    // TODO version for non TE blocks

    public static <T extends BlockEntity> void register(BlockType block, Function<T, StandardModel> model, Class<T> cls) {
        renderers.put(cls, (te) -> model.apply(cls.cast(te)));

        colors.add(() -> {
            BlockColors blockColors = MinecraftClient.getInstance().method_12144();
            blockColors.method_12158((state, worldIn, pos, tintIndex) -> worldIn != null && pos != null ? BiomeColors.getGrassColor(worldIn, pos) : GrassColors.getColor(0.5D, 1.0D), block.internal);
        });

        ClientEvents.MODEL_BAKE.subscribe(models -> {
            models.put(new ModelIdentifier(block.id.internal, "normal"), new BakedModel() {
                @Override
                public List<BakedQuad> method_12502(@Nullable BlockState state, @Nullable Direction side, long rand) {
                    if (block instanceof BlockTypeEntity) {
                        BlockEntity data = current.get();
                        if (!cls.isInstance(data)) {
                            return EMPTY;
                        }
                        StandardModel out = model.apply(cls.cast(data));
                        if (out == null) {
                            return EMPTY;
                        }
                        return out.getQuads(side, rand);
                    } else {
                        // TODO
                        return EMPTY;
                    }
                }

                @Override
                public boolean useAmbientOcclusion() {
                    return true;
                }

                @Override
                public boolean hasDepth() {
                    return true;
                }

                @Override
                public boolean isBuiltin() {
                    return false;
                }

                @Override
                public Sprite getParticleSprite() {
                    BlockState look = (block.internal.getDefaultState().getMaterial() == Material.IRON ? Blocks.IRON_BLOCK : Blocks.STONE).getDefaultState();
                    return MinecraftClient.getInstance().getBlockRenderManager().getModels().getBakedModel(look).getParticleSprite();
                }

                @Override
                public ModelTransformation getTransformation() {
                    return ModelTransformation.NONE;
                }

                @Override
                public class_2876 method_12503() {
                    return class_2876.field_13564;
                }
            });
        });
    }
}
