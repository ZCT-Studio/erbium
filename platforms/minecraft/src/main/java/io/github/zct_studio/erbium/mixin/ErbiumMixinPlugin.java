// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Keeps {@code erbium.mixins.json} identical across Fabric, Forge, and NeoForge
 * while applying {@code SyntheticKeyExtensionMixin} only when an FML key-mapping
 * extension interface is present on the classpath.
 */
public final class ErbiumMixinPlugin implements IMixinConfigPlugin {
    private static final String NEOFORGE_EXT = "net/neoforged/neoforge/client/extensions/IKeyMappingExtension.class";
    private static final String FORGE_EXT = "net/minecraftforge/client/extensions/IForgeKeyMapping.class";

    private static boolean hasFmlKeyExtension() {
        ClassLoader own = ErbiumMixinPlugin.class.getClassLoader();
        ClassLoader context = Thread.currentThread().getContextClassLoader();
        return hasResource(own, NEOFORGE_EXT) || hasResource(own, FORGE_EXT)
            || hasResource(context, NEOFORGE_EXT) || hasResource(context, FORGE_EXT);
    }

    private static boolean hasResource(ClassLoader loader, String path) {
        return loader != null && loader.getResource(path) != null;
    }

    private static boolean isMixin(String mixinClassName, String simpleName) {
        if (mixinClassName == null) return false;
        int dot = mixinClassName.lastIndexOf('.');
        String actual = dot >= 0 ? mixinClassName.substring(dot + 1) : mixinClassName;
        return actual.equals(simpleName) || actual.startsWith(simpleName + "_");
    }

    private static String mixinSuffix(String mixinClassName, String simpleName) {
        int dot = mixinClassName.lastIndexOf('.');
        String actual = dot >= 0 ? mixinClassName.substring(dot + 1) : mixinClassName;
        return actual.startsWith(simpleName + "_") ? actual.substring(simpleName.length()) : "";
    }

    private static String clientErbiumInternalName(String suffix) {
        String base = "io/github/zct_studio/erbium/client/ClientErbium";
        if (suffix != null && !suffix.isEmpty()) {
            String suffixed = base + suffix;
            ClassLoader own = ErbiumMixinPlugin.class.getClassLoader();
            ClassLoader context = Thread.currentThread().getContextClassLoader();
            if (hasResource(own, suffixed + ".class") || hasResource(context, suffixed + ".class")) {
                return suffixed;
            }
        }
        return base;
    }

    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }

    @Override public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (isMixin(mixinClassName, "SyntheticKeyExtensionMixin")) {
            return hasFmlKeyExtension();
        }
        return true;
    }

    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    /**
     * Mods such as Balm declare {@code @Accessor("key") InputConstants.Key getKey()} on
     * {@code KeyMapping}. Because SpongeMixin runs {@code applyAccessors} after
     * {@code prepareInjections}, that accessor replaces Forge's {@code getKey()} method node and
     * drops {@code MinecraftInputMixin}'s {@code @Inject}. Re-hook the live {@code getKey()} here
     * whenever our injection is missing.
     */
    @Override public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (!isMixin(mixinClassName, "MinecraftInputMixin")) return;
        MethodNode getKey = null;
        for (MethodNode method : targetClass.methods) {
            if ("getKey".equals(method.name)
                    && method.desc != null && method.desc.startsWith("()L") && method.desc.endsWith(";")) {
                getKey = method;
                break;
            }
        }
        if (getKey == null || getKey.instructions == null || getKey.instructions.size() == 0) return;
        for (AbstractInsnNode insn = getKey.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof MethodInsnNode call
                    && (call.name.contains("erbium$getKey") || "resolveGetKey".equals(call.name))) {
                return;
            }
        }
        String clientOwner = clientErbiumInternalName(mixinSuffix(mixinClassName, "MinecraftInputMixin"));
        String keyType = getKey.desc.substring(2);
        String resolveDesc = "(L" + targetClass.name + ";" + keyType + ")" + keyType;
        boolean patched = false;
        for (AbstractInsnNode insn = getKey.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn.getOpcode() == Opcodes.ARETURN) {
                InsnList hook = new InsnList();
                hook.add(new VarInsnNode(Opcodes.ALOAD, 0));
                hook.add(new InsnNode(Opcodes.SWAP));
                hook.add(new MethodInsnNode(
                    Opcodes.INVOKESTATIC,
                    clientOwner,
                    "resolveGetKey",
                    resolveDesc,
                    false
                ));
                getKey.instructions.insertBefore(insn, hook);
                patched = true;
            }
        }
        if (patched) {
            getKey.maxStack = Math.max(getKey.maxStack + 1, 2);
        }
    }
}
