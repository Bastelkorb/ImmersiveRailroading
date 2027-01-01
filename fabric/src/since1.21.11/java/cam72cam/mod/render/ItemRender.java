package cam72cam.mod.render;

import cam72cam.mod.Config;
import cam72cam.mod.MinecraftClient;
import cam72cam.mod.ModCore;
import cam72cam.mod.event.ClientEvents;
import cam72cam.mod.event.CommonEvents;
import cam72cam.mod.gui.Progress;
import cam72cam.mod.item.CustomItem;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.platform.client.Batches;
import cam72cam.mod.render.opengl.RenderContext;
import cam72cam.mod.render.opengl.RenderState;
import cam72cam.mod.resource.BuiltinPack;
import cam72cam.mod.resource.Identifier;
import cam72cam.mod.util.With;
import cam72cam.mod.world.World;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.lwjgl.BufferUtils;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Item Render Registry (Here be dragons...) */
public class ItemRender {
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

    /** Tells how an item is drawn */
    private static void define(Identifier item, String model, boolean oversized) {
        BuiltinPack.addNamespace(item.getDomain());
        BuiltinPack.put(new Identifier(item.getDomain(), "items/" + item.getPath() + ".json"),
                        ("{\"oversized_in_gui\": " + oversized + ", \"model\": " + model + "}").getBytes(StandardCharsets.UTF_8));
    }

    /** Register a simple image for an item */
    public static void register(CustomItem item, Identifier tex) {
        // Put (deferred) our model data
        CommonEvents.Item.REGISTER.post(() -> {
            BuiltinPack.addNamespace(tex.getDomain());
            String modelPath = String.format(modelTemplate, item.getRegistryName().getPath());
            Identifier ident = new Identifier(item.getRegistryName().getDomain(), modelPath);
            BuiltinPack.put(ident, String.format(jsonTemplate, tex).getBytes(StandardCharsets.UTF_8));
            Identifier id = item.getRegistryName();
            define(id, String.format("{\"type\": \"minecraft:model\", \"model\": \"%s:item/%s\"}", id.getDomain(), id.getPath()), false);
        });
        ClientEvents.TEXTURE_STITCH.subscribe(evt -> evt.addSprite(tex.internal));
    }

    /** Register a complex model for an item */
    public static void register(CustomItem item, IItemModel model) {
        CommonEvents.Item.REGISTER.post(() -> {
            customRenderers.put(item.internal, new CustomModelRenderer(model));
            // The real model is put in place below, this keeps minecraft from complaining
            Identifier id = item.getRegistryName();
            BuiltinPack.addNamespace(id.getDomain());
            // Only decides about the light in the inventory and the particles when a tool breaks
            BuiltinPack.put(new Identifier(id.getDomain(), String.format(modelTemplate, id.getPath())),
                            "{\"gui_light\": \"front\", \"textures\": {\"particle\": \"minecraft:block/iron_block\"}}".getBytes(StandardCharsets.UTF_8));
            define(id, String.format("{\"type\": \"%s\", \"base\": \"%s:item/%s\"}", CustomItemModel.ID, id.getDomain(), id.getPath()),
                   // Other models may be a bit larger than their slot
                   !(model instanceof ISpriteItemModel));
        });
        // Link Item Registry Name to Custom Model
        // Hook up Sprite Support (and generation)
        if (model instanceof ISpriteItemModel) {
            ClientEvents.HACKS.subscribe(() -> {
                //? if >=26.1 {
                /*// The components are only known in a world, but the icons are made before. They only need the custom data
                net.minecraft.core.Holder.Reference<net.minecraft.world.item.Item> holder = item.internal.builtInRegistryHolder();
                net.minecraft.core.component.DataComponentMap known = holder.components;
                if (known == null) {
                    holder.components = net.minecraft.core.component.DataComponents.COMMON_ITEM_COMPONENTS;
                }
                try {
                    createSprites(item, (ISpriteItemModel) model);
                } finally {
                    holder.components = known;
                }
                *///?} else
                createSprites(item, (ISpriteItemModel) model);
            });
        }
    }

    private static void createSprites(CustomItem item, ISpriteItemModel model) {
        List<ItemStack> variants = item.getItemVariants(null);
        Progress.Bar bar = Progress.push(item.getClass().getSimpleName() + " Icon", variants.size());
        for (ItemStack stack : variants) {
            Identifier id = model.getSpriteKey(stack);
            bar.step(id.toString());
            createSprite(id, model.getSpriteModel(stack));
        }
        Progress.pop(bar);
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
        TextureTarget target = new TextureTarget("UMC sprite", width, height, /*? if >=26.3 {*//*com.mojang.renderpearl.api.GpuFormat.RGBA8_UNORM, com.mojang.renderpearl.api.GpuFormat.D32_FLOAT*//*?} else {*/true/*?}*/);
        //? if >=26.3 {
        /*RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(target.getColorTexture(), new org.joml.Vector4f(0), target.getDepthTexture(), 0);
        try (With ignored = RenderContext.drawOn(target); With with = resetMatrices()) {
            model.renderCustom(new RenderState().stage(RenderContext.Stage.ITEM_SPRITE_TEX));
        }
        *///?} else {
        RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(target.getColorTexture(), 0, target.getDepthTexture(), 1);
        GpuTextureView oldColor = RenderSystem.outputColorTextureOverride;
        GpuTextureView oldDepth = RenderSystem.outputDepthTextureOverride;
        RenderSystem.outputColorTextureOverride = target.getColorTextureView();
        RenderSystem.outputDepthTextureOverride = target.getDepthTextureView();
        try (With with = resetMatrices()) {
            model.renderCustom(new RenderState().stage(RenderContext.Stage.ITEM_SPRITE_TEX));
        } finally {
            RenderSystem.outputColorTextureOverride = oldColor;
            RenderSystem.outputDepthTextureOverride = oldDepth;
        }
        //?}

        // It takes a moment until the graphics card has got that far
        GpuBuffer copy = RenderSystem.getDevice().createBuffer(() -> "UMC sprite", GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_MAP_READ, 4L * width * height);
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        Runnable read = () -> {
            byte[] data = new byte[4 * width * height];
            try (/*? if >=26.3 {*//*var view = copy.map(true, false)*//*?} else {*/GpuBuffer.MappedView view = encoder.mapBuffer(copy, true, false)/*?}*/) {
                // The files are the same in all versions, which had the colors in reversed order
                for (int i = 0; i < data.length; i += 4) {
                    data[i] = view.data().get(i + 2);
                    data[i + 1] = view.data().get(i + 1);
                    data[i + 2] = view.data().get(i);
                    data[i + 3] = view.data().get(i + 3);
                }
            }
            copy.close();
            target.destroyBuffers();

            iconSheet.setSprite(id, ByteBuffer.wrap(data));
            try {
                Files.write(sprite.toPath(), data);
            } catch (IOException e) {
                ModCore.catching(e);
                sprite.delete();
            }
        };
        //? if >=26.4 {
        /*encoder.copyTextureToBuffer(target.getColorTexture(), copy, 0, 0);
        RenderSystem.queueFencedTask(read);
        *///?} else
        encoder.copyTextureToBuffer(target.getColorTexture(), copy, 0, read, 0);
    }

    private static With resetMatrices() {
        RenderState state = new RenderState();
        state.model_view().setIdentity();
        state.projection().setIdentity();
        //? if >=26.3 {
        /*// What is near has the larger depth
        boolean positive = RenderSystem.getDevice().getDeviceInfo().isZZeroToOne();
        state.projection().translate(0, 0, positive ? 0.5 : 0).scale(1, 1, positive ? -0.5 : -1);
        *///?}
        return RenderContext.apply(state);
    }

    private static final Map<net.minecraft.world.item.Item, CustomModelRenderer> customRenderers = new HashMap<>();

    /** Hands the items over to their {@link CustomModelRenderer} */
    private record CustomItemModel(ModelRenderProperties properties) implements ItemModel, SpecialModelRenderer<CustomItemModel.Shown> {
        private static final net.minecraft.resources.Identifier ID = net.minecraft.resources.Identifier.fromNamespaceAndPath(ModCore.MODID, "item");
        static {
            //? if >=26.4 {
            /*net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ITEM_MODEL_TYPE, ID, Unbaked.CODEC);
            *///?} else
            ItemModels.ID_MAPPER.put(ID, Unbaked.CODEC);
        }
        private static final Vector3fc[] EXTENTS = {new Vector3f(0, 0, 0), new Vector3f(1, 1, 1)};
        private static final Vector3fc[] GUI_EXTENTS = {new Vector3f(-0.5f, -0.5f, -0.5f), new Vector3f(1.5f, 1.5f, 1.5f)};

        /** An item and where it is shown */
        record Shown(net.minecraft.world.item.ItemStack stack, ItemDisplayContext mode) {
        }

        /** Items that look the same */
        private record Look(net.minecraft.world.item.Item item, DataComponentMap components) {
        }

        @Override
        public void update(ItemStackRenderState state, net.minecraft.world.item.ItemStack stack, ItemModelResolver resolver, ItemDisplayContext mode,
                           @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
            state.appendModelIdentityElement(this);
            state.appendModelIdentityElement(new Look(stack.getItem(), stack.immutableComponents()));
            // The game would keep the first image, but the model may still be loading or move
            state.setAnimated();
            ItemStackRenderState.LayerRenderState layer = state.newLayer();
            layer.setExtents(() -> mode == ItemDisplayContext.GUI ? GUI_EXTENTS : EXTENTS);
            layer.setupSpecialModel(this, new Shown(stack, mode));
            properties.applyToLayer(layer, mode);
        }

        @Override
        public void submit(@Nullable Shown shown, /*? if <26.1 {*/ItemDisplayContext ignored, /*?}*/PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
            CustomModelRenderer renderer = shown == null ? null : customRenderers.get(shown.stack.getItem());
            if (renderer != null) {
                Batches.submit(collector, pose, matrices -> renderer.render(shown.stack, shown.mode, matrices, light));
            }
        }

        @Override
        public void getExtents(Consumer<Vector3fc> output) {
            for (Vector3fc corner : EXTENTS) {
                output.accept(corner);
            }
        }

        @Override
        public Shown extractArgument(net.minecraft.world.item.ItemStack stack) {
            return new Shown(stack, ItemDisplayContext.NONE);
        }

        private record Unbaked(net.minecraft.resources.Identifier base) implements ItemModel.Unbaked {
            private static final MapCodec<Unbaked> CODEC = net.minecraft.resources.Identifier.CODEC.fieldOf("base").xmap(Unbaked::new, Unbaked::base);

            @Override
            public MapCodec<Unbaked> type() {
                return CODEC;
            }

            @Override
            public void resolveDependencies(ResolvableModel.Resolver resolver) {
                resolver.markDependency(base);
            }

            @Override
            public ItemModel bake(ItemModel.BakingContext context/*? if >=26.1 {*//*, org.joml.Matrix4fc transformation*//*?}*/) {
                ModelBaker baker = context.blockModelBaker();
                ResolvedModel model = baker.getModel(base);
                return new CustomItemModel(ModelRenderProperties.fromResolvedModel(baker, model, model.getTopTextureSlots()));
            }
        }
    }


    /** Draws the custom model instead of baked quads */
    private record CustomModelRenderer(IItemModel model)  {
        private void render(net.minecraft.world.item.ItemStack internal, ItemDisplayContext mode, PoseStack matrices, int light) {
            if (ModCore.isInReload() || !MinecraftClient.isReady()) {
                return;
            }
            ItemStack stack = new ItemStack(internal);
            ItemRenderType type = ItemRenderType.from(mode);
            if (type == ItemRenderType.GUI && model instanceof ISpriteItemModel sprite) {
                iconSheet.renderSprite(sprite.getSpriteKey(stack), new RenderState(matrices));
                return;
            }
            StandardModel std = model.getModel(MinecraftClient.getPlayer().getWorld(), stack);
            if (std == null) {
                return;
            }
            RenderState state = new RenderState(matrices);
            model.applyTransform(stack, type, state);
            int j = light % 65536;
            int k = light / 65536;
            state.lightmap(j/240f, k/240f);
            RenderContext.lastLightX = j;
            RenderContext.lastLightY = k;
            std.render(state);
        }
    }
}
