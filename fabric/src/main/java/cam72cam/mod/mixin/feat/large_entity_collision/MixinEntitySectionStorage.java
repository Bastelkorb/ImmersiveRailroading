package cam72cam.mod.mixin.feat.large_entity_collision;

import cam72cam.mod.world.World;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.core.SectionPos;
//? if >=1.19.3 {
import net.minecraft.util.AbortableIterationConsumer;
//?} else {
/*import java.util.function.Consumer;
*///?}
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.EntitySection;
import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hook into <code>World</code> to inject large UMC entities into search result
 */
@Mixin(EntitySectionStorage.class)
public class MixinEntitySectionStorage<T extends EntityAccess> {
    @Shadow
    @Final
    private Long2ObjectMap<EntitySection<T>> sections;

    /** Known once there has been any entity */
    @Unique
    private Level umc$level;

    @Unique
    private Level umc$findLevel() {
        if (umc$level == null) {
            for (EntitySection<T> section : sections.values()) {
                Object entity = section.getEntities().findFirst().orElse(null);
                if (entity instanceof Entity internal) {
                    umc$level = internal.level();
                    break;
                }
            }
        }
        return umc$level;
    }

    /** Minecraft only looks two blocks beyond the requested area, but our entities may be a lot larger than that */
    @Inject(method = /*? if >=1.18.2 {*/"forEachAccessibleNonEmptySection"/*?} else {*//*"forEachAccessibleSection"*//*?}*/, at = @At("TAIL"))
    private void addLargeEntities(AABB bounds, /*? if >=1.19.3 {*/AbortableIterationConsumer/*?} else {*//*Consumer*//*?}*/<EntitySection<T>> consumer, CallbackInfo ci) {
        Level level = umc$findLevel();
        World world = level == null ? null : World.get(level);
        if (world == null) {
            return;
        }

        // These are the sections that have been visited already
        int minX = SectionPos.posToSectionCoord(bounds.minX - 2.0);
        int minY = SectionPos.posToSectionCoord(bounds.minY - /*? if >=1.18.2 {*/4.0/*?} else {*//*2.0*//*?}*/);
        int minZ = SectionPos.posToSectionCoord(bounds.minZ - 2.0);
        int maxX = SectionPos.posToSectionCoord(bounds.maxX + 2.0);
        int maxY = SectionPos.posToSectionCoord(bounds.maxY/*? if <1.18.2 {*//* + 2.0*//*?}*/);
        int maxZ = SectionPos.posToSectionCoord(bounds.maxZ + 2.0);

        for (long pos : world.tracker.querySectionsAround(minX, minY, minZ, maxX, maxY, maxZ)) {
            EntitySection<T> section = sections.get(pos);
            if (section != null && !section.isEmpty() && section.getStatus().isAccessible()) {
                //? if >=1.19.3 {
                if (consumer.accept(section).shouldAbort()) {
                    return;
                }
                //?} else {
                /*consumer.accept(section);
                *///?}
            }
        }
    }
}
