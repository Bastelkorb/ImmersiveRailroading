package cam72cam.mod.render;

import cam72cam.mod.item.Fuzzy;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.math.Plane;
import cam72cam.mod.platform.client.Batches;
import cam72cam.mod.render.opengl.RenderContext;
import cam72cam.mod.render.opengl.RenderState;
import cam72cam.mod.render.opengl.Texture;
//? if <1.21.11
import cam72cam.mod.render.opengl.Vertices;
import cam72cam.mod.resource.Identifier;
import cam72cam.mod.util.With;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
//? if >=1.15
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.apache.commons.lang3.tuple.Pair;
import util.Matrix4;

import java.util.ArrayList;
import java.util.List;
import java.util.*;

/** A model that can render both standard MC constructs and custom OpenGL */
public class StandardModel {
    private final List<Pair<BlockState, BakedScaledModel>> models = new ArrayList<>();
    private final RandomSource random = RandomSource.create();
    private final List<RenderFunction> custom = new ArrayList<>();
    //Special hack for in-gui/item block model(quads), the quads behave well before 1.17
    private final Map<Pair<BlockState, BakedScaledModel>, LitRenderFunc> inGuiBlock = new HashMap<>();

    /** Hacky way to turn an item into a blockstate, probably has some weird edge cases */
    private static BlockState itemToBlockState(cam72cam.mod.item.ItemStack stack) {
        Block block = Block.byItem(stack.internal().getItem());
        BlockState gravelState = block.defaultBlockState();//.getStateFromMeta(stack.internal.getMetadata());
        if (block instanceof RotatedPillarBlock) {
            gravelState = gravelState.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        }
        return gravelState;
    }

    /** Add a block with a solid color */
    public StandardModel addColorBlock(Color color, Matrix4 transform) {
        return addColorBlock(color, transform, null);
    }

    public StandardModel addColorBlock(Color color, Matrix4 transform, Plane plane) {
        BlockState state = Fuzzy.CONCRETE.enumerate()
                .stream()
                .map(x -> Block.byItem(x.internal().getItem()))
                .filter(x -> x./*? if >=26.4 {*//*defaultMapColor() == net.minecraft.world.level.material.MapColor.DYE_TO_DEFAULT_COLOR.pick(color.internal)*//*?} else if >=1.20 {*/defaultMapColor() == color.internal.getMapColor()/*?} else if >=1.16 {*//*defaultMaterialColor() == color.internal.getMaterialColor()*//*?} else {*//*getMapColor(x.defaultBlockState(), null, null) == color.internal.getMaterialColor()*//*?}*/)
                .map(Block::defaultBlockState)
                .findFirst().get();

        var model = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getBlockModel(state);
        Pair<BlockState, BakedScaledModel> pair = Pair.of(
                state,
                plane == null
                ? new BakedScaledModel(model, transform)
                : new BakedScaledModel(model, transform, plane)
        );
        models.add(pair);
        // An item is always the whole block
        //? if >=1.17
        if (plane == null) inGuiBlock.put(pair, getRenderFunc(new net.minecraft.world.item.ItemStack(state.getBlock().asItem()), transform));
        return this;
    }

    /** Add snow layers */
    public StandardModel addSnow(int layers, Matrix4 transform) {
        return addSnow(layers, transform, null);
    }

    public StandardModel addSnow(int layers, Matrix4 transform, Plane plane) {
        layers = Math.max(1, Math.min(8, layers));
        BlockState state = Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, layers);
        var model = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getBlockModel(state);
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
        var model = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getBlockModel(state);
        //TODO Modify the result of random models to make it not dynamic
        Pair<BlockState, BakedScaledModel> pair = Pair.of(
                state,
                plane == null
                ? new BakedScaledModel(model, transform)
                : new BakedScaledModel(model, transform, plane)
        );
        models.add(pair);
        // An item is always the whole block
        //? if >=1.17
        if (plane == null) inGuiBlock.put(pair, getRenderFunc(bed.internal(), transform));
        return this;
    }

    /** Add item (think dropped item) */
    public StandardModel addItem(ItemStack stack, Matrix4 transform) {
        custom.add((matrix, pt) -> {
            matrix.model_view().multiply(transform);

            drawItem(matrix, stack.internal(), 15728880);
        });
        return this;
    }

    /** Do whatever you want here! */
    public StandardModel addCustom(RenderFunction fn) {
        this.custom.add(fn);
        return this;
    }

    /** Get the quads for the MC standard rendering */
    List<BakedQuad> getQuads(Direction side, RandomSource rand) {
        List<BakedQuad> quads = new ArrayList<>();
        for (Pair<BlockState, BakedScaledModel> model : models) {
            quads.addAll(model.getValue().getQuads(model.getKey(), side, rand));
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

    /** Render only the MC quads in this model */
    public void renderQuads(RenderState state) {
        if (models.isEmpty()) {
            return;
        }

        //? if >=1.21.11 {
        /*cam72cam.mod.render.opengl.GuiModels.draw(state, later -> RenderContext.drawQuads(later, buffer -> putQuads(later, buffer)));
        *///?} else if >=1.17 {
        // Any shader may be the current one, and it may not know blocks
        var type = net.minecraft.client.renderer.RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS);
        type.setupRenderState();
        try (With ctx = RenderContext.apply(state.clone().texture(Texture.wrap(new Identifier(TextureAtlas.LOCATION_BLOCKS))))) {
            BufferBuilder buffer = Vertices.begin(Tesselator.getInstance(), VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
            putQuads(state, buffer);
            Vertices.drawWithShader(buffer);
        } finally {
            type.clearRenderState();
        }
        //?} else {
        /*// The shades are part of the vertices before 1.15, there are no normals
        try (With ctx = RenderContext.apply(state.clone()/^? if <1.15 {^//^.lighting(false)^//^?}^/.texture(Texture.wrap(new Identifier(TextureAtlas.LOCATION_BLOCKS))))) {
            BufferBuilder worldRenderer = Vertices.begin(Tesselator.getInstance(), VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);

            putQuads(state, worldRenderer);
            Vertices.draw(worldRenderer);
        }
        *///?}
    }

    /** How bright the blocks are, the same as for items where these are drawn instead */
    private static int light(RenderState state) {
        //? if >=1.17 {
        return switch (state.getStage()) {
            case GUI, ITEM_IN_GUI, OVERLAY -> 15728880;
            case ITEM_IN_WORLD -> (int) (RenderContext.lastLightY * 65536 + RenderContext.lastLightX);
            default -> 12 << 4;
        };
        //?} else
        /*return 12 << 4;*/
    }

    private void putQuads(RenderState state, BufferBuilder worldRenderer) {
        int light = light(state);
        for (Pair<BlockState, BakedScaledModel> model : models) {
            if ((state.getStage() == RenderContext.Stage.GUI
                    || state.getStage() == RenderContext.Stage.ITEM_IN_WORLD
                    || state.getStage() == RenderContext.Stage.ITEM_IN_GUI
                    || state.getStage() == RenderContext.Stage.OVERLAY)
                && inGuiBlock.containsKey(model)) {
                //Skip here as block's quad behave bad in those consequences
                continue;
            }

            List<BakedQuad> quads = new ArrayList<>();

            //? if >=26.1 {
            /*var tint = Minecraft.getInstance().getBlockColors().getTintSource(model.getLeft(), 0);
            int i = tint == null ? -1 : tint.color(model.getLeft());
            *///?} else
            int i = Minecraft.getInstance().getBlockColors().getColor(model.getLeft(), null, null, 0);
            float f = (float)(i >> 16 & 255) / 255.0F;
            float f1 = (float)(i >> 8 & 255) / 255.0F;
            float f2 = (float)(i & 255) / 255.0F;

            quads.addAll(model.getRight().getQuads(null, null, random));
            for (Direction facing : Direction.values()) {
                quads.addAll(model.getRight().getQuads(null, facing, random));
            }

            //? if >=26.1 {
            /*var instance = new com.mojang.blaze3d.vertex.QuadInstance();
            instance.setColor(i | 0xFF000000);
            instance.setLightCoords(light);
            instance.setOverlayCoords(OverlayTexture.NO_OVERLAY);
            quads.forEach(quad -> worldRenderer.putBakedQuad(new PoseStack().last(), quad, instance));
            *///?} else if >=1.15 {
            quads.forEach(quad -> worldRenderer.putBulkData(new PoseStack().last(), quad, f, f1, f2,/*? if >=1.20.5 {*/ 1.0F,/*?}*/ light, OverlayTexture.NO_OVERLAY));
            //?} else {
            /*quads.forEach(quad -> {
                worldRenderer.putBulkData(quad.getVertices());
                worldRenderer.faceTex2(12 << 4, 12 << 4, 12 << 4, 12 << 4);
                for (int vertex = 1; vertex <= 4; vertex++) {
                    worldRenderer.faceTint(f, f1, f2, vertex);
                }
            });
            *///?}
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
        switch (state.getStage()) {
            case GUI, ITEM_IN_GUI, OVERLAY ->
                    inGuiBlock.forEach((k, v) -> v.render(state.clone(), partialTicks, 15728880));
            case ITEM_IN_WORLD -> {
                    int light = light(state);
                    inGuiBlock.forEach((k, v) -> v.render(state.clone(), partialTicks, light));
            }
        }
    }

    /** Is there anything that's not MC standard in this model? */
    public boolean hasCustom() {
        return !custom.isEmpty();
    }

    private static LitRenderFunc getRenderFunc(net.minecraft.world.item.ItemStack stack, Matrix4 transform) {
        return (matrix, pt, light) -> {
            matrix.model_view().multiply(transform).translate(0.5, 0.5, 0.5);

            Block block = Block.byItem(stack.getItem());
            if (block instanceof RotatedPillarBlock) {
                //Rotate to Z direction
                matrix.model_view().rotate(Math.toRadians(90), 1, 0, 0);
            }
            drawItem(matrix, stack, light);
        };
    }

    private static void drawItem(RenderState state, net.minecraft.world.item.ItemStack stack, int light) {
        //? if >=1.21.11 {
        /*cam72cam.mod.render.opengl.GuiModels.draw(state, later -> {
            try (With ctx = RenderContext.apply(later)) {
                Batches.drawItem(stack, light);
            }
        });
        *///?} else {
        try (With ctx = RenderContext.apply(state)) {
            Batches.drawItem(stack, light);
        }
        //?}
    }

    @FunctionalInterface
    private static interface LitRenderFunc {
        void render(RenderState state, float partialTick, int light);
    }
}
