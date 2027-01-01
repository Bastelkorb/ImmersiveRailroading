package cam72cam.mod.mixin.fabric;

import cam72cam.mod.entity.EntityRegistry;
import cam72cam.mod.entity.ModdedEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** All of our entities share one class, for which the game only has a single name */
@Mixin(EntityType.class)
public class MixinEntityType {
    @Inject(method = "getId(Lnet/minecraft/entity/Entity;)Lnet/minecraft/util/Identifier;", at = @At("HEAD"), cancellable = true)
    private static void getId(Entity entity, CallbackInfoReturnable<Identifier> cir) {
        if (entity instanceof ModdedEntity && ((ModdedEntity) entity).getTypeName() != null) {
            cir.setReturnValue(new Identifier(((ModdedEntity) entity).getTypeName()));
        }
    }

    @Inject(method = "createInstanceFromId", at = @At("HEAD"), cancellable = true)
    private static void create(Identifier id, World world, CallbackInfoReturnable<Entity> cir) {
        if (id != null && EntityRegistry.getConstructor(id.toString()) != null) {
            cir.setReturnValue(new ModdedEntity(world));
        }
    }
}
