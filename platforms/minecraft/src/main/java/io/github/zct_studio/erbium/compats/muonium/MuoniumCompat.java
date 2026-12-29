// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.compats.muonium;

import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.client.ClientErbium;
import io.github.zct_studio.erbium.core.ErbiumLog;
import io.github.zct_studio.erbium.mixin.KeyMappingMixin;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;

public final class MuoniumCompat {
    public static final String OPEN_MUSIC_KEY = "key.muonium.open_music";
    public static final String PREVIOUS_TRACK_KEY = "key.muonium.previous_track";
    public static final String NEXT_TRACK_KEY = "key.muonium.next_track";
    public static final String VOLUME_UP_KEY = "key.muonium.volume_up";
    public static final String VOLUME_DOWN_KEY = "key.muonium.volume_down";
    public static final String TOGGLE_PAUSE_KEY = "key.muonium.toggle_pause";
    public static final String QUICK_SEARCH_KEY = "key.muonium.quick_search";
    public static final String AMBIENT_NOW_KEY = "key.muonium.ambient_now";
    public static final String SPEAKER_PLACE_KEY = "key.muonium.speaker_place";

    private static final Set<String> MUONIUM_KEYS = Set.of(
        OPEN_MUSIC_KEY,
        PREVIOUS_TRACK_KEY,
        NEXT_TRACK_KEY,
        VOLUME_UP_KEY,
        VOLUME_DOWN_KEY,
        TOGGLE_PAUSE_KEY,
        QUICK_SEARCH_KEY,
        AMBIENT_NOW_KEY,
        SPEAKER_PLACE_KEY
    );

    private static final Map<String, String> ACTION_TO_KEY = Map.of(
        "OPEN_PLAYER", OPEN_MUSIC_KEY,
        "PREVIOUS", PREVIOUS_TRACK_KEY,
        "NEXT", NEXT_TRACK_KEY,
        "VOLUME_UP", VOLUME_UP_KEY,
        "VOLUME_DOWN", VOLUME_DOWN_KEY,
        "TOGGLE_PAUSE", TOGGLE_PAUSE_KEY,
        "QUICK_SEARCH", QUICK_SEARCH_KEY,
        "AMBIENT_NOW", AMBIENT_NOW_KEY,
        "SPEAKER_PLACE", SPEAKER_PLACE_KEY
    );

    private static volatile boolean resolved;
    private static volatile boolean present;
    private static MethodHandle toggleSearchHandle;
    private static KeyMapping pendingSearch;

    private static volatile boolean dispatchChecked;
    private static volatile boolean dispatchPresent;
    private static volatile boolean dispatchPatched;
    private static volatile boolean helpersResolved;
    private static MethodHandle suppressesHotkeysHandle;
    private static MethodHandle isPlayerUiHandle;
    private static MethodHandle enqueueHandle;
    private static MethodHandle textInputActiveHandle;
    private static final Map<String, MethodHandle> ACTION_HANDLES = new HashMap<>();

    private MuoniumCompat() {}

    public static boolean isQuickSearch(KeyMapping mapping) {
        return mapping != null && QUICK_SEARCH_KEY.equals(mapping.getName());
    }

    public static boolean isMuoniumKey(KeyMapping mapping) {
        return mapping != null && MUONIUM_KEYS.contains(mapping.getName());
    }

    public static boolean isDispatchPatched() {
        return dispatchPatched;
    }

    public static boolean hasDispatch() {
        if (!dispatchChecked) patchDispatch();
        return dispatchPresent;
    }

    public static boolean isManagedByErbium(KeyMapping mapping, boolean customVanilla) {
        return (isQuickSearch(mapping) && available())
            || (isMuoniumKey(mapping) && hasDispatch() && customVanilla);
    }

    public static boolean available() {
        if (resolved) return present;
        synchronized (MuoniumCompat.class) {
            if (resolved) return present;
            try {
                ClassLoader loader = MuoniumCompat.class.getClassLoader();
                Class<?> overlayClass = Class.forName(
                    "com.muoniumplayer.core.screens.ncm.IslandSearchOverlay", false, loader);
                toggleSearchHandle = MethodHandles.publicLookup()
                    .findStatic(overlayClass, "toggle", MethodType.methodType(void.class));
                present = true;
            } catch (ClassNotFoundException ignored) {
                present = false;
            } catch (ReflectiveOperationException | LinkageError failure) {
                ErbiumLog.debug("MuoniumPlayer compatibility unavailable", failure);
                toggleSearchHandle = null;
                present = false;
            }
            resolved = true;
            return present;
        }
    }

    public static boolean toggleSearch() {
        if (!available()) return false;
        try {
            toggleSearchHandle.invoke();
            return true;
        } catch (Throwable failure) {
            ErbiumLog.warn("Could not toggle MuoniumPlayer quick search", failure);
            return false;
        }
    }

    public static Shortcut effectiveNativeShortcut(KeyMapping mapping, Shortcut nativeShortcut, boolean isDefault) {
        if (!isQuickSearch(mapping) || nativeShortcut == null || !nativeShortcut.modifiers().isEmpty()) {
            return nativeShortcut;
        }
        if (isDefault || mapping.isDefault()) {
            return new Shortcut(nativeShortcut.keys(), Set.of(Shortcut.Modifier.CTRL));
        }
        return nativeShortcut;
    }

    public static void patchDispatch() {
        if (dispatchPatched) return;
        synchronized (MuoniumCompat.class) {
            if (dispatchPatched) return;
            try {
                ClassLoader loader = MuoniumCompat.class.getClassLoader();
                Class<?> dispatchClass;
                try {
                    dispatchClass = Class.forName(
                        "com.muoniumplayer.core.input.MusicKeybindDispatch", false, loader);
                } catch (ClassNotFoundException ignored) {
                    dispatchPresent = false;
                    dispatchChecked = true;
                    dispatchPatched = true;
                    return;
                }
                dispatchPresent = true;
                dispatchChecked = true;

                if (!helpersResolved) {
                    resolveDispatchHelpers(loader, dispatchClass);
                    helpersResolved = true;
                }

                Field lockField = dispatchClass.getDeclaredField("LOCK");
                lockField.setAccessible(true);
                Object lock = lockField.get(null);

                Field bindingsField = dispatchClass.getDeclaredField("BINDINGS");
                bindingsField.setAccessible(true);

                Class<?> actionClass = Class.forName(
                    "com.muoniumplayer.core.input.MusicKeybindDispatch$Action", false, loader);
                Class<?> scopeClass = Class.forName(
                    "com.muoniumplayer.core.input.MusicKeybindDispatch$Scope", false, loader);
                Method register = dispatchClass.getMethod(
                    "register", actionClass, Supplier.class, BooleanSupplier.class, scopeClass);

                synchronized (lock) {
                    @SuppressWarnings("unchecked")
                    List<Object> bindings = (List<Object>) bindingsField.get(null);
                    if (bindings == null || bindings.isEmpty()) return;

                    Class<?> bindingClass = bindings.get(0).getClass();
                    Field actionField = bindingClass.getDeclaredField("action");
                    Field keyNameField = bindingClass.getDeclaredField("keyName");
                    Field defaultBindingField = bindingClass.getDeclaredField("defaultBinding");
                    Field scopeField = bindingClass.getDeclaredField("scope");
                    actionField.setAccessible(true);
                    keyNameField.setAccessible(true);
                    defaultBindingField.setAccessible(true);
                    scopeField.setAccessible(true);

                    List<Object> snapshot = new ArrayList<>(bindings);
                    bindings.clear();
                    for (Object entry : snapshot) {
                        Object action = actionField.get(entry);
                        String actionName = action instanceof Enum<?> actionEnum ? actionEnum.name() : null;
                        if ("QUICK_SEARCH".equals(actionName)) {
                            continue;
                        }
                        @SuppressWarnings("unchecked")
                        Supplier<String> keyName = (Supplier<String>) keyNameField.get(entry);
                        BooleanSupplier defaultBinding = (BooleanSupplier) defaultBindingField.get(entry);
                        Object scope = scopeField.get(entry);
                        String mappingName = actionName != null ? ACTION_TO_KEY.get(actionName) : null;
                        Supplier<String> guarded = keyName instanceof GuardedKeySupplier
                            ? keyName
                            : new GuardedKeySupplier(mappingName, keyName);
                        register.invoke(null, action, guarded, defaultBinding, scope);
                    }
                    dispatchPatched = true;
                }
            } catch (ReflectiveOperationException | LinkageError | RuntimeException failure) {
                ErbiumLog.debug("Could not patch MuoniumPlayer keybind dispatch", failure);
                dispatchChecked = true;
                dispatchPatched = true;
            }
        }
    }

    private static void resolveDispatchHelpers(ClassLoader loader, Class<?> dispatchClass) {
        MethodHandles.Lookup publicLookup = MethodHandles.publicLookup();
        try {
            suppressesHotkeysHandle = publicLookup.findStatic(
                dispatchClass, "suppressesHotkeys", MethodType.methodType(boolean.class, Object.class));
        } catch (ReflectiveOperationException | LinkageError failure) {
            ErbiumLog.debug("MuoniumPlayer suppressesHotkeys unavailable", failure);
        }
        try {
            isPlayerUiHandle = publicLookup.findStatic(
                dispatchClass, "isPlayerUi", MethodType.methodType(boolean.class, Object.class));
        } catch (ReflectiveOperationException | LinkageError failure) {
            ErbiumLog.debug("MuoniumPlayer isPlayerUi unavailable", failure);
        }
        try {
            Method enqueue = dispatchClass.getDeclaredMethod("enqueue", Runnable.class);
            enqueue.setAccessible(true);
            enqueueHandle = MethodHandles.lookup().unreflect(enqueue);
        } catch (ReflectiveOperationException | LinkageError failure) {
            ErbiumLog.debug("MuoniumPlayer enqueue unavailable", failure);
        }
        try {
            Class<?> focusClass = Class.forName("com.muoniumplayer.core.input.TextInputFocus", false, loader);
            textInputActiveHandle = publicLookup.findStatic(
                focusClass, "isActive", MethodType.methodType(boolean.class));
        } catch (ReflectiveOperationException | LinkageError failure) {
            ErbiumLog.debug("MuoniumPlayer TextInputFocus unavailable", failure);
        }
        try {
            Class<?> actionsClass = Class.forName("com.muoniumplayer.core.input.MusicKeyActions", false, loader);
            MethodType voidType = MethodType.methodType(void.class);
            registerActionHandle(publicLookup, actionsClass, OPEN_MUSIC_KEY, "openPlayer", voidType);
            registerActionHandle(publicLookup, actionsClass, PREVIOUS_TRACK_KEY, "previousTrack", voidType);
            registerActionHandle(publicLookup, actionsClass, NEXT_TRACK_KEY, "nextTrack", voidType);
            registerActionHandle(publicLookup, actionsClass, VOLUME_UP_KEY, "volumeUp", voidType);
            registerActionHandle(publicLookup, actionsClass, VOLUME_DOWN_KEY, "volumeDown", voidType);
            registerActionHandle(publicLookup, actionsClass, TOGGLE_PAUSE_KEY, "togglePause", voidType);
            registerActionHandle(publicLookup, actionsClass, AMBIENT_NOW_KEY, "ambientNow", voidType);
            registerActionHandle(publicLookup, actionsClass, SPEAKER_PLACE_KEY, "speakerPlace", voidType);
        } catch (ReflectiveOperationException | LinkageError failure) {
            ErbiumLog.debug("MuoniumPlayer MusicKeyActions unavailable", failure);
        }
    }

    private static void registerActionHandle(MethodHandles.Lookup lookup, Class<?> owner,
                                             String key, String methodName, MethodType type) {
        try {
            ACTION_HANDLES.put(key, lookup.findStatic(owner, methodName, type));
        } catch (ReflectiveOperationException | LinkageError failure) {
            ErbiumLog.debug("MuoniumPlayer action " + methodName + " unavailable", failure);
        }
    }

    public static boolean canTrigger(KeyMapping mapping, Minecraft minecraft, Screen active) {
        if (mapping == null || minecraft == null) return false;
        ClientErbium client = ClientErbium.existing();
        if (client != null && client.isErbiumScreenOpen()) return false;
        if (active != null && active.getFocused() instanceof EditBox box && box.canConsumeInput()) return false;
        if (isTextInputActive() || suppressesHotkeys(active)) return false;
        boolean inWorld = minecraft.player != null && minecraft.level != null;
        return switch (mapping.getName()) {
            case QUICK_SEARCH_KEY -> inWorld && active == null;
            case AMBIENT_NOW_KEY, SPEAKER_PLACE_KEY -> inWorld;
            case OPEN_MUSIC_KEY -> !isPlayerUi(active);
            case PREVIOUS_TRACK_KEY, NEXT_TRACK_KEY ->
                active == null || !active.getClass().getName().equals("com.muoniumplayer.core.screens.hud.GuiPresetSettings");
            case VOLUME_UP_KEY, VOLUME_DOWN_KEY, TOGGLE_PAUSE_KEY -> true;
            default -> false;
        };
    }

    public static boolean trigger(KeyMapping mapping) {
        if (mapping == null) return false;
        String name = mapping.getName();
        if (QUICK_SEARCH_KEY.equals(name)) {
            if (enqueueHandle != null) {
                return enqueue(() -> toggleSearch(), name);
            }
            // Older versions lack enqueue. Wait for charTyped from the opening key to finish.
            pendingSearch = mapping;
            return true;
        }
        MethodHandle handle = ACTION_HANDLES.get(name);
        if (handle == null) return false;
        if (OPEN_MUSIC_KEY.equals(name) && enqueueHandle != null) {
            return enqueue(() -> invokeAction(handle, name), name);
        }
        return invokeAction(handle, name);
    }

    public static void flushPendingSearch(Minecraft minecraft, Screen active) {
        KeyMapping mapping = pendingSearch;
        if (mapping == null) return;
        pendingSearch = null;
        if (minecraft.isWindowActive() && canTrigger(mapping, minecraft, active)) toggleSearch();
    }

    private static boolean enqueue(Runnable action, String keyName) {
        try {
            enqueueHandle.invokeExact(action);
            return true;
        } catch (Throwable failure) {
            ErbiumLog.warn("Could not enqueue MuoniumPlayer shortcut " + keyName, failure);
            return false;
        }
    }

    private static boolean invokeAction(MethodHandle handle, String keyName) {
        try {
            handle.invokeExact();
            return true;
        } catch (Throwable failure) {
            ErbiumLog.warn("Could not trigger MuoniumPlayer shortcut " + keyName, failure);
            return false;
        }
    }

    private static boolean isTextInputActive() {
        if (textInputActiveHandle == null) return false;
        try {
            return (boolean) textInputActiveHandle.invokeExact();
        } catch (Throwable failure) {
            return false;
        }
    }

    private static boolean suppressesHotkeys(Screen screen) {
        if (suppressesHotkeysHandle == null) return false;
        try {
            return (boolean) suppressesHotkeysHandle.invokeExact((Object) screen);
        } catch (Throwable failure) {
            return false;
        }
    }

    private static boolean isPlayerUi(Screen screen) {
        if (isPlayerUiHandle == null) return false;
        try {
            return (boolean) isPlayerUiHandle.invokeExact((Object) screen);
        } catch (Throwable failure) {
            return false;
        }
    }

    private static final class GuardedKeySupplier implements Supplier<String> {
        private final String mappingName;
        private final Supplier<String> delegate;

        private GuardedKeySupplier(String mappingName, Supplier<String> delegate) {
            this.mappingName = mappingName;
            this.delegate = delegate;
        }

        @Override
        public String get() {
            ClientErbium client = ClientErbium.existing();
            if (client != null) {
                if (client.isErbiumScreenOpen()) return "";
                if (mappingName != null) {
                    KeyMapping mapping = KeyMappingMixin.erbium$all().get(mappingName);
                    if (mapping != null && client.isCustomVanilla(mapping)) return "";
                }
            }
            return delegate != null ? delegate.get() : "";
        }
    }
}
