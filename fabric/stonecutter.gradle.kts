stonecutter active "1.21.1"

// The sources are written for the active version, these are the names which older versions use instead
stonecutter parameters {
    replacements {
        // Only for the versions that need them: the other way round "level" would become "level()" everywhere
        if (current.parsed < "1.21") string(true) {
            replace("ResourceLocation.fromNamespaceAndPath(", "new ResourceLocation(")
        }
        if (current.parsed < "1.19") string(true) {
            replace("Component.literal(", "new net.minecraft.network.chat.TextComponent(")
            replace("Component::literal", "net.minecraft.network.chat.TextComponent::new")
            replace("Component.empty()", "new net.minecraft.network.chat.TextComponent(\"\")")
            replace("Component.translatable(", "new net.minecraft.network.chat.TranslatableComponent(")
            replace("import net.minecraft.util.RandomSource;", "import java.util.Random;")
            replace("RandomSource.create()", "new Random()")
            replace("RandomSource rand", "Random rand")
            replace("RandomSource quadRand", "Random quadRand")
            replace("<RandomSource>", "<Random>")
        }
        if (current.parsed < "1.17") string(true) {
            replace("internal.getXRot()", "internal.xRot")
            replace("internal.getYRot()", "internal.yRot")
            replace("internal.setXRot(pitch)", "internal.xRot = pitch")
            replace("internal.setYRot(yaw)", "internal.yRot = yaw")
            replace("this.remove(RemovalReason.KILLED)", "this.remove()")
            replace("internal.remove(Entity.RemovalReason.KILLED)", "internal.remove()")
            replace("VertexFormat.Mode.QUADS", "org.lwjgl.opengl.GL11.GL_QUADS")
            replace("VertexFormat.Mode.LINES", "org.lwjgl.opengl.GL11.GL_LINES")
            replace("VertexFormat.Mode mode", "int mode")
            replace("addRenderableWidget(", "addButton(")
            replace("containerTick()", "tick()")
            replace(" Tag.TAG_COMPOUND", " 10")
            replace(" Tag.TAG_INT", " 3")
            replace("getAbilities()", "abilities")
            replace("player.getInventory()", "player.inventory")
            replace("Block.UPDATE_CLIENTS", "2")
            replace("internal.discard()", "internal.remove()")
            replace("net.minecraft.gametest.framework.", "cam72cam.immersiverailroading.gametest.framework.")
            replace("net.fabricmc.fabric.api.gametest.v1.", "cam72cam.immersiverailroading.gametest.framework.")
            replace("InputConstants.PRESS", "org.lwjgl.glfw.GLFW.GLFW_PRESS")
            replace("uad.getSprite()", "uad.sprite")
            replace("ource.getSprite()", "ource.sprite")
            replace("primitive.getSprite()", "primitive.sprite")
        }
        if (current.parsed < "1.18.2") string(true) {
            replace("import net.minecraft.tags.TagKey;", "import net.minecraft.tags.Tag;")
            replace("TagKey<", "Tag.Named<")
            replace("tag.location()", "tag.getName()")
            replace("getTag().location()", "getTag().getName()")
            replace("includes.location()", "includes.getName()")
            replace("internal()).value()", "internal())")
        }
        if (current.parsed < "1.19.3") string(true) {
            replace("import net.minecraft.core.registries.BuiltInRegistries;", "import net.minecraft.core.Registry;")
            replace("import net.minecraft.core.registries.Registries;", "import net.minecraft.core.Registry;")
            replace("BuiltInRegistries.", "Registry.")
            replace("(Registries.ITEM", "(Registry.ITEM_REGISTRY")
            replace("import net.minecraft.core.HolderLookup;", "import net.minecraft.core.RegistryAccess;")
            replace("HolderLookup.Provider", "RegistryAccess")
            replace("updateWidgetNarration(", "updateNarration(")
        }
        if (current.parsed < "1.19.4") string(true) {
            replace("import net.minecraft.world.item.ItemDisplayContext;", "import net.minecraft.client.renderer.block.model.ItemTransforms.TransformType;")
            replace("ItemDisplayContext.", "TransformType.")
            replace("ItemDisplayContext type", "TransformType type")
            replace("ItemDisplayContext mode", "TransformType mode")
            replace("ItemDisplayContext cameraTransformType", "TransformType cameraTransformType")
            replace("Font.DisplayMode.SEE_THROUGH", "true")
            replace("Font.DisplayMode.NORMAL", "false")
            replace("search.setFocused(", "search.setFocus(")
            replace("internal.setFocused(", "internal.setFocus(")
        }
        if (current.parsed < "1.20") string(true) {
            replace("level()", "level")
            replace("ContextAwarePredicate.ANY", "EntityPredicate.Composite.ANY")
            replace("fill(RenderType.guiOverlay(), ", "fillOverlay(")
            // Screens take the pose, the drawing methods come from cam72cam.mod.platform.client.GuiGraphics
            replace("super.render(graphics,", "super.render(graphics.pose(),")
            replace("search.render(graphics,", "search.render(graphics.pose(),")
            replace("this.renderBackground(graphics)", "this.renderBackground(graphics.pose())")
            replace("this.renderTooltip(graphics,", "this.renderTooltip(graphics.pose(),")
        }
    }
}
