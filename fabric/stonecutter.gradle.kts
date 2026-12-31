stonecutter active "1.21.1"

// The sources are written for the active version, these are the names which older versions use instead
stonecutter parameters {
    replacements {
        string(current.parsed < "1.21") {
            replace("ResourceLocation.fromNamespaceAndPath(", "new ResourceLocation(")
        }
        string(current.parsed < "1.20") {
            replace("level()", "level")
            replace("ContextAwarePredicate.ANY", "EntityPredicate.Composite.ANY")
            // Screens take the pose, the drawing methods come from cam72cam.mod.platform.client.GuiGraphics
            replace("super.render(graphics,", "super.render(graphics.pose(),")
            replace("search.render(graphics,", "search.render(graphics.pose(),")
            replace("this.renderBackground(graphics)", "this.renderBackground(graphics.pose())")
            replace("this.renderTooltip(graphics,", "this.renderTooltip(graphics.pose(),")
        }
    }
}
