package cam72cam.mod.sound;

import cam72cam.mod.MinecraftClient;
import cam72cam.mod.entity.Player;
import cam72cam.mod.math.Vec3d;
import net.minecraft.client.class_2906;
import net.minecraft.client.sound.AbstractSoundInstance;
import net.minecraft.client.sound.SoundContainerImpl;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.client.sound.TickableSoundInstance;
import net.minecraft.util.Identifier;
import java.util.ArrayList;
import java.util.List;

class ClientSound extends AbstractSoundInstance implements TickableSoundInstance, ISound {
    private final static float dopplerScale = 0.05f;
    private Vec3d position;
    private Vec3d velocity;
    private float currentPitch;
    private List<Float> rollingPitch;

    private final float attenuationDistance;
    private final float scale;
    private float currentVolume;

    private final SoundContainerImpl accessor;

    protected ClientSound(Identifier soundId, SoundCategory categoryIn, boolean repeats, float attenuationDistance, float scale) {
        super(soundId, categoryIn.category);
        this.volume = 1;
        this.pitch = 1;
        this.repeat = repeats;

        this.attenuationDistance = attenuationDistance;
        this.scale = scale;

        this.field_13678 = new class_2906(getIdentifier().toString(), 1, 1,  1, class_2906.class_1898.FILE, false) {
            @Override
            public Identifier method_12523() {
                return soundId;
            }
        };
        this.accessor = new SoundContainerImpl(soundId, null); // TODO translation
        this.accessor.method_12549(field_13678);

        this.rollingPitch = new ArrayList<>();
    }

    @Override
    public SoundContainerImpl method_12532(SoundManager handler) {
        return this.accessor;
    }

    @Override
    public void play(Vec3d pos) {
        setPosition(pos);
        if (net.minecraft.client.MinecraftClient.getInstance().getSoundManager().soundSystem.field_8195.containsValue(this)) {
            return;
        }
        if (this.isDone()) {
            // Don't play if invalid condition
            return;
        }

        float vol = this.volume;
        // Hack in attenuation distance
        this.volume = attenuationDistance / 16F;
        net.minecraft.client.MinecraftClient.getInstance().getSoundManager().play(this);
        this.volume = vol;
    }

    @Override
    public void stop() {
        net.minecraft.client.MinecraftClient.getInstance().getSoundManager().stop(this);
    }

    @Override
    public void tick() {
        float dampenLevel = 1;
        if (MinecraftClient.getPlayer().getRiding() != null) {
            dampenLevel = MinecraftClient.getPlayer().getRiding().getRidingSoundModifier();
        }

        this.volume = currentVolume * this.scale * dampenLevel;

        if (position == null || velocity == null) {
            pitch = currentPitch / scale;
        } else {
            //Doppler shift

            Player player = MinecraftClient.getPlayer();
            Vec3d ppos = player.getPosition();
            Vec3d nextPpos = ppos.add(player.getVelocity());

            Vec3d nextPos = this.position.add(velocity);

            double origDist = ppos.subtract(position).length();
            double newDist = nextPpos.subtract(nextPos).length();

            float appliedPitch = currentPitch;
            if (origDist > newDist) {
                appliedPitch *= 1 + (origDist - newDist) * dopplerScale;
            } else {
                appliedPitch *= 1 - (newDist - origDist) * dopplerScale;
            }
            if (rollingPitch.size() > 5) {
                rollingPitch.remove(0);
            }
            rollingPitch.add(appliedPitch / scale);
            pitch = (float)rollingPitch.stream().mapToDouble(x -> x).average().getAsDouble();
        }
    }

    @Override
    public void setPosition(Vec3d pos) {
        this.position = pos;
        this.x = (float) pos.x;
        this.y = (float) pos.y;
        this.z = (float) pos.z;
    }

    @Override
    public void setPitch(float f) {
        this.currentPitch = f;
    }

    @Override
    public void setVelocity(Vec3d vel) {
        this.velocity = vel;
    }

    @Override
    public void setVolume(float f) {
        this.currentVolume = f;
    }

    @Override
    public boolean isPlaying() {
        return net.minecraft.client.MinecraftClient.getInstance().getSoundManager().isPlaying(this);
    }

    @Override
    public boolean isDone() {
        return position != null && MinecraftClient.getPlayer().getPosition().distanceTo(position) > attenuationDistance;
    }
}