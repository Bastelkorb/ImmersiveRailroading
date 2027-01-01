package cam72cam.mod.platform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;
import org.spongepowered.asm.mixin.transformer.ext.Extensions;
import org.spongepowered.asm.mixin.transformer.ext.IExtension;
import org.spongepowered.asm.mixin.transformer.ext.ITargetClassContext;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Gives some methods of the dedicated server the name that mods know them by.
 * <p>
 * Names are looked up in the interface that declares a method. Mojang left out what the server does not call from there, so the
 * methods that implement it keep their obfuscated name. Without this Legacy Fabric API does not find Registry.get and no server starts.
 * It has to happen before the mixins of any mod are prepared, which a mixin can not do itself.
 */
public class ServerNames implements IMixinConfigPlugin, IExtension {
    private static final String REGISTRY_GET = "c(Ljava/lang/Object;)Ljava/lang/Object;";
    /** Class, then obfuscated name and descriptor, then the name it should have. MixinMissingNames has to target all of them. */
    private static final Map<String, Map<String, String>> NAMES = Map.of(
            "net/minecraft/class_1150", Map.of(
                    "b(Lnet/minecraft/class_2552;)Lnet/minecraft/class_1170;", "method_8577",
                    "N()Lnet/minecraft/class_1160;", "method_8575"),
            "net/minecraft/class_1367", Map.of(
                    REGISTRY_GET, "method_4382",
                    "c()Ljava/util/Set;", "method_12583"),
            "net/minecraft/class_1342", Map.of(REGISTRY_GET, "method_4382"),
            "net/minecraft/class_1940", Map.of(REGISTRY_GET, "method_4382"),
            "net/minecraft/class_1943", Map.of(REGISTRY_GET, "method_4382"),
            "net/minecraft/class_1468", Map.of(
                    "h()Z", "method_4863",
                    "i()Lnet/minecraft/class_1599$class_2290;", "method_9363"),
            "net/minecraft/class_99", Map.of("c(Ljava/lang/String;)Lnet/minecraft/class_100;", "method_253"));

    @Override
    public void onLoad(String mixinPackage) {
        if (MixinEnvironment.getCurrentEnvironment().getSide() == MixinEnvironment.Side.SERVER
                && MixinEnvironment.getCurrentEnvironment().getActiveTransformer() instanceof IMixinTransformer transformer
                && transformer.getExtensions() instanceof Extensions extensions) {
            extensions.add(this);
        }
    }

    @Override
    public boolean checkActive(MixinEnvironment environment) {
        return true;
    }

    @Override
    public void preApply(ITargetClassContext context) {
        ClassNode node = context.getClassNode();
        Map<String, String> names = NAMES.get(node.name);
        if (names == null) {
            return;
        }
        for (MethodNode method : List.copyOf(node.methods)) {
            // The old name leads back to the subclass, so what calls its superclass has to use the new one
            for (AbstractInsnNode instruction : method.instructions.toArray()) {
                if (instruction instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKESPECIAL && !call.owner.equals(node.name)) {
                    call.name = NAMES.getOrDefault(call.owner, Map.of()).getOrDefault(call.name + call.desc, call.name);
                }
            }
            String name = names.get(method.name + method.desc);
            if (name != null && node.methods.stream().noneMatch(other -> other.name.equals(name) && other.desc.equals(method.desc))) {
                node.methods.add(bridge(node, method, name));
                method.name = name;
            }
        }
    }

    /** The game itself still calls the old name */
    private static MethodNode bridge(ClassNode owner, MethodNode method, String name) {
        MethodNode bridge = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE, method.name, method.desc, null, null);
        bridge.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        int slot = 1;
        for (Type argument : Type.getArgumentTypes(method.desc)) {
            bridge.instructions.add(new VarInsnNode(argument.getOpcode(Opcodes.ILOAD), slot));
            slot += argument.getSize();
        }
        bridge.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, owner.name, name, method.desc, false));
        Type result = Type.getReturnType(method.desc);
        bridge.instructions.add(new InsnNode(result.getOpcode(Opcodes.IRETURN)));
        bridge.maxLocals = slot;
        bridge.maxStack = Math.max(slot, result.getSize());
        return bridge;
    }

    @Override
    public void postApply(ITargetClassContext context) {
    }

    @Override
    public void export(MixinEnvironment environment, String name, boolean force, ClassNode node) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
