package cam72cam.mod.render;

import net.minecraft.client.render.model.json.ModelTransformation;
import cam72cam.mod.Config;
import cam72cam.mod.MinecraftClient;
import cam72cam.mod.ModCore;
import cam72cam.mod.event.ClientEvents;
import cam72cam.mod.gui.Progress;
import cam72cam.mod.item.CustomItem;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.render.opengl.RenderContext;
import cam72cam.mod.render.opengl.RenderState;
import cam72cam.mod.resource.BuiltinPack;
import cam72cam.mod.resource.Identifier;
import cam72cam.mod.util.With;
import cam72cam.mod.world.World;
import net.minecraft.block.BlockState;
import net.minecraft.client.class_2876;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.model.json.ModelTransformation.Mode;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.GlAllocationUtils;
import net.minecraft.client.util.ModelIdentifier;
import net.minecraft.util.math.Direction;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import org.jetbrains.annotations.Nullable;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.List;

/** Item Render Registry (Here be dragons...) */
public class ItemRender {
    private static final List<BakedQuad> EMPTY = Collections.emptyList();
    private static final SpriteSheet iconSheet = new SpriteSheet(Config.SpriteSize);

    //String template for simple item models
    private static final String modelTemplate = "models/item/%s.json";
    private static final String jsonTemplate = "{\n" +
                                               "    \"parent\": \"item/generated\",\n" +
                                               "    \"textures\": {\n" +
                                               "        \"layer0\": \"%s\"\n" +
                                               "    }\n" +
                                               "}";
    private static ModelIdentifier modelId(CustomItem item) {
        return new ModelIdentifier(item.getRegistryName().internal, "inventory");
    }

    private static void putModel(CustomItem item) {
        net.minecraft.client.MinecraftClient.getInstance().getItemRenderer().getModels().putModel(item.internal, 0, modelId(item));
    }

    /** Register a simple image for an item */
    public static void register(CustomItem item, Identifier tex) {
        // Link Item to Item Registry Name to find models
        ClientEvents.MODEL_CREATE.subscribe(() -> putModel(item));

        // And put our model data
        BuiltinPack.addNamespace(tex.getDomain());
        String modelPath = String.format(modelTemplate, item.getRegistryName().getPath());
        Identifier ident = new Identifier(item.getRegistryName().getDomain(), modelPath);
        BuiltinPack.put(ident, String.format(jsonTemplate, tex).getBytes(StandardCharsets.UTF_8));

        // The model adds its texture to the texture map. Asking for it again would replace the sprite that the model has.
    }

    /** Register a complex model for an item */
    public static void register(CustomItem item, IItemModel model) {
        // Link Item to Item Registry Name
        ClientEvents.MODEL_CREATE.subscribe(() -> putModel(item));
        // There is no file with this model, which the game would complain about
        BuiltinPack.put(new Identifier(item.getRegistryName().getDomain(), String.format(modelTemplate, item.getRegistryName().getPath())),
                "{\"parent\": \"builtin/entity\"}".getBytes(StandardCharsets.UTF_8));

        // Link Item Registry Name to Custom Model
        ClientEvents.MODEL_BAKE.subscribe(models -> models.put(modelId(item), new BakedItemModel(model)));

        // Hook up Sprite Support (and generation)
        if (model instanceof ISpriteItemModel) {
            ClientEvents.RELOAD.subscribe(() -> {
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
        NONE(Mode.NONE),
        THIRD_PERSON_LEFT_HAND(Mode.THIRD_PERSON_LEFT_HAND),
        THIRD_PERSON_RIGHT_HAND(Mode.THIRD_PERSON_RIGHT_HAND),
        FIRST_PERSON_LEFT_HAND(Mode.FIRST_PERSON_LEFT_HAND),
        FIRST_PERSON_RIGHT_HAND(Mode.FIRST_PERSON_RIGHT_HAND),
        HEAD(Mode.HEAD),
        GUI(Mode.GUI),
        ENTITY(Mode.GROUND),
        FRAME(Mode.FIXED);

        private final Mode type;

        ItemRenderType(Mode type) {
            this.type = type;
        }

        public static ItemRenderType from(Mode cameraTransformType) {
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
                ByteBuffer buff = GlAllocationUtils.allocateByteBuffer(4 * width * height);
                buff.put(ByteBuffer.wrap(Files.readAllBytes(sprite.toPath())));
                buff.flip();
                iconSheet.setSprite(id, buff);
                return;
            } catch (IOException e) {
                e.printStackTrace();
            }
        }


        With restore = OptiFine.overrideFastRender(false);

        Framebuffer fb = new Framebuffer(width, height, true);
        fb.setClearColor(0, 0, 0, 0);
        fb.clear();
        fb.bind(true);

        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();

        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();

        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();

        GL11.glMatrixMode(GL11.GL_MODELVIEW);

        boolean depthEnabled = GL11.glGetBoolean(GL11.GL_DEPTH_TEST);
        int oldDepth = GL11.glGetInteger(GL11.GL_DEPTH_FUNC);

        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LESS);
        GL11.glClearDepth(1);

        model.renderCustom(new RenderState().stage(RenderContext.Stage.ITEM_SPRITE_TEX));

        ByteBuffer buff = GlAllocationUtils.allocateByteBuffer(4 * width * height);
        GL11.glReadPixels(0, 0, width, height, GL12.GL_BGRA, GL11.GL_UNSIGNED_BYTE, buff);

        fb.unbind();
        fb.delete();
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

        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glPopMatrix();

        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPopMatrix();

        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPopMatrix();

        restore.close();
    }

    /** Custom Model where we can hack into the MC render system */
    public static class BakedItemModel implements BakedModel {
        private ItemStack stack;
        private final IItemModel model;
        private ItemRenderType type;


        BakedItemModel(IItemModel model) {
            this.stack = null;
            this.model = model;
            this.type = ItemRenderType.NONE;
        }

        @Override
        public List<BakedQuad> method_12502(@Nullable BlockState state, @Nullable Direction side, long rand) {
            if (stack == null) {
                return EMPTY;
            }

            if (type == ItemRenderType.GUI && model instanceof ISpriteItemModel) {
                iconSheet.renderSprite(((ISpriteItemModel) model).getSpriteKey(stack));
                return EMPTY;
            }

            StandardModel std = model.getModel(MinecraftClient.getPlayer().getWorld(), stack);
            if (std == null) {
                return EMPTY;
            }


            /*
             * I am an evil wizard!
             *
             * So it turns out that I can stick a draw call in here to
             * render my own stuff. This subverts the entire baked model
             * system with a single line of code and injects my own OpenGL
             * payload. Fuck you modeling restrictions.
             *
             * This is probably really fragile if someone calls getQuads
             * before actually setting up the correct GL context.
             */
            if (side == null) {
                RenderState ctx = new RenderState();
                model.applyTransform(stack, type, ctx);
                std.renderCustom(ctx);
            }

            return std.getQuads(side, rand);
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
            return null;
        }

        @Override
        public ModelTransformation getTransformation() {
            return ModelTransformation.NONE;
        }

        @Override
        public class_2876 method_12503() {
            return class_2876.field_13564;
        }

        /** Models neither know the item nor where it is rendered, MixinItemRenderer tells us */
        public void prepare(net.minecraft.item.ItemStack stack, Mode mode) {
            this.stack = new ItemStack(stack);
            this.type = ItemRenderType.from(mode);
        }
    }
}
