// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 ZCT Studio

package io.github.zct_studio.erbium.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import net.minecraft.client.KeyMapping;

/**
 * Platform bridge for dispatching synthetic input events (e.g. Forge/NeoForge
 * {@code InputEvent.Key} and {@code InputEvent.MouseButton.Pre/Post}) when
 * Erbium consumes a native key/mouse event and triggers a modded KeyMapping.
 *
 * <p>Fabric/Quilt intentionally defaults to a no-op bridge (never replaying
 * {@code KeyboardHandler.keyPress} or {@code MouseHandler.onPress}); an
 * extension bridge may be registered explicitly via {@link #register(Bridge)}.
 */
public final class SyntheticInputBridge {
    private static final System.Logger LOGGER = System.getLogger("Erbium");

    public interface Bridge {
        boolean isAvailable();
        default boolean supportsKeyboard() { return isAvailable(); }
        default boolean supportsMouse() { return isAvailable(); }
        /** {@code true} when backed by Forge/NeoForge InputEvent bus (which already feeds Kuma/Balm). */
        default boolean isFmlBus() { return false; }
        void dispatchKey(int keyCode, int scanCode, int action, int modifiers);
        /** Returns {@code true} if the Pre event was canceled (in which case Post must not run). */
        boolean dispatchMousePre(int button, int action, int modifiers);
        void dispatchMousePost(int button, int action, int modifiers);
        /** Platform {@code KeyModifier.NONE} constant, or {@code null} if not applicable. */
        Object noneKeyModifier();
    }

    private static final Bridge NOOP = new Bridge() {
        @Override public boolean isAvailable() { return false; }
        @Override public void dispatchKey(int keyCode, int scanCode, int action, int modifiers) {}
        @Override public boolean dispatchMousePre(int button, int action, int modifiers) { return false; }
        @Override public void dispatchMousePost(int button, int action, int modifiers) {}
        @Override public Object noneKeyModifier() { return null; }
    };

    private static volatile boolean initialized;
    private static volatile Bridge active;

    private SyntheticInputBridge() {}

    /** Registers a custom platform bridge (extension point for Fabric/Quilt or tests). */
    public static void register(Bridge bridge) {
        synchronized (SyntheticInputBridge.class) {
            active = bridge == null ? NOOP : bridge;
            initialized = true;
        }
    }

    public static boolean isAvailable() {
        return bridge().isAvailable();
    }

    public static boolean supports(InputConstants.Key key) {
        if (key == null) return false;
        Bridge current = bridge();
        return key.getType() == InputConstants.Type.MOUSE ? current.supportsMouse() : current.supportsKeyboard();
    }

    public static boolean isFmlBus() {
        return bridge().isFmlBus();
    }

    public static Object noneKeyModifier() {
        return bridge().noneKeyModifier();
    }

    private static volatile boolean conflictContextResolved;
    private static MethodHandle getConflictContextHandle;
    private static MethodHandle conflictContextActiveHandle;

    /** Checks Forge/NeoForge {@code mapping.getKeyConflictContext().isActive()}, defaulting to {@code true} if unavailable. */
    public static boolean isConflictContextActive(KeyMapping mapping) {
        if (mapping == null) return false;
        if (!conflictContextResolved) {
            synchronized (SyntheticInputBridge.class) {
                if (!conflictContextResolved) {
                    try {
                        Method getter = KeyMapping.class.getMethod("getKeyConflictContext");
                        Method active = getter.getReturnType().getMethod("isActive");
                        MethodHandles.Lookup lookup = MethodHandles.publicLookup();
                        getConflictContextHandle = lookup.unreflect(getter);
                        conflictContextActiveHandle = lookup.unreflect(active);
                    } catch (ReflectiveOperationException failure) {
                        LOGGER.log(System.Logger.Level.DEBUG, "Conflict context handles unavailable", failure);
                        getConflictContextHandle = null;
                        conflictContextActiveHandle = null;
                    }
                    conflictContextResolved = true;
                }
            }
        }
        if (getConflictContextHandle == null || conflictContextActiveHandle == null) return true;
        try {
            Object ctx = getConflictContextHandle.invoke(mapping);
            return ctx == null || Boolean.TRUE.equals(conflictContextActiveHandle.invoke(ctx));
        } catch (Throwable failure) {
            LOGGER.log(System.Logger.Level.DEBUG, "Failed to query key conflict context", failure);
            return true;
        }
    }

    private static volatile boolean nativeMatchResolved;
    private static MethodHandle nativeIsActiveAndMatchesHandle;

    /**
     * Invokes the loader's native {@code IKeyMappingExtension.isActiveAndMatches} /
     * {@code IForgeKeyMapping.isActiveAndMatches} default method directly via {@code findSpecial},
     * preserving exact native modifier, conflict-context, and {@code UNKNOWN} semantics outside
     * synthetic dispatch.
     */
    public static boolean invokeNativeIsActiveAndMatches(
            KeyMapping mapping, InputConstants.Key keyCode, MethodHandles.Lookup keyMappingLookup) {
        if (mapping == null) return false;
        if (!nativeMatchResolved) {
            synchronized (SyntheticInputBridge.class) {
                if (!nativeMatchResolved) {
                    MethodType type = MethodType.methodType(boolean.class, InputConstants.Key.class);
                    for (Class<?> iface : KeyMapping.class.getInterfaces()) {
                        try {
                            nativeIsActiveAndMatchesHandle =
                                keyMappingLookup.findSpecial(iface, "isActiveAndMatches", type, KeyMapping.class);
                            break;
                        } catch (NoSuchMethodException | IllegalAccessException ignored) {}
                    }
                    if (nativeIsActiveAndMatchesHandle == null) {
                        LOGGER.log(System.Logger.Level.WARNING, "Could not bind native isActiveAndMatches superinterface method");
                    }
                    nativeMatchResolved = true;
                }
            }
        }
        if (nativeIsActiveAndMatchesHandle == null) return false;
        try {
            return (boolean) nativeIsActiveAndMatchesHandle.invoke(mapping, keyCode);
        } catch (Throwable failure) {
            LOGGER.log(System.Logger.Level.WARNING, "Native isActiveAndMatches invocation failed", failure);
            return false;
        }
    }

    private static volatile boolean scanCodeResolved;
    private static MethodHandle scanCodeHandle;

    public static int keyScanCode(int keyCode) {
        if (keyCode < 0) return 0;
        if (!scanCodeResolved) {
            synchronized (SyntheticInputBridge.class) {
                if (!scanCodeResolved) {
                    // Minecraft 26.x keyboard input uses SDL scancodes; the companion value of a KeyEvent is
                    // the layout keycode. Older versions use GLFW key codes with a platform scancode.
                    Class<?> sdl = tryLoadClass("org.lwjgl.sdl.SDLKeyboard");
                    Method sdlMethod = sdl == null ? null
                        : tryMethod(sdl, "SDL_GetKeyFromScancode", int.class, short.class, boolean.class);
                    if (sdlMethod != null) {
                        try {
                            MethodHandle handle = MethodHandles.publicLookup().unreflect(sdlMethod);
                            scanCodeHandle = MethodHandles.insertArguments(handle, 1, (short) 0, false);
                        } catch (IllegalAccessException ignored) {
                            scanCodeHandle = null;
                        }
                    }
                    if (scanCodeHandle == null) {
                        Class<?> glfw = tryLoadClass("org.lwjgl.glfw.GLFW");
                        Method method = glfw == null ? null : tryMethod(glfw, "glfwGetKeyScancode", int.class);
                        if (method != null) {
                            try {
                                scanCodeHandle = MethodHandles.publicLookup().unreflect(method);
                            } catch (IllegalAccessException ignored) {
                                scanCodeHandle = null;
                            }
                        }
                    }
                    scanCodeResolved = true;
                }
            }
        }
        if (scanCodeHandle == null) return 0;
        try {
            return (int) scanCodeHandle.invoke(keyCode);
        } catch (Throwable ignored) {
            return 0;
        }
    }

    public static void dispatchKey(int keyCode, int scanCode, int action, int modifiers) {
        Bridge b = bridge();
        if (b.isAvailable()) b.dispatchKey(keyCode, scanCode, action, modifiers);
    }

    /**
     * Dispatches mouse Pre first; only dispatches mouse Post if Pre was not canceled.
     *
     * @return {@code true} if Pre canceled the event (Post was suppressed and callers should roll back
     *         key-state updates for a press), {@code false} otherwise
     */
    public static boolean dispatchMouse(int button, int action, int modifiers) {
        Bridge b = bridge();
        if (!b.isAvailable()) return false;
        if (b.dispatchMousePre(button, action, modifiers)) return true;
        b.dispatchMousePost(button, action, modifiers);
        return false;
    }

    private static Bridge bridge() {
        if (initialized) return active;
        synchronized (SyntheticInputBridge.class) {
            if (initialized) return active;
            Bridge detected = detectFmlBridge(
                "net.neoforged.neoforge.client.ClientHooks",
                "net.neoforged.neoforge.client.settings.KeyModifier"
            );
            if (detected == null) {
                detected = detectFmlBridge(
                    "net.minecraftforge.client.event.ForgeEventFactoryClient",
                    "net.minecraftforge.client.settings.KeyModifier"
                );
            }
            if (detected == null) {
                detected = detectFmlBridge(
                    "net.minecraftforge.client.ForgeHooksClient",
                    "net.minecraftforge.client.settings.KeyModifier"
                );
            }
            if (detected == null) {
                detected = detectFabricBalmBridge();
            }
            active = detected != null ? detected : NOOP;
            initialized = true;
            return active;
        }
    }

    /**
     * Fabric/Quilt bridge for Balm's {@code KeyInputEvent}, resolved and cached once.
     * Never replays {@code KeyboardHandler.keyPress}; gracefully degrades to {@code null} on any mismatch.
     */
    private static Bridge detectFabricBalmBridge() {
        try {
            Class<?> balmClass = tryLoadClass("net.blay09.mods.balm.api.Balm");
            Class<?> eventsClass = tryLoadClass("net.blay09.mods.balm.api.event.BalmEvents");
            Class<?> keyEventClass = tryLoadClass("net.blay09.mods.balm.api.event.client.KeyInputEvent");
            if (balmClass == null || eventsClass == null || keyEventClass == null) return null;

            Method getEvents = tryMethod(balmClass, "getEvents");
            Method fireEvent = tryMethod(eventsClass, "fireEvent", Object.class);
            Constructor<?> keyEventCtor = tryConstructor(keyEventClass, int.class, int.class, int.class, int.class);
            if (getEvents == null || fireEvent == null || keyEventCtor == null) return null;

            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            return new FabricBalmBridge(
                lookup.unreflect(getEvents),
                lookup.unreflect(fireEvent),
                lookup.unreflectConstructor(keyEventCtor)
            );
        } catch (Throwable failure) {
            LOGGER.log(System.Logger.Level.DEBUG, "Disabled Fabric Balm synthetic input bridge", failure);
            return null;
        }
    }

    private static Bridge detectFmlBridge(String hooksClassName, String keyModifierClassName) {
        Class<?> hooksClass = tryLoadClass(hooksClassName);
        if (hooksClass == null) return null;

        MethodHandles.Lookup lookup = MethodHandles.publicLookup();
        KeyDispatcher keyDispatcher = resolveKeyDispatcher(lookup, hooksClass);
        MouseDispatcher mouseDispatcher = resolveMouseDispatcher(lookup, hooksClass);
        if (keyDispatcher == null && mouseDispatcher == null) return null;

        Object noneModifier = resolveNoneModifier(keyModifierClassName);
        return new FmlBridge(keyDispatcher, mouseDispatcher, noneModifier);
    }

    private interface KeyDispatcher {
        void dispatch(int keyCode, int scanCode, int action, int modifiers) throws Throwable;
    }

    private interface MouseDispatcher {
        boolean dispatchPre(int button, int action, int modifiers) throws Throwable;
        void dispatchPost(int button, int action, int modifiers) throws Throwable;
    }

    private static KeyDispatcher resolveKeyDispatcher(MethodHandles.Lookup lookup, Class<?> hooksClass) {
        // Legacy / 1.20-1.21.8: onKeyInput(int key, int scanCode, int action, int modifiers)
        Method legacy = tryMethod(hooksClass, "onKeyInput", int.class, int.class, int.class, int.class);
        if (legacy != null) {
            try {
                MethodHandle handle = lookup.unreflect(legacy);
                return (key, scan, action, mods) -> handle.invoke(key, scan, action, mods);
            } catch (IllegalAccessException ignored) {}
        }

        // Modern / 1.21.9+: onKeyInput(KeyEvent, int action)
        Class<?> keyEventClass = tryLoadClass("net.minecraft.client.input.KeyEvent");
        if (keyEventClass != null) {
            Method modern = tryMethod(hooksClass, "onKeyInput", keyEventClass, int.class);
            if (modern != null) {
                try {
                    MethodHandle handle = lookup.unreflect(modern);
                    Constructor<?> ctor4 = tryConstructor(keyEventClass, int.class, int.class, int.class, boolean.class);
                    if (ctor4 != null) {
                        MethodHandle make = lookup.unreflectConstructor(ctor4);
                        return (key, scan, action, mods) -> handle.invoke(make.invoke(key, scan, mods, false), action);
                    }
                    Constructor<?> ctor3 = tryConstructor(keyEventClass, int.class, int.class, int.class);
                    if (ctor3 != null) {
                        MethodHandle make = lookup.unreflectConstructor(ctor3);
                        return (key, scan, action, mods) -> handle.invoke(make.invoke(key, scan, mods), action);
                    }
                } catch (IllegalAccessException ignored) {}
            }
        }
        return null;
    }

    private static MouseDispatcher resolveMouseDispatcher(MethodHandles.Lookup lookup, Class<?> hooksClass) {
        // Legacy / 1.20-1.21.8: onMouseButtonPre(int, int, int) -> boolean, onMouseButtonPost(int, int, int) -> void
        Method preLegacy = tryMethod(hooksClass, "onMouseButtonPre", int.class, int.class, int.class);
        Method postLegacy = tryMethod(hooksClass, "onMouseButtonPost", int.class, int.class, int.class);
        if (preLegacy != null && postLegacy != null) {
            try {
                MethodHandle pre = lookup.unreflect(preLegacy);
                MethodHandle post = lookup.unreflect(postLegacy);
                return new MouseDispatcher() {
                    @Override public boolean dispatchPre(int button, int action, int mods) throws Throwable {
                        return Boolean.TRUE.equals(pre.invoke(button, action, mods));
                    }
                    @Override public void dispatchPost(int button, int action, int mods) throws Throwable {
                        post.invoke(button, action, mods);
                    }
                };
            } catch (IllegalAccessException ignored) {}
        }

        // Modern / 1.21.9+: onMouseButtonPre(MouseButtonInfo, int) -> boolean, onMouseButtonPost(MouseButtonInfo, int) -> void
        Class<?> infoClass = tryLoadClass("net.minecraft.client.input.MouseButtonInfo");
        if (infoClass != null) {
            Method preModern = tryMethod(hooksClass, "onMouseButtonPre", infoClass, int.class);
            Method postModern = tryMethod(hooksClass, "onMouseButtonPost", infoClass, int.class);
            Constructor<?> ctor = tryConstructor(infoClass, int.class, int.class);
            if (preModern != null && postModern != null && ctor != null) {
                try {
                    MethodHandle pre = lookup.unreflect(preModern);
                    MethodHandle post = lookup.unreflect(postModern);
                    MethodHandle make = lookup.unreflectConstructor(ctor);
                    return new MouseDispatcher() {
                        @Override public boolean dispatchPre(int button, int action, int mods) throws Throwable {
                            return Boolean.TRUE.equals(pre.invoke(make.invoke(button, mods), action));
                        }
                        @Override public void dispatchPost(int button, int action, int mods) throws Throwable {
                            post.invoke(make.invoke(button, mods), action);
                        }
                    };
                } catch (IllegalAccessException ignored) {}
            }
        }
        return null;
    }

    private static Object resolveNoneModifier(String className) {
        Class<?> cls = tryLoadClass(className);
        if (cls == null) return null;
        try {
            return cls.getField("NONE").get(null);
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }

    private static Class<?> tryLoadClass(String name) {
        try {
            return Class.forName(name, false, SyntheticInputBridge.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError first) {
            ClassLoader context = Thread.currentThread().getContextClassLoader();
            if (context == null) return null;
            try {
                return Class.forName(name, false, context);
            } catch (ClassNotFoundException | LinkageError ignored) {
                return null;
            }
        }
    }

    private static Method tryMethod(Class<?> owner, String name, Class<?>... params) {
        try {
            return owner.getMethod(name, params);
        } catch (NoSuchMethodException ignored) {
            return null;
        }
    }

    private static Constructor<?> tryConstructor(Class<?> owner, Class<?>... params) {
        try {
            return owner.getConstructor(params);
        } catch (NoSuchMethodException ignored) {
            return null;
        }
    }

    private record FmlBridge(KeyDispatcher keyDispatcher, MouseDispatcher mouseDispatcher, Object noneKeyModifier)
        implements Bridge {
        @Override public boolean isAvailable() {
            return keyDispatcher != null || mouseDispatcher != null;
        }

        @Override public boolean supportsKeyboard() { return keyDispatcher != null; }
        @Override public boolean supportsMouse() { return mouseDispatcher != null; }

        @Override public boolean isFmlBus() {
            return true;
        }

        @Override public void dispatchKey(int keyCode, int scanCode, int action, int modifiers) {
            if (keyDispatcher == null) return;
            try {
                keyDispatcher.dispatch(keyCode, scanCode, action, modifiers);
            } catch (Throwable failure) {
                LOGGER.log(System.Logger.Level.WARNING, "Failed to dispatch synthetic key input event", failure);
            }
        }

        @Override public boolean dispatchMousePre(int button, int action, int modifiers) {
            if (mouseDispatcher == null) return false;
            try {
                return mouseDispatcher.dispatchPre(button, action, modifiers);
            } catch (Throwable failure) {
                LOGGER.log(System.Logger.Level.WARNING, "Failed to dispatch synthetic mouse pre event", failure);
                return true;
            }
        }

        @Override public void dispatchMousePost(int button, int action, int modifiers) {
            if (mouseDispatcher == null) return;
            try {
                mouseDispatcher.dispatchPost(button, action, modifiers);
            } catch (Throwable failure) {
                LOGGER.log(System.Logger.Level.WARNING, "Failed to dispatch synthetic mouse post event", failure);
            }
        }
    }

    private record FabricBalmBridge(MethodHandle getEvents, MethodHandle fireEvent, MethodHandle keyEventCtor)
        implements Bridge {
        @Override public boolean isAvailable() { return true; }
        @Override public boolean supportsMouse() { return false; }

        @Override public void dispatchKey(int keyCode, int scanCode, int action, int modifiers) {
            try {
                Object events = getEvents.invoke();
                if (events == null) return;
                Object event = keyEventCtor.invoke(keyCode, scanCode, action, modifiers);
                fireEvent.invoke(events, event);
            } catch (Throwable failure) {
                LOGGER.log(System.Logger.Level.WARNING, "Failed to dispatch synthetic Fabric Balm KeyInputEvent", failure);
            }
        }

        @Override public boolean dispatchMousePre(int button, int action, int modifiers) { return false; }
        @Override public void dispatchMousePost(int button, int action, int modifiers) {}
        @Override public Object noneKeyModifier() { return null; }
    }
}
