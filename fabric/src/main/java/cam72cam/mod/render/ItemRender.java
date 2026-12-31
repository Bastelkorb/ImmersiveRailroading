package cam72cam.mod.render;

//? if >=1.15 && <1.21.4
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import cam72cam.mod.Config;
import cam72cam.mod.MinecraftClient;
import cam72cam.mod.ModCore;
import cam72cam.mod.event.ClientEvents;
import cam72cam.mod.event.CommonEvents;
import cam72cam.mod.gui.Progress;
import cam72cam.mod.item.CustomItem;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.render.opengl.RenderContext;
import cam72cam.mod.render.opengl.RenderState;
import cam72cam.mod.resource.BuiltinPack;
import cam72cam.mod.resource.Identifier;
import cam72cam.mod.util.With;
import cam72cam.mod.world.World;
//? if >=1.17 {
import com.mojang.blaze3d.pipeline.TextureTarget;
//?} else {
/*import com.mojang.blaze3d.pipeline.RenderTarget;
*///?}
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
//? if <1.21.4
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.*;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import org.jetbrains.annotations.Nullable;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

/** Item Render Registry (Here be dragons...) */
public class ItemRender {
    private static final List<BakedQuad> EMPTY = Collections.emptyList();
    private static final SpriteSheet iconSheet = new SpriteSheet(Config.SpriteSize);

    //String template for simple item models
    private static final String modelTemplate = "models/item/%s.json";
    private static final String jsonTemplate = """
            {
                "parent": "minecraft:item/generated",
                "textures": {
                    "layer0": "%s"
                }
            }""";

    //? if >=1.21.4 {
    /*/^* There is one more file since 1.21.4, which tells how an item is drawn ^/
    private static void define(Identifier item, String model) {
        BuiltinPack.addNamespace(item.getDomain());
        BuiltinPack.put(new Identifier(item.getDomain(), "items/" + item.getPath() + ".json"),
                        ("{\"model\": " + model + "}").getBytes(StandardCharsets.UTF_8));
    }
    *///?}

    /** Register a simple image for an item */
    public static void register(CustomItem item, Identifier tex) {
        // Put (deferred) our model data
        CommonEvents.Item.REGISTER.post(() -> {
            BuiltinPack.addNamespace(tex.getDomain());
            String modelPath = String.format(modelTemplate, item.getRegistryName().getPath());
            Identifier ident = new Identifier(item.getRegistryName().getDomain(), modelPath);
            BuiltinPack.put(ident, String.format(jsonTemplate, tex).getBytes(StandardCharsets.UTF_8));
            //? if >=1.21.4 {
            /*Identifier id = item.getRegistryName();
            define(id, String.format("{\"type\": \"minecraft:model\", \"model\": \"%s:item/%s\"}", id.getDomain(), id.getPath()));
            *///?}
        });

        ClientEvents.TEXTURE_STITCH.subscribe(evt -> evt.addSprite(tex.internal));
    }

    /** Register a complex model for an item */
    public static void register(CustomItem item, IItemModel model) {
        CommonEvents.Item.REGISTER.post(() -> {
            /*? if >=1.15 && <1.21.4 {*/BuiltinItemRendererRegistry.INSTANCE.register/*?} else {*//*customRenderers.put*//*?}*/(item.internal, new CustomModelRenderer(model));
            // The real model is put in place below, this keeps minecraft from complaining
            Identifier id = item.getRegistryName();
            BuiltinPack.addNamespace(id.getDomain());
            //? if >=1.21.4 {
            /*// Only decides about the light in the inventory and the particles when a tool breaks
            BuiltinPack.put(new Identifier(id.getDomain(), String.format(modelTemplate, id.getPath())),
                            "{\"gui_light\": \"front\", \"textures\": {\"particle\": \"minecraft:block/iron_block\"}}".getBytes(StandardCharsets.UTF_8));
            define(id, String.format("{\"type\": \"minecraft:special\", \"base\": \"%s:item/%s\", \"model\": {\"type\": \"%s\"}}", id.getDomain(), id.getPath(), SpecialModel.ID));
            *///?} else {
            BuiltinPack.put(new Identifier(id.getDomain(), String.format(modelTemplate, id.getPath())),
                            "{\"parent\": \"minecraft:builtin/entity\"}".getBytes(StandardCharsets.UTF_8));
            //?}
        });

        // Link Item Registry Name to Custom Model
        //? if <1.21.4 {
        ClientEvents.MODEL_BAKE.subscribe(models -> models.put(/*? if >=1.21 {*/ModelResourceLocation.inventory(item.getRegistryName().internal)/*?} else {*//*new ModelResourceLocation(item.getRegistryName().internal, "inventory")*//*?}*/, new BakedItemModel()));
        //?}

        // Hook up Sprite Support (and generation)
        if (model instanceof ISpriteItemModel) {
            ClientEvents.HACKS.subscribe(() -> {
                List<ItemStack> variants = item.getItemVariants(null);
                Progress.Bar bar = Progress.push(item.getClass().getSimpleName() + " Icon", variants.size());
                for (ItemStack stack : variants) {
                    Identifier id = ((ISpriteItemModel) model).getSpriteKey(stack);
                    bar.step(id.toString());
                    createSprite(id, ((ISpriteItemModel) model).getSpriteModel(stack));
                }
                Progress.pop(bar);
            });
        }
    }

    /** Different contexts in which an item can be rendered */
    public enum ItemRenderType {
        NONE(ItemDisplayContext.NONE),
        THIRD_PERSON_LEFT_HAND(ItemDisplayContext.THIRD_PERSON_LEFT_HAND),
        THIRD_PERSON_RIGHT_HAND(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND),
        FIRST_PERSON_LEFT_HAND(ItemDisplayContext.FIRST_PERSON_LEFT_HAND),
        FIRST_PERSON_RIGHT_HAND(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND),
        HEAD(ItemDisplayContext.HEAD),
        GUI(ItemDisplayContext.GUI),
        ENTITY(ItemDisplayContext.GROUND),
        FRAME(ItemDisplayContext.FIXED);

        private final ItemDisplayContext type;

        ItemRenderType(ItemDisplayContext type) {
            this.type = type;
        }

        public static ItemRenderType from(ItemDisplayContext cameraTransformType) {
            for (ItemRenderType type : values()) {
                if (cameraTransformType == type.type) {
                    return type;
                }
            }
            //We're facing enums added by other mods, use NONE as fallback
            return NONE;
        }
    }

    /** Custom Item Model */
    @FunctionalInterface
    public interface IItemModel {
        /** Provide a model to render */
        StandardModel getModel(World world, ItemStack stack);

        /** Apply GL transformations based on the render context */
        default void applyTransform(ItemStack stack, ItemRenderType type, RenderState ctx) {
            defaultTransform(type, ctx);
            if (type == ItemRenderType.GUI) {
                ctx.stage(RenderContext.Stage.ITEM_IN_GUI);
            } else {
                ctx.stage(RenderContext.Stage.ITEM_IN_WORLD);
            }
        }
        static void defaultTransform(ItemRenderType type, RenderState state) {
            switch (type) {
                case FRAME:
                    state.rotate(90, 0, 1, 0);
                    state.translate(-0.9, 0, 0);
                    break;
                case HEAD:
                    state.translate(-0.5, 1, 0);
                    state.scale(2, 2, 2);
                    break;
            }
        }
    }

    /** Support for turning a custom model into a sprite */
    public interface ISpriteItemModel extends IItemModel {
        /** Unique string to represent this stack */
        Identifier getSpriteKey(ItemStack stack);
        /** Model that should be rendered as a sprite */
        StandardModel getSpriteModel(ItemStack stack);
    }

    /** Internal method to render a model to a framebuffer and drop it in the texture sheet */
    private static void createSprite(Identifier id, StandardModel model) {
        int width = iconSheet.spriteSize;
        int height = iconSheet.spriteSize;
        File sprite = ModCore.cacheFile(new Identifier(id.getDomain(),id.getPath() + "_sprite" + iconSheet.spriteSize + ".raw"));
        if (sprite.exists()) {
            try {
                ByteBuffer buff = BufferUtils.createByteBuffer(4 * width * height);
                buff.put(ByteBuffer.wrap(Files.readAllBytes(sprite.toPath())));
                buff.flip();
                iconSheet.setSprite(id, buff);
                return;
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        With restore = OptiFine.overrideFastRender(false);
        //? if >=1.17
        RenderType.cutout().setupRenderState();

        var fb = new /*? if >=1.17 {*/TextureTarget/*?} else {*//*RenderTarget*//*?}*/(width, height, true/*? if <1.21.4 {*/, true/*?}*/);
        fb.setClearColor(0, 0, 0, 0);
        fb.clear(/*? if <1.21.4 {*/Minecraft.ON_OSX/*?}*/);
        fb.bindWrite(true);

        try (With with = resetMatrices()) {
            boolean depthEnabled = GL11.glGetBoolean(GL11.GL_DEPTH_TEST);
            int oldDepth = GL11.glGetInteger(GL11.GL_DEPTH_FUNC);

            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthFunc(GL11.GL_LESS);
            GL11.glClearDepth(1);

            model.renderCustom(new RenderState().stage(RenderContext.Stage.ITEM_SPRITE_TEX));

            fb.bindRead();
            ByteBuffer buff = ByteBuffer.allocateDirect(4 * width * height);
            GL11.glReadPixels(0, 0, width, height, GL12.GL_BGRA, GL11.GL_UNSIGNED_BYTE, buff);
            fb.unbindRead();

            fb.unbindWrite();
            fb.destroyBuffers();

            GL11.glDepthFunc(oldDepth);

            iconSheet.setSprite(id, buff);

            try {
                byte[] data = new byte[buff.capacity()];
                buff.get(data);
                Files.write(sprite.toPath(), data);
            } catch (IOException e) {
                ModCore.catching(e);
                sprite.delete();
            }

            if (!depthEnabled) {
                GL11.glDisable(GL11.GL_DEPTH_TEST);
            }
            GL11.glDepthFunc(oldDepth);
        }

        //? if >=1.17
        RenderType.cutout().clearRenderState();
        restore.close();
    }

    private static With resetMatrices() {
        //? if >=1.17 {
        RenderState state = new RenderState();
        state.model_view().setIdentity();
        state.projection().setIdentity();
        return RenderContext.apply(state);
        //?} else {
        /*int[] modes = {GL11.GL_TEXTURE, GL11.GL_PROJECTION, GL11.GL_MODELVIEW};
        for (int mode : modes) {
            GL11.glMatrixMode(mode);
            GL11.glPushMatrix();
            GL11.glLoadIdentity();
        }
        return () -> {
            for (int mode : modes) {
                GL11.glMatrixMode(mode);
                GL11.glPopMatrix();
            }
        };
        *///?}
    }

    //? if <1.16 {
    /*/^* What the item is drawn for at the moment, set by MixinItemRenderer ^/
    public static ItemTransforms.TransformType renderedMode = ItemTransforms.TransformType./^? if >=1.15 {^/NONE/^?} else {^//^GROUND^//^?}^/;
    *///?}

    //? if <1.15 || >=1.21.4 {
    /*private static final Map<net.minecraft.world.item.Item, CustomModelRenderer> customRenderers = new HashMap<>();
    *///?}

    //? if >=1.21.4 {
    /*/^* Hands the items over to their {@link CustomModelRenderer} ^/
    private static class SpecialModel implements net.minecraft.client.renderer.special.SpecialModelRenderer<net.minecraft.world.item.ItemStack> {
        private static final net.minecraft.resources.ResourceLocation ID = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(ModCore.MODID, "item");

        static {
            net.minecraft.client.renderer.special.SpecialModelRenderers.ID_MAPPER.put(ID, Unbaked.CODEC);
        }

        @Override
        public net.minecraft.world.item.ItemStack extractArgument(net.minecraft.world.item.ItemStack stack) {
            return stack;
        }

        @Override
        public void render(@Nullable net.minecraft.world.item.ItemStack stack, ItemDisplayContext mode, PoseStack matrices, MultiBufferSource buffers, int light, int overlay, boolean foil) {
            CustomModelRenderer renderer = stack == null ? null : customRenderers.get(stack.getItem());
            if (renderer != null) {
                renderer.render(stack, mode, matrices, buffers, light, overlay);
            }
        }

        private record Unbaked() implements net.minecraft.client.renderer.special.SpecialModelRenderer.Unbaked {
            private static final com.mojang.serialization.MapCodec<Unbaked> CODEC = com.mojang.serialization.MapCodec.unit(new Unbaked());

            @Override
            public net.minecraft.client.renderer.special.SpecialModelRenderer<?> bake(net.minecraft.client.model.geom.EntityModelSet models) {
                return new SpecialModel();
            }

            @Override
            public com.mojang.serialization.MapCodec<Unbaked> type() {
                return CODEC;
            }
        }
    }
    *///?}

    //? if <1.15 {
    /*
    /^* @return if it is one of ours, see MixinEntityBlockRenderer ^/
    public static boolean renderCustom(net.minecraft.world.item.ItemStack stack) {
        CustomModelRenderer renderer = customRenderers.get(stack.getItem());
        if (renderer != null) {
            renderer.render(stack);
        }
        return renderer != null;
    }
    *///?}

    /** Draws the custom model instead of baked quads */
    private record CustomModelRenderer(IItemModel model) /*? if >=1.21.4 {*//*?} else if >=1.16 {*/implements BuiltinItemRendererRegistry.DynamicItemRenderer/*?} else if >=1.15 {*//*implements net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRenderer*//*?}*/ {
        //? if >=1.15 && <1.21.4
        @Override
        //? if >=1.16 {
        public void render(net.minecraft.world.item.ItemStack internal, ItemDisplayContext mode, PoseStack matrices, MultiBufferSource buffers, int light, int overlay) {
        //?} else if >=1.15 {
        /*public void render(net.minecraft.world.item.ItemStack internal, PoseStack matrices, MultiBufferSource buffers, int light, int overlay) {
            ItemDisplayContext mode = renderedMode;
        *///?} else {
        /*private void render(net.minecraft.world.item.ItemStack internal) {
            ItemDisplayContext mode = renderedMode;
            PoseStack matrices = new PoseStack();
        *///?}
            if (ModCore.isInReload() || !MinecraftClient.isReady()) {
                return;
            }
            ItemStack stack = new ItemStack(internal);
            ItemRenderType type = ItemRenderType.from(mode);

            if (type == ItemRenderType.GUI && model instanceof ISpriteItemModel sprite) {
                iconSheet.renderSprite(sprite.getSpriteKey(stack), new RenderState(matrices)/*? if <1.15 {*//*.lighting(false)*//*?}*/);
                return;
            }

            StandardModel std = model.getModel(MinecraftClient.getPlayer().getWorld(), stack);
            if (std == null) {
                return;
            }

            /*
             * So it turns out that we can stick a draw call in here to render our own stuff.
             * This subverts the entire baked model system and injects our own OpenGL payload.
             */
            RenderType.cutoutMipped().setupRenderState();
            RenderState state = new RenderState(matrices);
            model.applyTransform(stack, type, state);
            // OpenGL already has the light before
            //? if >=1.15 {
            int j = light % 65536;
            int k = light / 65536;
            state.lightmap(j/240f, k/240f);
            RenderContext.lastLightX = j;
            RenderContext.lastLightY = k;
            //?}
            std.render(state);
            RenderType.cutoutMipped().clearRenderState();
        }
    }

    //? if <1.21.4 {
    /** Tells minecraft to use the {@link CustomModelRenderer} */
    private static class BakedItemModel implements BakedModel {
        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand) {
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

        @Override
        public boolean isCustomRenderer() {
            return true;
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            // Shown when a tool breaks. There is no texture of our own in the atlas, use the same one as our blocks
            return Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getBlockModel(Blocks.IRON_BLOCK.defaultBlockState()).getParticleIcon();
        }

        @Override
        public ItemTransforms getTransforms() {
            return ItemTransforms.NO_TRANSFORMS;
        }

        @Override
        public ItemOverrides getOverrides() {
            return ItemOverrides.EMPTY;
        }
    }
    //?}
}
