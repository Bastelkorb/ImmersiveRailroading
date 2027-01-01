package cam72cam.mod.sound;

public enum SoundCategory {
    MASTER(net.minecraft.client.sound.SoundCategory.MASTER),
    MUSIC(net.minecraft.client.sound.SoundCategory.MUSIC),
    RECORDS(net.minecraft.client.sound.SoundCategory.RECORDS),
    WEATHER(net.minecraft.client.sound.SoundCategory.WEATHER),
    BLOCKS(net.minecraft.client.sound.SoundCategory.BLOCKS),
    HOSTILE(net.minecraft.client.sound.SoundCategory.HOSTILE),
    NEUTRAL(net.minecraft.client.sound.SoundCategory.NEUTRAL),
    PLAYERS(net.minecraft.client.sound.SoundCategory.PLAYERS),
    AMBIENT(net.minecraft.client.sound.SoundCategory.AMBIENT),
    VOICE(net.minecraft.client.sound.SoundCategory.VOICE),
    ;

    final net.minecraft.client.sound.SoundCategory category;

    SoundCategory(net.minecraft.client.sound.SoundCategory category) {
        this.category = category;
    }
}
