package cam72cam.mod.render;

import cam72cam.mod.item.ItemStack;
import cam72cam.mod.math.Plane;
import cam72cam.mod.render.opengl.RenderContext;
import cam72cam.mod.render.opengl.RenderState;
import cam72cam.mod.render.opengl.Texture;
import cam72cam.mod.resource.Identifier;
import cam72cam.mod.util.With;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LogBlock;
import net.minecraft.block.SnowLayerBlock;
import net.minecraft.block.WoolBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.util.math.Direction;
import org.apache.commons.lang3.tuple.Pair;
import org.lwjgl.opengl.GL11;
import util.Matrix4;

import java.util.ArrayList;
import java.util.List;

/** A model that can render both standard MC constructs and custom OpenGL */
public class StandardModel {
    private final List<Pair<BlockState, BakedModel>> models = new ArrayList<Pair<BlockState, BakedModel>>() {
        @Override
        public boolean add(Pair<BlockState, BakedModel> o) {
            worldRenderer = null;
            return super.add(o);
        }
    };
    private final List<RenderFunction> custom = new ArrayList<>();

    /** Hacky way to turn an item into a blockstate, probably has some weird edge cases */
    private static BlockState itemToBlockState(cam72cam.mod.item.ItemStack stack) {
        Block block = Block.getBlockFromItem(stack.internal.getItem());
        @SuppressWarnings("deprecation")
        BlockState gravelState = block.stateFromData(stack.internal.getData());
        if (block instanceof LogBlock) {
            gravelState = gravelState.with(LogBlock.LOG_AXIS, LogBlock.Axis.Z);
        }
        return gravelState;
    }

    /** Add a block with a solid color */
    public StandardModel addColorBlock(Color color, Matrix4 transform) {
        return addColorBlock(color, transform, null);
    }

    public StandardModel addColorBlock(Color color, Matrix4 transform, Plane plane) {
        BlockState state = Blocks.CONCRETE.getDefaultState();
        state = state.with(WoolBlock.COLOR, color.internal);
        BakedModel model = MinecraftClient.getInstance().getBlockRenderManager().getModels().getBakedModel(state);
        models.add(Pair.of(
                state,
                plane == null
                        ? new BakedScaledModel(model, transform)
                        : new BakedScaledModel(model, transform, plane)
        ));
        return this;
    }

    /** Add snow layers */
    public StandardModel addSnow(int layers, Matrix4 transform) {
        return addSnow(layers, transform, null);
    }

    public StandardModel addSnow(int layers, Matrix4 transform, Plane plane) {
        layers = Math.max(1, Math.min(8, layers));
        BlockState state = Blocks.SNOW_LAYER.getDefaultState().with(SnowLayerBlock.LAYERS, layers);
        BakedModel model = MinecraftClient.getInstance().getBlockRenderManager().getModels().getBakedModel(state);
        models.add(Pair.of(
                state,
                plane == null
                        ? new BakedScaledModel(model, transform)
                        : new BakedScaledModel(model, transform, plane)
        ));
        return this;
    }

    /** Add item as a block (best effort) */
    public StandardModel addItemBlock(ItemStack bed, Matrix4 transform) {
        return addItemBlock(bed, transform, null);
    }

    public StandardModel addItemBlock(ItemStack bed, Matrix4 transform, Plane plane) {
        BlockState state = itemToBlockState(bed);
        BakedModel model = MinecraftClient.getInstance().getBlockRenderManager().getModels().getBakedModel(state);
        models.add(Pair.of(
                state,
                plane == null
                        ? new BakedScaledModel(model, transform)
                        : new BakedScaledModel(model, transform, plane)
        ));
        return this;
    }

    /** Add item (think dropped item) */
    public StandardModel addItem(ItemStack stack, Matrix4 transform) {
        custom.add((matrix, pt) -> {
            // Hack GLStateManager...
            GlStateManager.method_12288(GlStateManager.class_2870.SRC_ALPHA, GlStateManager.class_2866.ONE_MINUS_SRC_ALPHA, GlStateManager.class_2870.ONE, GlStateManager.class_2866.ZERO);

            matrix.model_view().multiply(transform);
            try (With ctx = RenderContext.apply(matrix)) {
                MinecraftClient.getInstance().getItemRenderer().method_12458(stack.internal, ModelTransformation.Mode.NONE);
            }
        });
        return this;
    }

    /** Do whatever you want here! */
    public StandardModel addCustom(RenderFunction fn) {
        this.custom.add(fn);
        return this;
    }

    /** Get the quads for the MC standard rendering */
    List<BakedQuad> getQuads(Direction side, long rand) {
        List<BakedQuad> quads = new ArrayList<>();
        for (Pair<BlockState, BakedModel> model : models) {
            quads.addAll(model.getValue().method_12502(model.getKey(), side, rand));
        }

        return quads;
    }

    /** Render this entire model
     * @param state*/
    public void render(RenderState state) {
        render(0, state);
    }

    /** Render this entire model (partial tick aware) */
    public void render(float partialTicks, RenderState state) {
        renderCustom(state, partialTicks);
        renderQuads(state);
    }

    private BufferBuilder worldRenderer = null;
    /** Render only the MC quads in this model
     * @param state*/
    public void renderQuads(RenderState state) {
        if (worldRenderer == null) {
            List<BakedQuad> quads = new ArrayList<>();
            for (Pair<BlockState, BakedModel> model : models) {
                quads.addAll(model.getRight().method_12502(model.getLeft(), null, 0));
                for (Direction facing : Direction.values()) {
                    quads.addAll(model.getRight().method_12502(model.getLeft(), facing, 0));
                }

            }
            if (quads.isEmpty()) {
                return;
            }

            MinecraftClient.getInstance().getTextureManager().bindTexture(SpriteAtlasTexture.BLOCK_ATLAS_TEX);

            worldRenderer = new BufferBuilder(2048) {
                @Override
                public void reset() {
                    //super.reset();
                }
            };
            worldRenderer.begin(GL11.GL_QUADS, VertexFormats.BLOCK);
            quads.forEach(quad -> worldRenderer.putArray(quad.getVertexData()));
            worldRenderer.end();
        }
        try (With ctx = RenderContext.apply(state.clone().texture(Texture.wrap(new Identifier(SpriteAtlasTexture.BLOCK_ATLAS_TEX))))) {
            new BufferRenderer().draw(worldRenderer);
        }
    }

    /** Render the OpenGL parts directly
     * @param state*/
    public void renderCustom(RenderState state) {
        renderCustom(state, 0);
    }

    /** Render the OpenGL parts directly (partial tick aware) */
    public void renderCustom(RenderState state, float partialTicks) {
        custom.forEach(cons -> cons.render(state.clone(), partialTicks));
    }

    /** Is there anything that's not MC standard in this model? */
    public boolean hasCustom() {
        return !custom.isEmpty();
    }
}
