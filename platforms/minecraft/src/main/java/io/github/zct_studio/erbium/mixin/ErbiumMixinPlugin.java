// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.mixin;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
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

    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }

    @Override public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.endsWith(".SyntheticKeyExtensionMixin")) {
            return hasFmlKeyExtension();
        }
        return true;
    }

    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
    @Override public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
