package cam72cam.mod.render;

import cam72cam.mod.render.cutter.MeshPlaneCutter;
import cam72cam.mod.math.Plane;
import cam72cam.mod.render.cutter.BakedQuadAdapter;
import util.Matrix4;

import javax.vecmath.Vector3f;
import net.minecraft.block.BlockState;
import net.minecraft.client.class_2876;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.texture.Sprite;
import net.minecraft.util.math.Direction;
import java.util.*;

/**
 * Internal class to scale an existing Baked Model
 *
 * Do not use directly
 */
class BakedScaledModel implements BakedModel {
    // I know this is evil and I love it :D

    private final Matrix4 transform;
    private final BakedModel source;
    private final Plane plane;
    private final Map<Direction, List<BakedQuad>> quadCache = new HashMap<>();

    public BakedScaledModel(BakedModel source, Matrix4 transform) {
        this(source, transform, null);
    }

    public BakedScaledModel(BakedModel source, float height) {
        this(source, new Matrix4().scale(1, height, 1));
    }

    public BakedScaledModel(BakedModel source, Matrix4 transform, Plane plane) {
        this.source = source;
        this.transform = transform;
        this.plane = plane;
    }

    @Override
    public List<BakedQuad> method_12502(BlockState state, Direction side, long rand) {
        // Cut surfaces are not necessarily on a block boundary. Emit them once as
        // unculled geometry; the renderer may build a new wrapper for each side.
        if (plane != null && side != null) return Collections.emptyList();
        List<BakedQuad> quads = quadCache.get(side);
        if (quads == null) {
            quads = plane == null ? transformQuads(source.method_12502(state, side, rand)) : cut(state, rand);
            quadCache.put(side, quads);
        }
        return quads;
    }

    private List<BakedQuad> cut(BlockState state, long rand) {
        List<BakedQuad> all = new ArrayList<>(source.method_12502(state, null, rand));
        for (Direction dir : Direction.values()) {
            all.addAll(source.method_12502(state, dir, rand));
        }
        return MeshPlaneCutter.cut(transformQuads(all), plane, new BakedQuadAdapter());
    }

    private List<BakedQuad> transformQuads(List<BakedQuad> quads) {
        List<BakedQuad> result = new ArrayList<>(quads.size());

        for (BakedQuad quad : quads) {
            int[] newData = Arrays.copyOf(quad.getVertexData(), quad.getVertexData().length);
            VertexFormat format = VertexFormats.BLOCK;

            for (int i = 0; i < 4; i++) {
                int j = format.getVertexSizeInteger() * i;
                Vector3f vec = new Vector3f(
                        Float.intBitsToFloat(newData[j]),
                        Float.intBitsToFloat(newData[j + 1]),
                        Float.intBitsToFloat(newData[j + 2])
                );
                transform.apply(vec);
                newData[j]     = Float.floatToRawIntBits(vec.x);
                newData[j + 1] = Float.floatToRawIntBits(vec.y);
                newData[j + 2] = Float.floatToRawIntBits(vec.z);
            }

            result.add(new BakedQuad(
                    newData,
                    quad.getColorIndex(),
                    quad.getFace(),
                    quad.method_12351()
            ));
        }

        return result;
    }

    @Override
    public boolean useAmbientOcclusion() {
        return source.useAmbientOcclusion();
    }

    @Override
    public boolean hasDepth() {
        return source.hasDepth();
    }

    @Override
    public boolean isBuiltin() {
        return source.isBuiltin();
    }

    @Override
    public Sprite getParticleSprite() {
        return source.getParticleSprite();
    }

    @Override
    public ModelTransformation getTransformation() {
        return source.getTransformation();
    }

    @Override
    public class_2876 method_12503() {
        return source.method_12503();
    }

}