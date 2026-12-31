stonecutter active "1.21.1"

// The sources are written for the active version, these are the names which older versions use instead
stonecutter parameters {
    replacements {
        // Only for the versions that need them: the other way round "level" would become "level()" everywhere
        if (current.parsed < "1.21") string(true) {
            replace("ResourceLocation.fromNamespaceAndPath(", "new ResourceLocation(")
        }
        if (current.parsed >= "1.21.4") string(true) {
            replace("ShaderInstance", "CompiledShaderProgram")
            replace("InventoryMenu.BLOCK_ATLAS", "net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS")
            replace("BuiltInRegistries.ITEM.get(", "BuiltInRegistries.ITEM.getValue(")
            replace("BuiltInRegistries.BLOCK.get(", "BuiltInRegistries.BLOCK.getValue(")
            replace("BuiltInRegistries.FLUID.get(", "BuiltInRegistries.FLUID.getValue(")
            replace("BuiltInRegistries.ENTITY_TYPE.get(", "BuiltInRegistries.ENTITY_TYPE.getValue(")
            replace("Minecraft.getInstance().getProfiler()", "net.minecraft.util.profiling.Profiler.get()")
            replace("state.getBlock().getCloneItemStack(internal, pos.internal(), state)", "state.getCloneItemStack(internal, pos.internal(), true)")
        }
        if (current.parsed >= "1.21.11") string(true) {
            // Our own class of the same name is used in most of these files
            replace("import net.minecraft.resources.ResourceLocation;", "")
            replace(" ResourceLocation", " net.minecraft.resources.Identifier")
            replace("(ResourceLocation", "(net.minecraft.resources.Identifier")
            replace("<ResourceLocation", "<net.minecraft.resources.Identifier")
            replace("!ResourceLocation", "!net.minecraft.resources.Identifier")
            replace("resources.ResourceLocation.", "resources.Identifier.")
            replace("resources.ResourceLocation ", "resources.Identifier ")
            replace("resources/ResourceLocation", "resources/Identifier")
            replace("net.minecraft.advancements.critereon.", "net.minecraft.advancements.criterion.")
            replace("import net.minecraft.Util;", "import net.minecraft.util.Util;")
            replace("import net.minecraft.FileUtil;", "import net.minecraft.util.FileUtil;")
            replace("npc.AbstractVillager", "npc.villager.AbstractVillager")
            replace("import net.minecraft.client.renderer.RenderType;", "import net.minecraft.client.renderer.rendertype.RenderType;")
            replace("import net.minecraft.world.level.GameRules;", "import net.minecraft.world.level.gamerules.GameRules;")
            // Game tests
            replace("import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;", "import net.fabricmc.fabric.api.gametest.v1.GameTest;")
            replace("import net.minecraft.gametest.framework.GameTest;", "")
            replace(" implements FabricGameTest", "")
            replace("@GameTest(template = EMPTY_STRUCTURE)", "@GameTest(maxTicks = 100)")
            replace("@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)", "@GameTest(maxTicks = 100)")
            replace("@GameTest(template = EMPTY_STRUCTURE, timeoutTicks", "@GameTest(maxTicks")
            replace("getWindow().getWindow()", "getWindow().handle()")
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
            // These only exist on the client
            replace("state.getBlock().getCloneItemStack(internal, pos.internal(), state)", "new net.minecraft.world.item.ItemStack(state.getBlock())")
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
        if (current.parsed < "1.16") string(true) {
            replace("net.minecraft.world.item.context.", "net.minecraft.world.item.")
            replace("net.minecraft.server.packs.PackResources;", "net.minecraft.server.packs.Pack;")
            replace("<PackResources>", "<Pack>")
            replace("(PackResources ", "(Pack ")
            replace(" PackResources ", " Pack ")
            replace("import net.minecraft.server.packs.AbstractPackResources;", "")
            replace("import net.minecraft.server.packs.repository.PackSource;", "")
            replace(" AbstractPackResources.", " net.minecraft.server.packs.AbstractResourcePack.")
            replace("extends AbstractPackResources", "extends net.minecraft.server.packs.AbstractResourcePack")
            replace("extends FolderPackResources", "extends net.minecraft.server.packs.FolderResourcePack")
            replace("extends FilePackResources", "extends net.minecraft.server.packs.FileResourcePack")
            replace("import net.minecraft.network.chat.MutableComponent;", "")
            replace("MutableComponent ", "Component ")
            replace(".withClickEvent(", ".setClickEvent(")
            replace(".withUnderlined(true)", ".setUnderlined(true)")
            replace(".withColor(ChatFormatting", ".setColor(ChatFormatting")
            replace("handleComponentClicked(component.getStyle())", "handleComponentClicked(component)")
            replace(".clientTrackingRange()", ".chunkRange()")
            replace("internal).getAllEntities()", "internal).entitiesById.values()")
            replace("Vec3.atLowerCornerOf(", "new Vec3(")
            replace("mc.player.blockPosition()", "new net.minecraft.core.BlockPos(mc.player)")
            replace("server.overworld()", "server.getLevel(net.minecraft.world.level.dimension.DimensionType.OVERWORLD)")
            replace("ChunkPos(x.blockPosition())", "ChunkPos(new net.minecraft.core.BlockPos(x))")
            replace("entity.blockPosition()", "new net.minecraft.core.BlockPos(entity)")
            replace("internal.blockPosition()", "new net.minecraft.core.BlockPos(internal)")
            replace("Language.getInstance().getOrDefault(", "Language.getInstance().getElement(")
        }
        if (current.parsed < "1.15") string(true) {
            // Everything is drawn with the matrices and states of OpenGL
            replace("com.mojang.blaze3d.vertex.PoseStack", "cam72cam.mod.platform.client.PoseStack")
            replace("import net.minecraft.client.renderer.RenderType;", "import cam72cam.mod.platform.client.RenderType;")
            replace("import net.minecraft.client.renderer.MultiBufferSource;", "")
            replace("com.mojang.blaze3d.systems.RenderSystem", "com.mojang.blaze3d.platform.GlStateManager")
            replace(" RenderSystem.", " GlStateManager.")
            replace("InventoryMenu.BLOCK_ATLAS", "net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS")
            replace("multiplayer.ClientLevel", "multiplayer.MultiPlayerLevel")
            replace("multiplayer/ClientLevel", "multiplayer/MultiPlayerLevel")
            replace(" ClientLevel ", " MultiPlayerLevel ")
            replace("instanceof ClientLevel\n", "instanceof MultiPlayerLevel\n")
            replace("(ClientLevel)", "(MultiPlayerLevel)")
            replace("BlockAndTintGetter", "BlockAndBiomeGetter")
            replace(".getWindow().", ".window.")
            replace("internal.getX()", "internal.x")
            replace("internal.getY()", "internal.y")
            replace("internal.getZ()", "internal.z")
            replace("setPos(getX(), getY(), getZ())", "setPos(x, y, z)")
            replace("setPos(moddedEntity.getX(), moddedEntity.getY(), moddedEntity.getZ())", "setPos(moddedEntity.x, moddedEntity.y, moddedEntity.z)")
            replace(".isCrouching()", ".isSneaking()")
            // Automated tests
            replace("result.consumesAction()", "result == net.minecraft.world.InteractionResult.SUCCESS")
            replace("getEntity(id).getX()", "getEntity(id).x")
            replace("internal.getId()).getX()", "internal.getId()).x")
            replace(".toShortString()", ".toString()")
        }
        if (current.parsed < "1.18.2") string(true) {
            // Tags are only known by their own class before 1.16
            val name = if (current.parsed < "1.16") "getId()" else "getName()"
            replace("import net.minecraft.tags.TagKey;", "import net.minecraft.tags.Tag;")
            replace("TagKey<", if (current.parsed < "1.16") "Tag<" else "Tag.Named<")
            replace("tag.location()", "tag.$name")
            replace("getTag().location()", "getTag().$name")
            replace("includes.location()", "includes.$name")
            replace("internal()).value()", "internal())")
        }
        if (current.parsed < "1.19.3") string(true) {
            replace("import net.minecraft.core.registries.BuiltInRegistries;", "import net.minecraft.core.Registry;")
            replace("import net.minecraft.core.registries.Registries;", "import net.minecraft.core.Registry;")
            replace("BuiltInRegistries.", "Registry.")
            replace("(Registries.ITEM", "(Registry.ITEM_REGISTRY")
            // All registries are known everywhere before 1.16
            if (current.parsed < "1.16") {
                replace("import net.minecraft.core.HolderLookup;", "")
                replace("HolderLookup.Provider", "Object")
            } else {
                replace("import net.minecraft.core.HolderLookup;", "import net.minecraft.core.RegistryAccess;")
                replace("HolderLookup.Provider", "RegistryAccess")
            }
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
            replace("Font.DisplayMode mode", "boolean mode")
            replace("search.setFocused(", "search.setFocus(")
            replace("internal.setFocused(", "internal.setFocus(")
        }
        if (current.parsed < "1.20") string(true) {
            replace("level()", "level")
            replace("ContextAwarePredicate.ANY", "EntityPredicate.Composite.ANY")
            replace("fill(RenderType.guiOverlay(), ", "fillOverlay(")
            // Screens take the pose, the drawing methods come from cam72cam.mod.platform.client.GuiGraphics
            // or nothing at all before 1.16
            val pose = if (current.parsed < "1.16") "" else "graphics.pose()"
            val first = if (current.parsed < "1.16") "" else "graphics.pose(), "
            replace("super.render(graphics, ", "super.render($first")
            replace("search.render(graphics, ", "search.render($first")
            replace("this.renderBackground(graphics)", "this.renderBackground($pose)")
            replace("this.renderTooltip(graphics, ", "this.renderTooltip($first")
        }
    }
}
