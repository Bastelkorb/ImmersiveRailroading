stonecutter active "1.21.1"

// The sources are written for the active version, these are the names which older versions use instead
stonecutter parameters {
    replacements {
        // Only for the versions that need them: the other way round "level" would become "level()" everywhere
        if (current.parsed < "1.21") string(true) {
            replace("ResourceLocation.fromNamespaceAndPath(", "new ResourceLocation(")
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
