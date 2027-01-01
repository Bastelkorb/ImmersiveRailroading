package cam72cam.mod.render;

import cam72cam.mod.math.Plane;
import cam72cam.mod.render.cutter.BakedQuadAdapter;
import cam72cam.mod.render.cutter.MeshPlaneCutter;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import util.Matrix4;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Internal class to scale an existing block model
 * <p>
 * Do not use directly
 */
class BakedScaledModel {
    private final Matrix4 transform;
    private final BlockStateModel source;
    private final boolean isCut;
    private final Map<Direction, List<BakedQuad>> quadCache = new HashMap<>();

    public BakedScaledModel(BlockStateModel source, Matrix4 transform) {
        this.source = source;
        this.transform = transform;
        this.isCut = false;
    }

    public BakedScaledModel(BlockStateModel source, Matrix4 transform, Plane plane) {
        this.source = source;
        this.transform = transform;
        this.isCut = true;

        quadCache.put(null, new ArrayList<>());
        for (Direction dir : Direction.values()) {
            quadCache.put(dir, new ArrayList<>());
        }

        RandomSource random = RandomSource.create();
        List<BakedQuad> all = sourceQuads(null, random);
        for (Direction dir : Direction.values()) {
            all.addAll(sourceQuads(dir, random));
        }

        for (BakedQuad quad : MeshPlaneCutter.cut(transformQuads(all), plane, new BakedQuadAdapter())) {
            quadCache.get(null).add(quad);
            Direction dir = quad.direction();
            if (dir != null) {
                quadCache.get(dir).add(quad);
            }
        }
    }

    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rand) {
        if (isCut) {
            return quadCache.getOrDefault(side, Collections.emptyList());
        }

        if (quadCache.get(side) == null) {
            quadCache.put(side, transformQuads(sourceQuads(side, rand)));
        }

        return quadCache.get(side);
    }

    private List<BakedQuad> sourceQuads(Direction side, RandomSource rand) {
        List<BakedQuad> quads = new ArrayList<>();
        //? if >=26.1 {
        /*List<BlockModelPart> parts = new ArrayList<>();
        source.collectParts(rand, parts);
        *///?} else
        List<BlockModelPart> parts = source.collectParts(rand);
        for (BlockModelPart part : parts) {
            quads.addAll(part.getQuads(side));
        }
        return quads;
    }

    private List<BakedQuad> transformQuads(List<BakedQuad> quads) {
        Matrix4f mat = cam72cam.mod.platform.client.Matrices.toJoml(transform);
        List<BakedQuad> result = new ArrayList<>(quads.size());
        for (BakedQuad quad : quads) {
            result.add(new BakedQuad(
                    mat.transformPosition(quad.position0(), new Vector3f()),
                    mat.transformPosition(quad.position1(), new Vector3f()),
                    mat.transformPosition(quad.position2(), new Vector3f()),
                    mat.transformPosition(quad.position3(), new Vector3f()),
                    quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(),
                    /*? if >=26.1 {*//*quad.direction(), quad.materialInfo()*//*?} else {*/quad.tintIndex(), quad.direction(), quad.sprite(), quad.shade(), quad.lightEmission()/*?}*/
            ));
        }
        return result;
    }
}
