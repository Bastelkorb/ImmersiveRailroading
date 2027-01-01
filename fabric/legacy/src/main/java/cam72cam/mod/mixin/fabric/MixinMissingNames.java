package cam72cam.mod.mixin.fabric;

import net.minecraft.scoreboard.Team;
import net.minecraft.util.registry.BiDefaultedRegistry;
import net.minecraft.util.registry.DefaultedRegistry;
import net.minecraft.util.registry.MutableRegistry;
import net.minecraft.util.registry.SimpleRegistry;
import net.minecraft.world.World;
import net.minecraft.world.level.storage.LevelStorage;
import org.spongepowered.asm.mixin.Mixin;

/** Changes nothing itself, but lets ServerNames see these classes */
@Mixin({World.class, MutableRegistry.class, DefaultedRegistry.class, BiDefaultedRegistry.class, SimpleRegistry.class, Team.class, LevelStorage.class})
public class MixinMissingNames {
}
