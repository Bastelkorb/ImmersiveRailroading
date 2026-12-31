package cam72cam.mod.mixin.feat.large_entity_collision;

import cam72cam.mod.entity.ModdedEntity;
import cam72cam.mod.world.World;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.function.Predicate;

/**
 * Hook into <code>World</code> to inject large UMC entities into search result
 */
@Mixin(Level.class)
public class MixinLevel {
    @Inject(method = "getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;", at = @At("RETURN"))
    private void searchAll(Entity except, AABB bounds, Predicate<? super Entity> filter, CallbackInfoReturnable<List<Entity>> ci) {
        umc$addLargeEntities(ci.getReturnValue(), bounds, entity -> entity != except && (filter == null || filter.test(entity)));
    }

    @Inject(method = "getEntities(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;", at = @At("RETURN"))
    private void searchType(EntityType<?> type, AABB bounds, Predicate<? super Entity> filter, CallbackInfoReturnable<List<Entity>> ci) {
        umc$addLargeEntities(ci.getReturnValue(), bounds, entity -> (type == null || entity.getType() == type) && filter.test(entity));
    }

    @Inject(method = {"getEntitiesOfClass", "getLoadedEntitiesOfClass"}, at = @At("RETURN"))
    private void searchClass(Class<?> type, AABB bounds, Predicate<? super Entity> filter, CallbackInfoReturnable<List<Entity>> ci) {
        umc$addLargeEntities(ci.getReturnValue(), bounds, entity -> type.isInstance(entity) && (filter == null || filter.test(entity)));
    }

    /** Minecraft only looks two blocks beyond the requested area, but our entities may be a lot larger than that */
    @Unique
    private void umc$addLargeEntities(List<Entity> found, AABB bounds, Predicate<Entity> filter) {
        World world = World.get((Level) (Object) this);
        if (world == null) {
            return;
        }

        // These are the sections that have been visited already
        int minX = Mth.floor((bounds.minX - 2.0) / 16.0);
        int minY = Mth.floor((bounds.minY - 2.0) / 16.0);
        int minZ = Mth.floor((bounds.minZ - 2.0) / 16.0);
        int maxX = Mth.floor((bounds.maxX + 2.0) / 16.0);
        int maxY = Mth.floor((bounds.maxY + 2.0) / 16.0);
        int maxZ = Mth.floor((bounds.maxZ + 2.0) / 16.0);

        for (long pos : world.tracker.querySectionsAround(minX, minY, minZ, maxX, maxY, maxZ)) {
            for (ModdedEntity entity : world.tracker.queryEntities(pos)) {
                if (entity.inChunk && !entity.removed && entity.getBoundingBox().intersects(bounds) && filter.test(entity) && !found.contains(entity)) {
                    found.add(entity);
                }
            }
        }
    }
}
