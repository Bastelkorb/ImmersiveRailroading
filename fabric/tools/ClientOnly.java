import org.objectweb.asm.*;
import java.util.*;
import java.util.zip.*;

/**
 * Before 1.17 the dedicated server lacks many methods of common classes, but the sources are compiled against the client as well.
 * Fails if our code uses something from outside of the client parts that would crash a server.
 * Arguments: class path of the compiler, class folders...
 */
public class ClientOnly {
    /** These are only ever loaded or called on the client */
    static final List<String> CLIENT_PARTS = List.of("cam72cam/mod/render/", "cam72cam/mod/gui/", "cam72cam/mod/platform/client/", "cam72cam/mod/mixin/",
            "cam72cam/mod/input/Keyboard", "cam72cam/mod/event/ClientEvents", "cam72cam/mod/ModCore$ClientProxy",
            "cam72cam/mod/MinecraftClient", "cam72cam/mod/net/ClientPackets", "cam72cam/mod/resource/Data$ClientProxy");

    static final Map<String, String[]> supers = new HashMap<>();
    static final Map<String, Boolean> members = new HashMap<>();
    static final Set<String> clientClasses = new HashSet<>();

    static boolean isClient(String desc) { return desc.equals("Lnet/fabricmc/api/Environment;"); }
    static AnnotationVisitor env(Runnable r) {
        return new AnnotationVisitor(Opcodes.ASM9) { public void visitEnum(String n, String d, String v) { if (v.equals("CLIENT")) r.run(); } };
    }
    static class Scan extends ClassVisitor {
        String name;
        Scan() { super(Opcodes.ASM9); }
        public void visit(int v, int a, String n, String s, String sup, String[] itf) {
            name = n; List<String> l = new ArrayList<>(); if (sup != null) l.add(sup); l.addAll(Arrays.asList(itf)); supers.put(n, l.toArray(new String[0]));
        }
        public AnnotationVisitor visitAnnotation(String d, boolean vis) { return isClient(d) ? env(() -> clientClasses.add(name)) : null; }
        public MethodVisitor visitMethod(int a, String n, String d, String s, String[] e) {
            String k = name + "." + n + d; members.put(k, false);
            return new MethodVisitor(Opcodes.ASM9) { public AnnotationVisitor visitAnnotation(String ad, boolean vis) { return isClient(ad) ? env(() -> members.put(k, true)) : null; } };
        }
        public FieldVisitor visitField(int a, String n, String d, String s, Object val) {
            String k = name + "." + n + d; members.put(k, false);
            return new FieldVisitor(Opcodes.ASM9) { public AnnotationVisitor visitAnnotation(String ad, boolean vis) { return isClient(ad) ? env(() -> members.put(k, true)) : null; } };
        }
    }
    static Boolean lookup(String owner, String m) {
        Boolean b = members.get(owner + "." + m);
        if (b != null) return b;
        String[] s = supers.get(owner);
        if (s != null) for (String p : s) { b = lookup(p, m); if (b != null) return b; }
        return null;
    }
    static byte[][] read(String path) throws Exception {
        List<byte[]> l = new ArrayList<>();
        java.io.File f = new java.io.File(path);
        if (!f.exists() || f.isFile() && !path.endsWith(".jar")) return new byte[0][];
        if (f.isDirectory()) { try (var w = java.nio.file.Files.walk(f.toPath())) { for (var p : (Iterable<java.nio.file.Path>) w::iterator) if (p.toString().endsWith(".class")) l.add(java.nio.file.Files.readAllBytes(p)); } }
        else try (ZipFile z = new ZipFile(f)) { for (var e : Collections.list(z.entries())) if (e.getName().endsWith(".class")) l.add(z.getInputStream(e).readAllBytes()); }
        return l.toArray(new byte[0][]);
    }
    public static void main(String[] a) throws Exception {
        for (String jar : a[0].split(java.io.File.pathSeparator)) for (byte[] b : read(jar)) new ClassReader(b).accept(new Scan(), ClassReader.SKIP_CODE);
        List<byte[]> ours = new ArrayList<>();
        for (int i = 1; i < a.length; i++) ours.addAll(Arrays.asList(read(a[i])));
        for (byte[] b : ours) new ClassReader(b).accept(new Scan(), ClassReader.SKIP_CODE);
        TreeSet<String> out = new TreeSet<>();
        for (byte[] b : ours) new ClassReader(b).accept(new ClassVisitor(Opcodes.ASM9) {
            String name;
            public void visit(int v, int ac, String n, String s, String sup, String[] itf) { name = n; }
            public MethodVisitor visitMethod(int ac, String n, String d, String s, String[] e) {
                if (n.equals("clientEvent") || clientClasses.contains(name) || CLIENT_PARTS.stream().anyMatch(name::startsWith) || Boolean.TRUE.equals(members.get(name + "." + n + d))) return null;
                String from = name.substring(name.lastIndexOf('/') + 1) + "." + n;
                return new MethodVisitor(Opcodes.ASM9) {
                    void ref(String o, String m) {
                        // Our own ones are marked, whoever calls them has to check the side. An override may call what it replaces.
                        if (o.startsWith("cam72cam") || m.equals(n + d)) return;
                        if (clientClasses.contains(o)) { if (!o.startsWith("net/minecraft/client/")) out.add("CLASS " + o + " <- " + from); }
                        else if (Boolean.TRUE.equals(lookup(o, m))) out.add(o.substring(o.lastIndexOf('/') + 1) + "." + m.replaceAll("\\(.*", "()") + " <- " + from);
                    }
                    public void visitMethodInsn(int op, String o, String mn, String md, boolean itf) { ref(o, mn + md); }
                    public void visitFieldInsn(int op, String o, String fn, String fd) { ref(o, fn + fd); }
                    public void visitInvokeDynamicInsn(String in, String id, Handle h, Object... args) { for (Object x : args) if (x instanceof Handle g) ref(g.getOwner(), g.getName() + g.getDesc()); }
                };
            }
        }, 0);
        out.forEach(line -> System.out.println("Does not exist on a server: " + line));
        System.out.println(ours.size() + " classes checked, " + out.size() + " problems");
        if (!out.isEmpty()) System.exit(1);
    }
}
