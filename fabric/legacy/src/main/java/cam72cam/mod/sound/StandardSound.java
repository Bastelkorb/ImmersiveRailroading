package cam72cam.mod.sound;

import net.minecraft.sound.Sound;
import net.minecraft.sound.Sounds;

public enum StandardSound {
    // Partial list only
    BLOCK_ANVIL_PLACE(Sounds.BLOCK_ANVIL_PLACE),
    BLOCK_FIRE_EXTINGUISH(Sounds.BLOCK_FIRE_EXTINGUISH);

    final Sound event;

    StandardSound(Sound event) {
        this.event = event;
    }
}
