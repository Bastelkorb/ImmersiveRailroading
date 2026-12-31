package cam72cam.immersiverailroading.script.modules;

import cam72cam.immersiverailroading.script.LuaFunction;
import cam72cam.immersiverailroading.script.LuaModule;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.math.Vec3i;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.lib.OneArgFunction;
import org.luaj.vm2.lib.TwoArgFunction;
import util.Matrix4;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiFunction;

public class ScriptVectorUtil {
    public static class VectorLibrary implements LuaModule {
        public VectorLibrary() {}

        @LuaFunction(module = "vec", name = "new")
        private LuaValue create(LuaValue x, LuaValue y, LuaValue z) {
            return constructVec3Table(x, y, z);
        }

        @LuaFunction(module = "VecUtil")
        private LuaValue add(LuaValue vec1, LuaValue vec2) {
            vec1.set("x", vec1.get("x").add(vec2.get("x")));
            vec1.set("y", vec1.get("y").add(vec2.get("y")));
            vec1.set("z", vec1.get("z").add(vec2.get("z")));
            return vec1;
        }

        @LuaFunction(module = "VecUtil")
        private LuaValue scale(LuaValue vec, LuaValue mul) {
            vec.set("x", vec.get("x").mul(mul));
            vec.set("y", vec.get("y").mul(mul));
            vec.set("z", vec.get("z").mul(mul));
            return vec;
        }

        @LuaFunction(module = "VecUtil")
        private LuaValue length(LuaValue vec) {
            double x = vec.get("x").todouble();
            double y = vec.get("y").todouble();
            double z = vec.get("z").todouble();
            return LuaValue.valueOf(Math.sqrt(x * x + y * y + z * z));
        }

        @LuaFunction(module = "VecUtil")
        private LuaValue lengthSquared(LuaValue vec) {
            double x = vec.get("x").todouble();
            double y = vec.get("y").todouble();
            double z = vec.get("z").todouble();
            return LuaValue.valueOf(x * x + y * y + z * z);
        }

        @LuaFunction(module = "VecUtil")
        private LuaValue applyMatrix(LuaValue matrix, LuaValue vec) {
            Matrix4 matrix4 = convertToMatrix4((LuaTable) matrix);
            Vec3d vec3d = convertToVec3d(vec);
            return constructVec3Table(matrix4.apply(vec3d));
        }
    }

    public static LuaTable constructVec3Table(Vec3i vec3i){
        return constructVec3Table(vec3i.x, vec3i.y, vec3i.z);
    }

    public static LuaTable constructVec3Table(Vec3d vec3d){
        return constructVec3Table(vec3d.x, vec3d.y, vec3d.z);
    }

    public static LuaTable constructVec3Table(LuaValue x, LuaValue y, LuaValue z){
        return constructVec3Table(x.todouble(), y.todouble(), z.todouble());
    }

    public static LuaTable constructVec3Table(double x, double y, double z){
        LuaTable vector3d = new LuaTable();
        vector3d.set("x", x);
        vector3d.set("y", y);
        vector3d.set("z", z);
        vector3d.setmetatable(VECTOR_META);
        return vector3d;
    }

    /** Functions of the documented class "vec". They are not part of the table itself, scripts may iterate over that. */
    private static final LuaTable VECTOR_META = new LuaTable();

    static {
        Map<String, BiFunction<Vec3d, LuaValue, LuaValue>> functions = new HashMap<>();
        functions.put("add", (self, other) -> constructVec3Table(self.add(convertToVec3d(other))));
        functions.put("subtract", (self, other) -> constructVec3Table(self.subtract(convertToVec3d(other))));
        functions.put("scale", (self, scale) -> constructVec3Table(self.scale(scale.checkdouble())));
        functions.put("normalize", (self, none) -> constructVec3Table(self.scale(1 / self.length())));
        functions.put("min", (self, value) -> {
            Vec3d other = convertToVec3d(value);
            return constructVec3Table(Math.min(self.x, other.x), Math.min(self.y, other.y), Math.min(self.z, other.z));
        });
        functions.put("max", (self, value) -> {
            Vec3d other = convertToVec3d(value);
            return constructVec3Table(Math.max(self.x, other.x), Math.max(self.y, other.y), Math.max(self.z, other.z));
        });
        functions.put("dotProduct", (self, value) -> {
            Vec3d other = convertToVec3d(value);
            return LuaValue.valueOf(self.x * other.x + self.y * other.y + self.z * other.z);
        });
        functions.put("crossProduct", (self, value) -> {
            Vec3d other = convertToVec3d(value);
            return constructVec3Table(self.y * other.z - self.z * other.y, self.z * other.x - self.x * other.z, self.x * other.y - self.y * other.x);
        });
        functions.put("length", (self, none) -> LuaValue.valueOf(self.length()));
        functions.put("lengthSquared", (self, none) -> LuaValue.valueOf(self.x * self.x + self.y * self.y + self.z * self.z));
        functions.put("equals", (self, value) -> {
            Vec3d other = convertToVec3d(value);
            return LuaValue.valueOf(self.x == other.x && self.y == other.y && self.z == other.z);
        });
        functions.put("rotateYaw", (self, angle) -> {
            double sin = Math.sin(Math.toRadians(angle.checkdouble()));
            double cos = Math.cos(Math.toRadians(angle.checkdouble()));
            return constructVec3Table(cos * self.x + sin * self.z, self.y, -sin * self.x + cos * self.z);
        });
        functions.put("toString", (self, none) -> LuaValue.valueOf(String.format("(%s, %s, %s)", self.x, self.y, self.z)));

        VECTOR_META.set("__index", new TwoArgFunction() {
            @Override
            public LuaValue call(LuaValue self, LuaValue key) {
                BiFunction<Vec3d, LuaValue, LuaValue> function = functions.get(key.tojstring());
                if (function == null) {
                    return key.tojstring().equals("type") ? LuaValue.valueOf("vec") : NIL;
                }
                // Called with a dot, so the function has to know its vector
                return new OneArgFunction() {
                    @Override
                    public LuaValue call(LuaValue arg) {
                        return function.apply(convertToVec3d(self), arg);
                    }
                };
            }
        });
    }

    public static LuaTable constructMatrix4Table(Matrix4 matrix4){
        LuaTable matrix = new LuaTable();
        matrix.set("m00", matrix4.m00);
        matrix.set("m01", matrix4.m01);
        matrix.set("m02", matrix4.m02);
        matrix.set("m03", matrix4.m03);
        matrix.set("m10", matrix4.m10);
        matrix.set("m11", matrix4.m11);
        matrix.set("m12", matrix4.m12);
        matrix.set("m13", matrix4.m13);
        matrix.set("m20", matrix4.m20);
        matrix.set("m21", matrix4.m21);
        matrix.set("m22", matrix4.m22);
        matrix.set("m23", matrix4.m23);
        matrix.set("m30", matrix4.m30);
        matrix.set("m31", matrix4.m31);
        matrix.set("m32", matrix4.m32);
        matrix.set("m33", matrix4.m33);
        return matrix;
    }

    public static Vec3i convertToVec3i(LuaValue vector){
        // Rounds down, so that positions below zero belong to the right block
        return new Vec3i(convertToVec3d(vector));
    }

    public static Vec3d convertToVec3d(LuaValue vector){
        return new Vec3d(vector.get("x").todouble(), vector.get("y").todouble(), vector.get("z").todouble());
    }

    public static Matrix4 convertToMatrix4(LuaTable matrix){
        return new Matrix4(matrix.get("m00").todouble(), matrix.get("m01").todouble(), matrix.get("m02").todouble(), matrix.get("m03").todouble(),
                matrix.get("m10").todouble(), matrix.get("m11").todouble(), matrix.get("m12").todouble(), matrix.get("m13").todouble(),
                matrix.get("m20").todouble(), matrix.get("m21").todouble(), matrix.get("m22").todouble(), matrix.get("m23").todouble(),
                matrix.get("m30").todouble(), matrix.get("m31").todouble(), matrix.get("m32").todouble(), matrix.get("m33").todouble());
    }
}
