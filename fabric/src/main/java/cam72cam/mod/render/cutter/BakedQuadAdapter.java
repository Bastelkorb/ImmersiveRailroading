package cam72cam.mod.render.cutter;

import cam72cam.mod.math.Plane;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.util.Facing;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
//? if >=1.21.11
/*import net.minecraft.client.model.geom.builders.UVPair;*/
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.Direction;
//? if >=1.21.11
/*import org.joml.Vector3f;*/

import java.util.ArrayList;
import java.util.List;

public class BakedQuadAdapter implements PrimitiveAdapter<BakedQuad, QuadTemplate> {
    private static final int STRIDE = DefaultVertexFormat.BLOCK.getVertexSize() / 4;

    /** The vertices in the format of {@link DefaultVertexFormat#BLOCK} */
    private static int[] read(BakedQuad quad) {
        //? if >=1.21.11 {
        /*int[] data = new int[4 * STRIDE];
        for (int i = 0; i < 4; i++) {
            int base = i * STRIDE;
            data[base] = Float.floatToRawIntBits(quad.position(i).x());
            data[base + 1] = Float.floatToRawIntBits(quad.position(i).y());
            data[base + 2] = Float.floatToRawIntBits(quad.position(i).z());
            data[base + 3] = -1;
            data[base + 4] = Float.floatToRawIntBits(UVPair.unpackU(quad.packedUV(i)));
            data[base + 5] = Float.floatToRawIntBits(UVPair.unpackV(quad.packedUV(i)));
        }
        return data;
        *///?} else {
        return quad.getVertices();
        //?}
    }

    private static BakedQuad copy(BakedQuad source, int[] data, Direction direction) {
        //? if >=1.21.11 {
        /*Vector3f[] positions = new Vector3f[4];
        long[] textures = new long[4];
        for (int i = 0; i < 4; i++) {
            int base = i * STRIDE;
            positions[i] = new Vector3f(Float.intBitsToFloat(data[base]), Float.intBitsToFloat(data[base + 1]), Float.intBitsToFloat(data[base + 2]));
            textures[i] = UVPair.pack(Float.intBitsToFloat(data[base + 4]), Float.intBitsToFloat(data[base + 5]));
        }
        return new BakedQuad(positions[0], positions[1], positions[2], positions[3], textures[0], textures[1], textures[2], textures[3],
                             /^? if >=26.1 {^//^direction, source.materialInfo()^//^?} else {^/source.tintIndex(), direction, source.sprite(), source.shade(), source.lightEmission()/^?}^/);
        *///?} else {
        return new BakedQuad(
                data,
                source.getTintIndex(),
                direction,
                source.getSprite()/*? if >=1.16 {*/,
                source.isShade()/*?}*//*? if >=1.21.4 {*//*,
                source.getLightEmission()*//*?}*/
        );
        //?}
    }

    @Override
    public QuadTemplate createTemplate(List<BakedQuad> quads, Plane plane) {
        if (quads.isEmpty()) {
            return null;
        }

        BakedQuad source = findBestQuad(quads, plane);
        if (source == null) {
            return null;
        }

        Vec3d[] sourcePos = new Vec3d[4];
        float[] sourceU = new float[4];
        float[] sourceV = new float[4];
        int[] data = read(source);

        for (int i = 0; i < 4; i++) {
            int base = i * STRIDE;
            sourcePos[i] = new Vec3d(
                    Float.intBitsToFloat(data[base]),
                    Float.intBitsToFloat(data[base + 1]),
                    Float.intBitsToFloat(data[base + 2])
            );
            sourceU[i] = Float.intBitsToFloat(data[base + 4]);
            sourceV[i] = Float.intBitsToFloat(data[base + 5]);
        }

        return new QuadTemplate(
                /*? if >=26.1 {*//*source.materialInfo().sprite()*//*?} else if >=1.21.11 {*//*source.sprite()*//*?} else {*/source.getSprite()/*?}*/,
                Facing.fromNormal(plane.normal.scale(-1)),
                /*? if >=26.1 {*//*source.materialInfo().tintIndex()*//*?} else if >=1.21.11 {*//*source.tintIndex()*//*?} else {*/source.getTintIndex()/*?}*/,
                /*? if >=26.3 {*//*source.materialInfo().shadeDirectionOverride() == null*//*?} else if >=26.1 {*//*source.materialInfo().shade()*//*?} else if >=1.21.11 {*//*source.shade()*//*?} else if >=1.16 {*/source.isShade()/*?} else {*//*true*//*?}*/,
                DefaultVertexFormat.BLOCK,
                source,
                quads,
                sourcePos,
                sourceU,
                sourceV
        );
    }

    private static BakedQuad findBestQuad(List<BakedQuad> quads, Plane plane) {
        Facing target = Facing.fromNormal(plane.normal.scale(-1));
        if (target == null) {
            return null;
        }

        for (BakedQuad quad : quads) {
            Facing face = Facing.from(/*? if >=1.21.11 {*//*quad.direction()*//*?} else {*/quad.getDirection()/*?}*/);
            if (face == target) {
                return quad;
            }
        }

        return quads.isEmpty() ? null : quads.getFirst();
    }

    @Override
    public Polygon toPolygon(BakedQuad quad) {
        List<ClipVertex> verts = new ArrayList<>(4);

        int[] data = read(quad);
        for (int i = 0; i < 4; i++) {
            verts.add(readVertex(data, i));
        }

        Facing dir = Facing.from(/*? if >=1.21.11 {*//*quad.direction()*//*?} else {*/quad.getDirection()/*?}*/);
        Vec3d normal = new Vec3d(dir.getXMultiplier(), dir.getYMultiplier(), dir.getZMultiplier());
        return new Polygon(verts, normal);
    }

    @Override
    public List<BakedQuad> fromPrimitive(Polygon polygon, BakedQuad primitive) {
        List<BakedQuad> result = new ArrayList<>();
        if (polygon.getVertices().size() < 3) {
            return result;
        }

        for (Polygon quad : polygon.convexToQuads()) {
            int[] data = read(primitive).clone();
            List<ClipVertex> quadVerts = quad.getVertices();

            writeVertex(data, 0, quadVerts.get(3)); // TODO: Seems only this order is right, do we need to keep order in polygon?
            writeVertex(data, 1, quadVerts.get(0));
            writeVertex(data, 2, quadVerts.get(1));
            writeVertex(data, 3, quadVerts.get(2));

            result.add(copy(primitive, data, /*? if >=1.21.11 {*//*primitive.direction()*//*?} else {*/primitive.getDirection()/*?}*/));
        }
        return result;
    }

    @Override
    public List<BakedQuad> fromTemplate(Polygon polygon, QuadTemplate template) {
        List<BakedQuad> result = new ArrayList<>();
        if (polygon.getVertices().size() < 3) {
            return result;
        }

        applyNormal(polygon, template.facing);

        for (Polygon quad : polygon.convexToQuads()) {
            int[] data = read(template.source).clone();
            List<ClipVertex> quadVerts = quad.getVertices();

            writeVertex(data, 0, quadVerts.get(3));
            writeVertex(data, 1, quadVerts.get(2));
            writeVertex(data, 2, quadVerts.get(1));
            writeVertex(data, 3, quadVerts.get(0));

            result.add(copy(template.source, data, template.facing.internal));
        }
        return result;
    }

    private static void applyNormal(Polygon polygon, Facing facing) {
        byte nx = (byte) (facing.getXMultiplier() * 127);
        byte ny = (byte) (facing.getYMultiplier() * 127);
        byte nz = (byte) (facing.getZMultiplier() * 127);

        for (ClipVertex vertex : polygon.getVertices()) {
            vertex.nx = nx;
            vertex.ny = ny;
            vertex.nz = nz;
        }
    }

    @Override
    public void prepareCap(Polygon polygon, Plane plane, QuadTemplate template) {
        polygon.generateUV(template);
    }

    private static ClipVertex readVertex(int[] data, int index) {
        int base = index * STRIDE;

        float x = Float.intBitsToFloat(data[base]);
        float y = Float.intBitsToFloat(data[base + 1]);
        float z = Float.intBitsToFloat(data[base + 2]);

        int color = data[base + 3];

        float u = Float.intBitsToFloat(data[base + 4]);
        float v = Float.intBitsToFloat(data[base + 5]);

        int light = data[base + 6];

        // There are no normals before 1.15
        int packedNormal = STRIDE > 7 ? data[base + 7] : 0;
        byte nx = (byte) packedNormal;
        byte ny = (byte) (packedNormal >> 8);
        byte nz = (byte) (packedNormal >> 16);

        return new ClipVertex(new Vec3d(x, y, z), u, v, color, light, nx, ny, nz);
    }

    private static void writeVertex(int[] data, int index, ClipVertex v) {
        int base = index * STRIDE;

        // DefaultVertexFormats.BLOCK as we can only cut blocks
        data[base] = Float.floatToRawIntBits((float)v.pos.x);
        data[base + 1] = Float.floatToRawIntBits((float)v.pos.y);
        data[base + 2] = Float.floatToRawIntBits((float)v.pos.z);

        data[base + 3] = v.color;

        data[base + 4] = Float.floatToRawIntBits(v.u);
        data[base + 5] = Float.floatToRawIntBits(v.v);

        data[base + 6] = v.light;

        if (STRIDE > 7) {
            data[base + 7] = (v.nx & 0xff) | ((v.ny & 0xff) << 8) | ((v.nz & 0xff) << 16);
        }
    }
}