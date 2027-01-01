package cam72cam.mod.render;

import org.joml.Matrix3f;
import org.joml.Vector3f;
import net.minecraft.client.renderer.block.model.BakedQuad;
//? if <1.21.4
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import cam72cam.mod.render.cutter.MeshPlaneCutter;
import cam72cam.mod.math.Plane;
import cam72cam.mod.render.cutter.BakedQuadAdapter;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;
import util.Matrix4;

import java.util.*;

/**
 * Internal class to scale an existing Baked Model
 * <p>
 * Do not use directly
 */
class BakedScaledModel implements BakedModel {
    // I know this is evil and I love it :D

    /** Position of the packed normal in a vertex of a quad */
    private static final int NORMAL = 7;

    private final Matrix4 transform;
    private final BakedModel source;
    private final boolean isCut;
    private final Map<Direction, List<BakedQuad>> quadCache = new HashMap<>();

    private final RandomSource quadRand = RandomSource.create();

    public BakedScaledModel(BakedModel source, Matrix4 transform) {
        this.source = source;
        this.transform = transform;
        this.isCut = false;
    }

    public BakedScaledModel(BakedModel source, float height) {
        this.source = source;
        transform = new Matrix4().scale(1, height, 1);
        this.isCut = false;
    }

    public BakedScaledModel(BakedModel source, Matrix4 transform, Plane plane) {
        this.source = source;
        this.transform = transform;
        this.isCut = true;

        quadCache.put(null, new ArrayList<>());
        for (Direction dir : Direction.values()) {
            quadCache.put(dir, new ArrayList<>());
        }

        List<BakedQuad> all = new ArrayList<>(source.getQuads(null, null, quadRand));
        for (Direction dir : Direction.values()) {
            all.addAll(source.getQuads(null, dir, quadRand));
        }

        all = MeshPlaneCutter.cut(transformQuads(all), plane, new BakedQuadAdapter());
        for (BakedQuad quad : all) {
            quadCache.get(null).add(quad);
            Direction dir = quad.getDirection();
            if (dir != null) {
                quadCache.get(dir).add(quad);
            }
        }
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rand) {
        if(isCut) {
            return quadCache.getOrDefault(side, Collections.emptyList());
        }

        if (quadCache.get(side) == null) {
            quadCache.put(side, transformQuads(source.getQuads(state, side, rand)));
        }

        return quadCache.get(side);
    }

    private List<BakedQuad> transformQuads(List<BakedQuad> quads) {
        Matrix4f mat = cam72cam.mod.platform.client.Matrices.toJoml(transform);
        Matrix3f normalMat = mat.normal(new Matrix3f());
        List<BakedQuad> result = new ArrayList<>(quads.size());
        for (BakedQuad quad : quads) {
            int[] vertices = quad.getVertices().clone();
            int stride = vertices.length / 4;
            for (int offset = 0; offset < vertices.length; offset += stride) {
                Vector3f pos = mat.transformPosition(
                        Float.intBitsToFloat(vertices[offset]),
                        Float.intBitsToFloat(vertices[offset + 1]),
                        Float.intBitsToFloat(vertices[offset + 2]),
                        new Vector3f()
                );
                vertices[offset] = Float.floatToRawIntBits(pos.x);
                vertices[offset + 1] = Float.floatToRawIntBits(pos.y);
                vertices[offset + 2] = Float.floatToRawIntBits(pos.z);

                // There are none before 1.15
                int packed = stride > NORMAL ? vertices[offset + NORMAL] : 0;
                if ((packed & 0xFFFFFF) != 0) {
                    Vector3f normal = normalMat.transform(new Vector3f((byte) packed, (byte) (packed >> 8), (byte) (packed >> 16)));
                    normal.normalize(127);
                    vertices[offset + NORMAL] = (packed & 0xFF000000)
                            | ((int) normal.x & 0xFF)
                            | ((int) normal.y & 0xFF) << 8
                            | ((int) normal.z & 0xFF) << 16;
                }
            }
            result.add(new BakedQuad(vertices, quad.getTintIndex(), quad.getDirection(), quad.getSprite()/*? if >=1.16 {*/, quad.isShade()/*?}*//*? if >=1.21.4 {*//*, quad.getLightEmission()*//*?}*/));
        }
        return result;
    }

    @Override
    public boolean useAmbientOcclusion() {
        return source.useAmbientOcclusion();
    }

    @Override
    public boolean isGui3d() {
        return source.isGui3d();
    }

    //? if >=1.15 {
    @Override
    public boolean usesBlockLight() {
        return false;
    }
    //?}

    //? if <1.21.4 {
    @Override
    public boolean isCustomRenderer() {
        return source.isCustomRenderer();
    }

    @Override
    public ItemOverrides getOverrides() {
        return source.getOverrides();
    }
    //?}

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return source.getParticleIcon();
    }

    @Override
    public ItemTransforms getTransforms() {
        return source.getTransforms();
    }
}