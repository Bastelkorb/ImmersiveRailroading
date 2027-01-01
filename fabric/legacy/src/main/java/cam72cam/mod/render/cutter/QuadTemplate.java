package cam72cam.mod.render.cutter;

import cam72cam.mod.math.Vec3d;
import cam72cam.mod.util.Facing;
import java.util.List;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.texture.Sprite;

public class QuadTemplate {

    public final Sprite sprite;
    public final Facing facing;
    public final Facing sourceFace;

    public final int tintIndex;
    public final boolean shade;
    public final boolean ambientOcclusion;

    public final VertexFormat format;

    public final BakedQuad source;
    public final List<BakedQuad> candidates;

    public final Vec3d[] sourcePos;
    public final float[] sourceU;
    public final float[] sourceV;

    public QuadTemplate(
            Sprite sprite,
            Facing facing,
            int tintIndex,
            boolean shade,
            boolean ambientOcclusion,
            VertexFormat format,
            BakedQuad source,
            List<BakedQuad> candidates,
            Vec3d[] sourcePos,
            float[] sourceU,
            float[] sourceV) {

        this.sprite = sprite;
        this.facing = facing;
        this.sourceFace = Facing.from(source.getFace());

        this.tintIndex = tintIndex;
        this.shade = shade;
        this.ambientOcclusion = ambientOcclusion;

        this.format = format;

        this.source = source;
        this.candidates = candidates;

        this.sourcePos = sourcePos;
        this.sourceU = sourceU;
        this.sourceV = sourceV;
    }
}