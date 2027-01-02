// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.client;

import io.github.zct_studio.erbium.api.KeyContext;
import io.github.zct_studio.erbium.compats.create.CreateCompat;
import io.github.zct_studio.erbium.compats.emi.EmiKeys;
import io.github.zct_studio.erbium.compats.ponder.PonderCompat;
import io.github.zct_studio.erbium.compats.muonium.MuoniumCompat;
import io.github.zct_studio.erbium.compats.oneconfig.OneConfigCompat;
import io.github.zct_studio.erbium.compats.jei.JeiKeys;
import io.github.zct_studio.erbium.compats.kuma.KumaKeys;
import io.github.zct_studio.erbium.compats.kuma.KumaWheel;
import io.github.zct_studio.erbium.compats.malilib.MaLiLibKeys;
import io.github.zct_studio.erbium.compats.malilib.MaLiLibWheel;
import io.github.zct_studio.erbium.compats.modernui.ModernUiCompat;
import io.github.zct_studio.erbium.compats.rei.ReiKeys;
import io.github.zct_studio.erbium.compats.amecs.AmecsKeys;
import io.github.zct_studio.erbium.compats.ipn.IpnKeys;
import io.github.zct_studio.erbium.api.Shortcut;
import io.github.zct_studio.erbium.api.Shortcut.Modifier;
import io.github.zct_studio.erbium.api.CBindingHandle;
import io.github.zct_studio.erbium.api.Erbium;
import io.github.zct_studio.erbium.client.ClientConfig.BindingKind;
import io.github.zct_studio.erbium.client.themes.ErbiumTheme;
import io.github.zct_studio.erbium.client.themes.ErbiumThemes;
import io.github.zct_studio.erbium.core.Action;
import io.github.zct_studio.erbium.core.BindingConflict;
import io.github.zct_studio.erbium.core.ExternalBindings;
import io.github.zct_studio.erbium.core.InputDispatcher;
import io.github.zct_studio.erbium.core.InputDispatcher.Gesture;
import io.github.zct_studio.erbium.mixin.KeyMappingMixin;
import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
//? if mc >= 26
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? else
//?~ import net.minecraft.client.gui.GuiGraphics;
//? end
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
//? if mc >= 1.21
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
//? else
//?~ import net.minecraft.client.gui.screens.controls.KeyBindsScreen;
//? end
//? if mc >= 1.21.9
import net.minecraft.client.input.InputWithModifiers;
//? end
import net.minecraft.network.chat.Component;
import io.github.zct_studio.erbium.core.ErbiumLog;
import io.github.zct_studio.erbium.MinecraftLog;

public final class ClientErbium {
    static final String SCREEN_VANILLA_CONTROLS = "erbium:vanilla_controls";
    static final String SCREEN_FOCUS_SEARCH = "erbium:focus_search";
    static final String SCREEN_UNFOCUS_SEARCH = "erbium:unfocus_search";
    static final String SCREEN_PREV_CATEGORY = "erbium:prev_category";
    static final String SCREEN_NEXT_CATEGORY = "erbium:next_category";
    static final String SCREEN_SCROLL_TOP = "erbium:scroll_top";
    static final String SCREEN_JUMP_CONFLICT = "erbium:jump_conflict";
    private static final KeyContext ERBIUM_SCREEN_CONTEXT = KeyContext.of("gui:erbium/general");
    private static final KeyContext PROFILE_SHORTCUT_CONTEXT = KeyContext.of("IN_GAME", "gui:erbium/general");
    private static final Map<String, Shortcut> SCREEN_DEFAULTS = Map.of(
        SCREEN_VANILLA_CONTROLS, Shortcut.parse("SHIFT+P"),
        SCREEN_FOCUS_SEARCH, Shortcut.parse("key.keyboard.left.control+F"),
        SCREEN_UNFOCUS_SEARCH, Shortcut.parse("key.keyboard.left.control+X"),
        SCREEN_PREV_CATEGORY, Shortcut.parse("key.keyboard.left.control+key.keyboard.page.up"),
        SCREEN_NEXT_CATEGORY, Shortcut.parse("key.keyboard.left.control+key.keyboard.page.down"),
        SCREEN_SCROLL_TOP, Shortcut.parse("key.keyboard.left.control+key.keyboard.equal"),
        SCREEN_JUMP_CONFLICT, Shortcut.parse("key.keyboard.left.alt")
    );
    private static final boolean WINDOWS = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("win");
    private static final java.lang.invoke.MethodHandle WIN_ASYNC_KEY_STATE = findWinAsyncKeyState();
    private static final Object[] VK_LSHIFT = { 0xA0 }, VK_RSHIFT = { 0xA1 },
        VK_LCONTROL = { 0xA2 }, VK_RCONTROL = { 0xA3 }, VK_LMENU = { 0xA4 }, VK_RMENU = { 0xA5 };

    private static java.lang.invoke.MethodHandle findWinAsyncKeyState() {
        if (!WINDOWS) return null;
        try {
            Class<?> fnClass = Class.forName("com.sun.jna.Function");
            Object fn = fnClass.getMethod("getFunction", String.class, String.class).invoke(null, "user32", "GetAsyncKeyState");
            return java.lang.invoke.MethodHandles.publicLookup()
                .unreflect(fnClass.getMethod("invokeInt", Object[].class)).bindTo(fn);
        } catch (Throwable unavailable) {
            return null;
        }
    }

    private static boolean isWinModifierDown(String key) {
        if (WIN_ASYNC_KEY_STATE == null) return false;
        Object[] vk = switch (key) {
            case "key.keyboard.left.shift" -> VK_LSHIFT;
            case "key.keyboard.right.shift" -> VK_RSHIFT;
            case "key.keyboard.left.control" -> VK_LCONTROL;
            case "key.keyboard.right.control" -> VK_RCONTROL;
            case "key.keyboard.left.alt" -> VK_LMENU;
            case "key.keyboard.right.alt" -> VK_RMENU;
            default -> null;
        };
        if (vk == null) return false;
        try {
            return (((int) WIN_ASYNC_KEY_STATE.invokeExact(vk)) & 0x8000) != 0;
        } catch (Throwable failure) {
            return false;
        }
    }

    public static String normalizeKey(String key) {
        if (!WINDOWS || !key.startsWith("scancode.")) return key;
        return switch (key) {
            case "scancode.42" -> "key.keyboard.left.shift";
            case "scancode.54", "scancode.310" -> "key.keyboard.right.shift";
            case "scancode.29" -> "key.keyboard.left.control";
            case "scancode.285" -> "key.keyboard.right.control";
            case "scancode.56" -> "key.keyboard.left.alt";
            case "scancode.312" -> "key.keyboard.right.alt";
            case "scancode.118" -> "key.keyboard.f24";
            default -> key;
        };
    }

    //? if mc >= 26
    private static final java.lang.invoke.MethodHandle KEY_DOWN_INT = findKeyDown(int.class);
    private static final java.lang.invoke.MethodHandle KEY_DOWN_WINDOW = findKeyDown(com.mojang.blaze3d.platform.Window.class, int.class);

    private static java.lang.invoke.MethodHandle findKeyDown(Class<?>... params) {
        try {
            return java.lang.invoke.MethodHandles.publicLookup().unreflect(InputConstants.class.getMethod("isKeyDown", params));
        } catch (ReflectiveOperationException absent) {
            return null;
        }
    }
    //? end

    boolean isKeyPhysicallyDown(String key) {
        if (!key.startsWith("key.keyboard.")) return true;
        int code = InputConstants.getKey(key).getValue();
        if (code < 0) return false;
        boolean down;
        //? if mc >= 26
        try {
            if (KEY_DOWN_INT != null) down = (boolean) KEY_DOWN_INT.invoke(code);
            else if (KEY_DOWN_WINDOW != null) down = (boolean) KEY_DOWN_WINDOW.invoke(minecraft.getWindow(), code);
            else down = true;
        } catch (Throwable failure) {
            down = true;
        }
        //? elif mc >= 1.21.9
//?~         down = InputConstants.isKeyDown(minecraft.getWindow(), code);
        //? else
//?~         down = InputConstants.isKeyDown(minecraft.getWindow().getWindow(), code);
        //? end
        return down || isWinModifierDown(key);
    }

    private static volatile ClientErbium instance;

    static record Row(String ref, String name, String category, Shortcut shortcut, Shortcut defaults,
                      ClientConfig.UserBinding user, KeyMapping vanilla, Gesture gesture, Gesture defaultGesture,
                      MaLiLibKeys.Entry malilib, ReiKeys.Entry rei, KumaKeys.VirtualEntry kuma, KeyContext remoteContext) {
        Row(String ref, String name, String category, Shortcut shortcut, Shortcut defaults,
            ClientConfig.UserBinding user, KeyMapping vanilla, Gesture gesture, Gesture defaultGesture) {
            this(ref, name, category, shortcut, defaults, user, vanilla, gesture, defaultGesture, null, null, null, null);
        }
        Row(String ref, String name, String category, Shortcut shortcut, Shortcut defaults,
            ClientConfig.UserBinding user, KeyMapping vanilla, Gesture gesture) {
            this(ref, name, category, shortcut, defaults, user, vanilla, gesture, Gesture.SINGLE, null, null, null, null);
        }
        boolean isMalilib() { return malilib != null; }
        boolean isRei() { return rei != null; }
        boolean isExternalLibrary() { return malilib != null || rei != null || ref.startsWith("ipn:") || ref.startsWith("emi:"); }
        boolean isReadOnly() { return ref.equals(SCREEN_VANILLA_CONTROLS); }
        boolean hasFixedTrigger() {
            return ref.startsWith(PROFILE_SHORTCUT_PREFIX)
                || isProfileWheel(ref)
                || ref.startsWith("erbium:")
                || ref.startsWith("ipn:")
                || ref.startsWith("emi:")
                || ref.startsWith("minecraft:key.debug.");
        }
        String externalProvider() {
            if (malilib != null) return MaLiLibKeys.providerName();
            if (rei != null) return "REI";
            if (ref.startsWith("ipn:")) return "libIPN";
            if (ref.startsWith("emi:")) return EmiKeys.providerName();
            if (isProfileShortcut(ref) || isProfileWheel(ref) || ref.equals("manager") || ref.startsWith("erbium:")) return "Erbium";
            return null;
        }
        boolean differsFromDefaults(boolean strictOrder) {
            if (isReadOnly()) return false;
            if (malilib != null) return malilib.modified() || gesture.isWheel();
            if (rei != null) return rei.modified();
            if (kuma != null) return kuma.modified();
            return !BindingConflict.sameShortcut(shortcut, defaults, strictOrder) || gesture != defaultGesture;
        }
    }

    private final Minecraft minecraft;
    private final ClientConfig config;
    private final ErbiumUserData userData = new ErbiumUserData();
    private boolean seasonalAchievementsChecked;
    final ThirdPartyProfiles thirdParty;
    static final String ERBIUM_CATEGORY_KEY = "erbium.category.erbium";
    static final String PROFILE_SHORTCUT_CATEGORY_KEY = "erbium.category.profiles";
    static String erbiumCategory() { return Translations.label("category.erbium").getString(); }
    static String profileCategory() { return Translations.label("category.profiles").getString(); }
    private static final String PROFILE_SHORTCUT_OWNER = "erbium-profiles";
    private static final String PROFILE_SHORTCUT_PREFIX = "external:" + PROFILE_SHORTCUT_OWNER + ":switch/";
    static final String PROFILE_WHEEL_REF = "external:" + PROFILE_SHORTCUT_OWNER + ":wheel";
    private record ProfileShortcut(ProfileLibrary.Card card, CBindingHandle handle) {}

    final ProfileLibrary profiles;
    private final Map<String, ProfileShortcut> profileShortcuts = new LinkedHashMap<>();
    private String previousActiveProfile;
    private final ClientRemoteBindings remote;
    private final KeyContexts keyContexts;
    private final ErbiumIcons icons;
    private final WheelOverlay wheelOverlay = new WheelOverlay();
    private final MaLiLibWheel maLiLibWheel = new MaLiLibWheel();
    private final KumaWheel kumaWheel = new KumaWheel();
    private boolean kumaWheelDirty = true;
    private final Set<String> wheelConsumedButtons = new java.util.HashSet<>();
    private Runnable pendingWheelRelease;
    private final ExternalBindings external;
    private final InputDispatcher dispatcher = new InputDispatcher();
    private final InputDispatcher.LatestPress profilePresses = dispatcher.latestPress(profileShortcuts::containsKey);
    private final InputDispatcher managerDispatcher = new InputDispatcher();
    private Set<String> redirectedDebugKeys;
    private final Map<KeyMapping, Integer> redirectedMappings = new HashMap<>();
    private final Set<String> physicalKeys = new java.util.LinkedHashSet<>();
    private final Set<String> consumedKeys = new HashSet<>();
    private Screen vanillaFallback;
    private boolean pendingEscape;
    private KeyMapping dispatchingGlobal;
    private final io.github.zct_studio.erbium.core.SyntheticInputState<KeyMapping, InputConstants.Key> syntheticInput =
        new io.github.zct_studio.erbium.core.SyntheticInputState<>();
    private final io.github.zct_studio.erbium.core.SyntheticInputState.Dispatcher<KeyMapping, InputConstants.Key> syntheticDispatcher =
        new io.github.zct_studio.erbium.core.SyntheticInputState.Dispatcher<>() {
            @Override public boolean isBridgeAvailable() { return SyntheticInputBridge.isAvailable(); }
            @Override public boolean isKumaAvailable() { return KumaKeys.canDispatchWorldInput(); }
            @Override public boolean isFmlBus() { return SyntheticInputBridge.isFmlBus(); }
            @Override public boolean isInWorld() { return currentScreen() == null; }
            @Override public io.github.zct_studio.erbium.core.SyntheticInputState.KumaDispatch dispatchKumaPress(KeyMapping target) {
                return KumaKeys.dispatchWorldInput(target);
            }
            @Override public boolean dispatchBridge(InputConstants.Key eventKey, boolean press) {
                return dispatchSyntheticEvent(eventKey, press ? InputConstants.PRESS : InputConstants.RELEASE);
            }
        };
    private record PendingSynthetic(KeyMapping mapping, boolean press) {}
    private List<PendingSynthetic> pendingSyntheticEvents;
    private long bindingResetCount;

    private ClientErbium(Minecraft minecraft) {
        MinecraftLog.install();
        this.minecraft = minecraft;
        remote = new ClientRemoteBindings(minecraft, this);
        external = new ExternalBindings(() -> minecraft.player == null ? null : minecraft.player.getUUID());
        keyContexts = new KeyContexts(minecraft);
        icons = new ErbiumIcons(minecraft);
        config = new ClientConfig(minecraft.gameDirectory.toPath());
        ErbiumTheme.setEffectResolver(this::themeEffectEnabled);
        io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.setConfig(config.seasonsConfig());
        AmecsKeys.registerMatcher();
        dispatcher.setWheelListener(new InputDispatcher.WheelListener() {
            @Override public void open(Shortcut shortcut, List<InputDispatcher.Binding> bindings) {
                if (currentScreen() != null || minecraft.player == null) return;
                Map<String, Row> rowByRef = new HashMap<>();
                for (Row r : rows(true)) rowByRef.putIfAbsent(r.ref(), r);
                for (Row r : remoteRows()) rowByRef.putIfAbsent(r.ref(), r);
                List<WheelOverlay.Entry> items = new ArrayList<>(bindings.size());
                boolean onlyProfileWheel = !bindings.isEmpty() && bindings.stream().allMatch(b -> isProfileWheel(b.id()));
                for (InputDispatcher.Binding b : bindings) {
                    if (isProfileWheel(b.id())) {
                        String shortTarget = profileWheelShortTarget();
                        for (ProfileLibrary.Card card : wheelProfileCards()) {
                            String iconId = card.iconId() != null && !card.iconId().isBlank() ? card.iconId()
                                : card.isUser() ? ErbiumIcons.PLAYER_HEAD_ID
                                : card.isDefault() ? "erbium:profile/default" : "";
                            var switchBinding = new InputDispatcher.Binding(profileShortcutRef(card), shortcut, Gesture.SINGLE,
                                () -> switchProfileInGame(card), () -> {});
                            items.add(new WheelOverlay.Entry(profileShortcutRef(card), card.name(),
                                profileCategory(), iconId, card.id().equals(shortTarget), switchBinding));
                        }
                        continue;
                    }
                    Row r = rowByRef.get(b.id());
                    String customName = config.wheelName(b.id());
                    String iconId = config.wheelIcon(b.id());
                    String name = !customName.isEmpty() ? customName
                        : (iconId != null && !iconId.isEmpty() && config.wheelName(b.id()).isEmpty() ? (r != null ? r.name() : b.id()) : (r != null ? r.name() : b.id()));
                    String category = r != null ? r.category() : "";
                    items.add(new WheelOverlay.Entry(b.id(), name, category, iconId, b.gesture() == Gesture.WHEEL_DEFAULT, b));
                }
                if (!onlyProfileWheel) {
                    items.sort(java.util.Comparator.comparingInt(e -> config.wheelOrder(e.ref())));
                }
                wheelOverlay.open(items);
            }

            @Override public void commit(Shortcut shortcut) {
                WheelOverlay.Entry chosen = wheelOverlay.commit();
                if (chosen != null) {
                    if (pendingWheelRelease != null) {
                        Runnable prev = pendingWheelRelease;
                        pendingWheelRelease = null;
                        prev.run();
                    }
                    chosen.binding().press().run();
                    pendingWheelRelease = chosen.binding().release();
                }
            }

            @Override public void cancel() {
                wheelOverlay.cancel();
            }
        });
        thirdParty = new ThirdPartyProfiles(config);
        profiles = new ProfileLibrary(config, minecraft.gameDirectory.toPath(), minecraft.getUser().getName());
        reloadProfileShortcuts();
        scanProfileImports();
        applyTiming(config.liveValues().conflicts());
    }

    private static final java.util.concurrent.Executor PROFILE_IMPORTS = java.util.concurrent.Executors.newSingleThreadExecutor(task -> {
        var worker = new Thread(task, "Erbium profile imports");
        worker.setDaemon(true);
        return worker;
    });

    private boolean scanningProfiles;

    void scanProfileImports() {
        if (scanningProfiles) return;
        scanningProfiles = true;
        PROFILE_IMPORTS.execute(() -> {
            IOException failure = null;
            try {
                profiles.scanImports();
            } catch (IOException | RuntimeException error) {
                failure = new IOException("Could not scan profile imports", error);
            }
            IOException error = failure;
            minecraft.execute(() -> {
                scanningProfiles = false;
                profileImportFinished(error == null ? null : Component.translatable("erbium.save_failed", error.getCause().getMessage()));
                if (error != null) ErbiumLog.warn(error.getMessage(), error);
            });
        });
    }

    void importDroppedProfiles(List<java.nio.file.Path> paths) {
        List<java.nio.file.Path> dropped = List.copyOf(paths);
        PROFILE_IMPORTS.execute(() -> {
            Component message = null;
            for (var file : dropped) {
                if (!java.nio.file.Files.isRegularFile(file, java.nio.file.LinkOption.NOFOLLOW_LINKS)) continue;
                String name = file.getFileName().toString();
                if (!name.toLowerCase(java.util.Locale.ROOT).endsWith(".zip")) continue;
                try {
                    profiles.importZip(file);
                } catch (IOException | RuntimeException failure) {
                    if (message == null) message = Component.translatable("erbium.profiles.drop_failed", name, failure.getMessage());
                }
            }
            Component error = message;
            minecraft.execute(() -> profileImportFinished(error));
        });
    }

    private void profileImportFinished(Component error) {
        reloadProfileShortcuts();
        if (currentScreen() instanceof ErbiumScreen screen) screen.profileImportFinished(error);
    }

    public static ClientErbium existing() { return instance; }

    public static Screen openBindings(Screen parent) {
        return new ErbiumScreen(get(), parent, null);
    }

    public static synchronized ClientErbium get() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) throw new IllegalStateException("Register Erbium bindings after Minecraft client initialization");
        if (instance == null) instance = new ClientErbium(minecraft);
        return instance;
    }

    public static final class Api implements Erbium {
        @Override public boolean isAvailable() {
            try {
                return Minecraft.class.getClassLoader() != null;
            } catch (NoClassDefFoundError unavailable) {
                return false;
            }
        }

        @Override public void declareKeyContexts(Map<String, KeyContext> contexts) {
            KeyContexts.DECLARED.add(contexts);
        }

        @Override public Registration registerKey(String owner, String id, String name, String category, Shortcut shortcut, Trigger defaultTrigger) {
            return registerKey(getClient(), owner, id, name, category, shortcut, defaultTrigger);
        }

        private static Registration registerKey(ClientErbium client, String owner, String id, String name,
                                                String category, Shortcut shortcut, Trigger defaultTrigger) {
            return register(client, owner, id, name, category, shortcut, new Action.KeyState(),
                Gesture.valueOf(defaultTrigger.name()));
        }

        @Override public Registration registerCommand(String owner, String id, String name, String category,
                                                       Shortcut shortcut, String command) {
            return register(owner, id, name, category, shortcut,
                new Action.Command(command.startsWith("/") ? command.substring(1) : command), Gesture.SINGLE);
        }

        @Override public Registration registerRedirect(String owner, String id, String name, String category,
                                                        Shortcut shortcut, Trigger defaultTrigger, Shortcut target) {
            java.util.Objects.requireNonNull(target);
            macroTargets(target).forEach(ClientErbium::validateKey);
            return register(owner, id, name, category, shortcut, new Action.Macro(target),
                Gesture.valueOf(defaultTrigger.name()));
        }

        private Registration register(String owner, String id, String name, String category, Shortcut shortcut, Action action, Gesture defaultGesture) {
            return register(getClient(), owner, id, name, category, shortcut, action, defaultGesture);
        }

        private static Registration register(ClientErbium client, String owner, String id, String name,
                                             String category, Shortcut shortcut, Action action, Gesture defaultGesture) {
            if (shortcut != null) shortcut.keys().forEach(ClientErbium::validateBindingKey);
            return client.external.register(owner, id, name, category, shortcut, action, defaultGesture);
        }

        private static ClientErbium getClient() { return ClientErbium.get(); }
    }

    public ClientRemoteBindings remote() { return remote; }

    boolean hasLocalBinding(String key) { return external.contains(key); }

    Screen currentScreen() {
        return ClientGui.screen(minecraft);
    }

    public void screen(Screen screen) {
        ClientGui.setScreen(minecraft, screen);
    }

    //? if mc >= 1.21.9
    public static EnumSet<Modifier> modifiers(InputWithModifiers input) {
        EnumSet<Modifier> set = EnumSet.noneOf(Modifier.class);
        if (input.hasControlDown()) set.add(Modifier.CTRL);
        if (input.hasShiftDown()) set.add(Modifier.SHIFT);
        if (input.hasAltDown()) set.add(Modifier.ALT);
        var client = get();
        if (client.physicalKeys.contains("key.keyboard.left.win") || client.physicalKeys.contains("key.keyboard.right.win"))
            set.add(Modifier.SUPER);
        return set;
    }

    public boolean input(String key, int action, InputWithModifiers input) {
        return input(key, action, modifiers(input));
    }
    //? else
//?~     public static EnumSet<Modifier> modifiers(int modifiers) {
//?~         EnumSet<Modifier> set = EnumSet.noneOf(Modifier.class);
//?~         if ((modifiers & org.lwjgl.glfw.GLFW.GLFW_MOD_CONTROL) != 0) set.add(Modifier.CTRL);
//?~         if ((modifiers & org.lwjgl.glfw.GLFW.GLFW_MOD_SHIFT) != 0) set.add(Modifier.SHIFT);
//?~         if ((modifiers & org.lwjgl.glfw.GLFW.GLFW_MOD_ALT) != 0) set.add(Modifier.ALT);
//?~         var client = get();
//?~         if (client.physicalKeys.contains("key.keyboard.left.win") || client.physicalKeys.contains("key.keyboard.right.win"))
//?~             set.add(Modifier.SUPER);
//?~         return set;
//?~     }
//?~
//?~     public boolean input(String key, int action, int input) {
//?~         return input(key, action, modifiers(input));
//?~     }
    //? end
    public static final List<String> WHEEL_KEYS = List.of("key.mouse.scroll.up", "key.mouse.scroll.down",
        "key.mouse.scroll.left", "key.mouse.scroll.right");

    public boolean scrollInput(double horizontal, double vertical) {
        if (wheelOverlay.isOpen()) return wheelOverlay.onScroll(vertical);
        if (horizontal == 0 && vertical == 0) return false;
        String key = Math.abs(vertical) >= Math.abs(horizontal)
            ? WHEEL_KEYS.get(vertical > 0 ? 0 : 1) : WHEEL_KEYS.get(horizontal < 0 ? 2 : 3);
        if (currentScreen() instanceof ErbiumScreen menu
                && !menu.capturesWheel() && !menu.acceptsProfileShortcuts()) return false;
        boolean pressed = input(key, InputConstants.PRESS, currentModifiers());
        boolean released = input(key, InputConstants.RELEASE, currentModifiers());
        return pressed || released;
    }

    public boolean mouseInput(String key, int action, EnumSet<Modifier> input, double x, double y) {
        if (ErbiumToast.handleClick(minecraft, key, action, x, y)) return true;
        return input(key, action, input, x, y);
    }

    private boolean input(String key, int action, EnumSet<Modifier> input) {
        return input(key, action, input, 0, 0);
    }

    private boolean input(String key, int action, EnumSet<Modifier> input, double x, double y) {
        if (!minecraft.isWindowActive()) { reset(); return false; }
        Screen active = currentScreen();
        long now = InputDispatcher.now();
        if (action == InputConstants.RELEASE) {
            physicalKeys.remove(key);
            syncDebugModifier(input);
            boolean consumed = consumedKeys.remove(key);
            managerDispatcher.release(key, physicalKeys, input, now);
            dispatcher.release(key, physicalKeys, input, now);
            if (active instanceof ErbiumScreen menu && menu.captureInput(key, action)) return true;
            if (key.equals(Shortcut.ESCAPE) && pendingEscape) {
                pendingEscape = false;
                if (active == null && minecraft.player != null) minecraft.pauseGame(false);
                return true;
            }
            return consumed;
        }

        if (action != InputConstants.PRESS) return consumedKeys.contains(key)
            || active instanceof ErbiumScreen menu && menu.isCapturing();
        physicalKeys.add(key);
        if (active instanceof ErbiumScreen menu && menu.captureInput(key, action)) {
            consumedKeys.add(key);
            return true;
        }
        boolean gameplay = active == null && minecraft.player != null;
        if (!(active instanceof ErbiumScreen) && ErbiumAchievements.isF24Key(key)
                && !hasAchievement(ErbiumAchievements.LEGENDARY_F24.id())
                && hasAnyBoundKey(ErbiumAchievements.F24_KEY)) {
            unlockAchievement(ErbiumAchievements.LEGENDARY_F24);
        }
        EnumSet<Modifier> held = input;
        syncDebugModifier(held);
        Shortcut manager = config.liveValues().manager();
        boolean strictOrder = config.liveValues().conflicts().triggers().strictOrder();
        Shortcut debugMod = gameplay ? activeDebugChordModifier(key, held, strictOrder) : null;
        if (!(active instanceof ErbiumScreen) && manager != null
                && (debugMod == null || shortcutCovers(manager, debugMod))
                && InputDispatcher.matchesShortcut(manager, key, physicalKeys, held, strictOrder)) {
            pendingEscape = false;
            consumedKeys.add(key);
            var binding = new InputDispatcher.Binding("manager", manager, liveGesture("manager"), () -> {
                ErbiumAchievements.checkShortcutTriggered(this, manager);
                Screen parent = currentScreen();
                resetBindings();
                screen(new ErbiumScreen(this, parent, null));
            }, () -> {});
            managerDispatcher.press(key, physicalKeys, held, null, () -> {}, List.of(binding), now);
            return true;
        }
        if (active instanceof ErbiumScreen menu) {
            if ("key.mouse.right".equals(key) && menu.rightClickAtCursor(x, y, input.contains(Modifier.SHIFT))) {
                consumedKeys.add(key);
                return true;
            }
            if (!menu.acceptsProfileShortcuts()) return false;
            var candidates = customCandidates(key).stream()
                .filter(binding -> isProfileShortcut(binding.id()))
                .filter(binding -> !binding.shortcut().keys().equals(List.of("key.mouse.left"))
                    || !binding.shortcut().modifiers().isEmpty())
                .toList();
            if (candidates.isEmpty() || !dispatcher.press(key, physicalKeys, held, null, () -> {}, candidates, now))
                return false;
            consumedKeys.add(key);
            return true;
        }
        List<InputDispatcher.Binding> bindings = bindings(key, held, gameplay, active);
        if (debugMod != null && !bindings.isEmpty()) {
            bindings = bindings.stream()
                .filter(binding -> shortcutCovers(binding.shortcut(), debugMod))
                .toList();
        }
        if (!bindings.isEmpty()) {
            long resetCount = bindingResetCount;
            List<PendingSynthetic> previousPending = pendingSyntheticEvents;
            List<PendingSynthetic> collected = new ArrayList<>(4);
            pendingSyntheticEvents = collected;
            boolean handled;
            try {
                handled = dispatcher.press(key, physicalKeys, held, null, () -> {}, bindings, now);
            } finally {
                pendingSyntheticEvents = previousPending;
            }
            if (handled) {
                if (shouldConsumeKeyPress(gameplay, key, held, bindings)) {
                    consumedKeys.add(key);
                    if (physicalKeys.contains(Shortcut.ESCAPE)) pendingEscape = false;
                    flushPendingSynthetic(collected, null, resetCount);
                    return true;
                }
                flushPendingSynthetic(collected, key, resetCount);
                return false;
            }
            flushPendingSynthetic(collected, key, resetCount);
        }
        if (gameplay && key.equals(Shortcut.ESCAPE) && hasEscapeChord()) {
            pendingEscape = true;
            consumedKeys.add(key);
            return true;
        }
        return false;
    }

    public boolean isErbiumScreenOpen() {
        return currentScreen() instanceof ErbiumScreen;
    }

    private boolean shouldConsumeKeyPress(boolean gameplay, String key, Set<Modifier> held, List<InputDispatcher.Binding> bindings) {
        if (dispatcher.hasWaitingBinding(key, physicalKeys, held) || !gameplay || key.equals(Shortcut.ESCAPE) || WHEEL_KEYS.contains(key)) return true;
        boolean strictOrder = config.liveValues().conflicts().triggers().strictOrder();
        for (var binding : bindings) {
            if (!InputDispatcher.matchesShortcut(binding.shortcut(), key, physicalKeys, held, strictOrder)) continue;
            if (!binding.id().startsWith("minecraft:")) return true;
            if (binding.gesture() != Gesture.SINGLE) return true;
            var bindingId = binding.id().substring("minecraft:".length());
            boolean pollsPhysicalInput = CreateCompat.pollsPhysicalInput(bindingId);
            if (!pollsPhysicalInput && (binding.shortcut().size() != 1 || !binding.shortcut().modifiers().isEmpty())) return true;
            KeyMapping mapping = KeyMappingMixin.erbium$all().get(bindingId);
            if (ModernUiCompat.isOpenCenter(mapping) && ModernUiCompat.available()) return true;
            if (MuoniumCompat.isManagedByErbium(mapping, isCustomVanilla(mapping))) return true;
            // An event-driven mod can match both the synthetic event and the physical override.
            if (!pollsPhysicalInput && binding.shortcut().size() == 1 && binding.shortcut().modifiers().isEmpty()
                    && hasVanillaOverride(mapping) && !isVanillaMinecraftMapping(mapping)
                    && SyntheticInputBridge.supports(resolveSyntheticEventKey(mapping))) return true;
        }
        return false;
    }

    private boolean hasEscapeChord() {
        Shortcut manager = config.liveValues().manager();
        if (manager != null && manager.keys().contains(Shortcut.ESCAPE)) return true;
        refreshInputIndex();
        if (inputIndex.containsKey(Shortcut.ESCAPE)) return true;
        for (KeyMapping mapping : dynamicInputs) {
            Shortcut current = KumaKeys.shortcut(mapping, false);
            if (current != null && current.keys().contains(Shortcut.ESCAPE)) return true;
        }
        for (var user : config.liveValues().users()) {
            if (user.shortcut() != null && user.shortcut().keys().contains(Shortcut.ESCAPE)) return true;
        }
        Shortcut profileWheelSc = config.profileShortcut(PROFILE_WHEEL_REF);
        if (profileWheelSc != null && profileWheelSc.keys().contains(Shortcut.ESCAPE)) return true;
        for (var binding : external.entries()) {
            Shortcut current = liveShortcut("external:" + binding.id(), binding.defaultShortcut());
            if (current != null && current.keys().contains(Shortcut.ESCAPE)) return true;
        }
        if (remote.active()) {
            for (var definition : remote.definitions()) {
                if (!remote.selected(definition.key())) continue;
                Shortcut current = remote.shortcut(definition);
                if (current != null && current.keys().contains(Shortcut.ESCAPE)) return true;
            }
        }
        return false;
    }

    private record VanillaInput(KeyMapping mapping, String ref, Shortcut shortcut, Gesture trigger, boolean custom) {}

    private static final List<String> MODIFIER_KEYS = List.of(
        "key.keyboard.left.control", "key.keyboard.right.control", "key.keyboard.left.alt", "key.keyboard.right.alt",
        "key.keyboard.left.shift", "key.keyboard.right.shift", "key.keyboard.left.win", "key.keyboard.right.win",
        "key.keyboard.left.super", "key.keyboard.right.super");
    private final Map<String, List<VanillaInput>> inputIndex = new HashMap<>();
    private final List<KeyMapping> dynamicInputs = new ArrayList<>();
    private volatile boolean inputIndexDirty = true;
    private int indexedMappings;

    public void invalidateInputIndex() {
        inputIndexDirty = true;
        kumaWheelDirty = true;
    }

    private void refreshInputIndex() {
        var all = KeyMappingMixin.erbium$all();
        if (!inputIndexDirty && indexedMappings == all.size()) return;
        inputIndexDirty = false;
        indexedMappings = all.size();
        inputIndex.clear();
        dynamicInputs.clear();
        for (KeyMapping mapping : java.util.stream.Stream.concat(all.values().stream(),
                java.util.Arrays.stream(minecraft.options.keyMappings).filter(oneConfig::dispatches)).distinct()
                .sorted(java.util.Comparator.comparing(KeyMapping::getName)).toList()) {
            String ref = "minecraft:" + mapping.getName();
            if (nativeOnly(mapping)) continue;
            Gesture trigger = liveGesture(ref);
            if (trigger.isWheel() && !supportsVanillaWheel(mapping)) trigger = Gesture.SINGLE;
            if ((oneConfig.manages(mapping) && !oneConfig.dispatches(mapping)) || isDirectVanillaKey(mapping, trigger)) continue;
            if (KumaKeys.isManaged(mapping)) {
                dynamicInputs.add(mapping);
                continue;
            }
            Shortcut nativeBinding = MuoniumCompat.effectiveNativeShortcut(mapping,
                ModernUiCompat.effectiveNativeShortcut(mapping, mappingShortcut(mapping, false)), false);
            Shortcut current = oneConfig.dispatches(mapping) ? oneConfig.shortcut(mapping) : liveShortcut(ref, nativeBinding);
            if (current != null) {
                trigger = effectiveVanillaGesture(mapping, trigger, current);
                boolean custom = isCustomVanilla(mapping)
                    || (ModernUiCompat.isOpenCenter(mapping) && ModernUiCompat.available())
                    || (MuoniumCompat.isQuickSearch(mapping) && MuoniumCompat.available());
                var binding = new VanillaInput(mapping, ref, current, trigger, custom);
                Set<String> keys = new HashSet<>(current.keys());
                if (!current.modifiers().isEmpty()) {
                    var held = Set.copyOf(current.keys());
                    for (String modifier : MODIFIER_KEYS) {
                        if (current.matches(modifier, held, current.modifiers())) keys.add(modifier);
                    }
                }
                for (String key : keys) inputIndex.computeIfAbsent(key, ignored -> new ArrayList<>()).add(binding);
            }
            List<ClientConfig.SubBinding> subs = config.subBindings(ref);
            for (int si = 0; si < subs.size(); si++) {
                ClientConfig.SubBinding sub = subs.get(si);
                if (sub.shortcut() == null) continue;
                var subBinding = new VanillaInput(mapping, ref + "#sub:" + si, sub.shortcut(), sub.gesture(), true);
                Set<String> subKeys = new HashSet<>(sub.shortcut().keys());
                if (!sub.shortcut().modifiers().isEmpty()) {
                    var held = Set.copyOf(sub.shortcut().keys());
                    for (String modifier : MODIFIER_KEYS) {
                        if (sub.shortcut().matches(modifier, held, sub.shortcut().modifiers())) subKeys.add(modifier);
                    }
                }
                for (String key : subKeys) inputIndex.computeIfAbsent(key, ignored -> new ArrayList<>()).add(subBinding);
            }
        }
    }

    private List<InputDispatcher.Binding> bindings(String key, Set<Modifier> held, boolean gameplay, Screen active) {
        List<InputDispatcher.Binding> result = new ArrayList<>();
        if (gameplay) result.addAll(customCandidates(key));

        var triggerOpts = config.liveValues().conflicts().triggers();
        boolean preferLonger = triggerOpts.preferLonger();
        boolean strictOrder = triggerOpts.strictOrder();
        refreshInputIndex();
        List<VanillaInput> candidates = inputIndex.getOrDefault(key, List.of());
        if (!dynamicInputs.isEmpty()) {
            candidates = new ArrayList<>(candidates);
            for (KeyMapping mapping : dynamicInputs) {
                String ref = "minecraft:" + mapping.getName();
                Shortcut shortcut = KumaKeys.shortcut(mapping, false);
                if (effectiveVanillaGesture(mapping, liveGesture(ref), shortcut).isWheel()) continue;
                if (shortcut != null && (InputDispatcher.matchesShortcut(shortcut, key, physicalKeys, held, strictOrder) || preferLonger
                        && shortcut.matches(key, Set.copyOf(shortcut.keys()), shortcut.modifiers()))) {
                    candidates.add(new VanillaInput(mapping, ref, shortcut, effectiveVanillaGesture(mapping, liveGesture(ref), shortcut), isCustomVanilla(mapping)));
                }
            }
            candidates.sort(java.util.Comparator.comparing(VanillaInput::ref));
        }
        var vanilla = new ArrayList<InputDispatcher.Binding>();
        boolean customMatch = result.stream().anyMatch(binding ->
            InputDispatcher.matchesShortcut(binding.shortcut(), key, physicalKeys, held, strictOrder));
        for (VanillaInput input : candidates) {
            if (!gameplay && (!input.custom() || !canTriggerInScreen(input, active))) continue;
            boolean matches = InputDispatcher.matchesShortcut(input.shortcut(), key, physicalKeys, held, strictOrder);
            if (!matches && !preferLonger) continue;
            add(vanilla, input.ref(), input.shortcut(), new Action.KeyState(), null, input.mapping(), input.trigger());
            customMatch |= matches && input.custom();
        }
        if (preferLonger && !customMatch) {
            for (var shortBinding : vanilla) {
                if (!InputDispatcher.matchesShortcut(shortBinding.shortcut(), key, physicalKeys, held, strictOrder)) continue;
                if (java.util.stream.Stream.concat(vanilla.stream(), result.stream()).anyMatch(longer ->
                        InputDispatcher.extendsShortcut(shortBinding.shortcut(), longer.shortcut(), strictOrder, physicalKeys))) {
                    customMatch = true;
                    break;
                }
            }
        }
        if (customMatch) result.addAll(vanilla);
        return result;
    }

    private ClientConfig.Values indexedConfig;
    private List<ExternalBindings.Entry> indexedExternal = List.of();
    private int indexedRemoteRevision = -1;
    private boolean indexedRemoteActive;
    private int settingsRevision;
    private int indexedSettingsRevision = -1;
    private final Map<String, List<InputDispatcher.Binding>> customIndex = new HashMap<>();

    private List<InputDispatcher.Binding> customCandidates(String key) {
        var values = config.liveValues();
        if (kumaWheelDirty) {
            refreshKumaWheel(values);
            kumaWheelDirty = false;
            indexedConfig = null;
        }
        var entries = external.entries();
        boolean remoteActive = remote.active();
        int revision = remote.revision();
        if (values != indexedConfig || entries != indexedExternal || revision != indexedRemoteRevision
                || remoteActive != indexedRemoteActive || settingsRevision != indexedSettingsRevision) {
            indexedConfig = values;
            indexedExternal = entries;
            indexedRemoteRevision = revision;
            indexedRemoteActive = remoteActive;
            indexedSettingsRevision = settingsRevision;
            customIndex.clear();
            var bindings = new ArrayList<InputDispatcher.Binding>();
            if (remoteActive) addRemoteBindings(bindings);
            maLiLibWheel.addBindings(bindings);
            kumaWheel.addBindings(bindings);
            bindings.replaceAll(binding -> {
                if (!binding.gesture().isWheel()) return binding;
                int ms = config.bindingHoldMs(binding.id());
                return ms > 0 ? binding.withHoldMs(ms) : binding;
            });
            Shortcut profileWheelShortcut = config.profileShortcut(PROFILE_WHEEL_REF);
            if (InputDispatcher.supportsWheelShortcut(profileWheelShortcut)) {
                Gesture wheelGesture = profileWheelShortTarget().isEmpty() ? Gesture.WHEEL : Gesture.WHEEL_DEFAULT;
                Runnable onShortPress = () -> {
                    if (ErbiumAchievements.tracksTrigger(profileWheelShortcut)) {
                        ErbiumAchievements.checkShortcutTriggered(this, profileWheelShortcut);
                    }
                    executeProfileWheelShortPress();
                };
                bindings.add(new InputDispatcher.Binding(PROFILE_WHEEL_REF, profileWheelShortcut, wheelGesture,
                    onShortPress, () -> {}, order -> {}, -1, profileWheelHoldMs()));
            }
            for (var binding : entries) {
                String ref = "external:" + binding.id();
                var shortcut = liveShortcut(ref, binding.defaultShortcut());
                if (profileShortcuts.containsKey(ref)) {
                    if (shortcut == null) continue;
                    var state = binding.state();
                    Runnable onPress = ErbiumAchievements.tracksTrigger(shortcut) ? () -> {
                        ErbiumAchievements.checkShortcutTriggered(this, shortcut);
                        state.press();
                    } : state::press;
                    bindings.add(new InputDispatcher.Binding(ref, shortcut, Gesture.SINGLE, onPress, state::release,
                        order -> {
                            if (state.consumeClicks() > 0) profilePresses.offer(ref, order);
                        }));
                } else {
                    if (shortcut != null) {
                        add(bindings, ref, shortcut, binding.action(), binding.state(), null,
                            liveGesture(ref, binding.defaultGesture()));
                    }
                    addSubCustomBindings(bindings, ref, binding.action(), binding.state());
                }
            }
            for (var user : values.users()) {
                if (user.action() != null) {
                    String ref = "user:" + user.id();
                    if (user.shortcut() != null) add(bindings, ref, user.shortcut(), user.action(), null, null);
                    addSubCustomBindings(bindings, ref, user.action(), null);
                }
            }
            for (var binding : bindings) {
                var shortcut = binding.shortcut();
                var keys = new HashSet<>(shortcut.keys());
                if (!shortcut.modifiers().isEmpty()) {
                    var held = Set.copyOf(shortcut.keys());
                    for (String modifier : MODIFIER_KEYS) {
                        if (shortcut.matches(modifier, held, shortcut.modifiers())) keys.add(modifier);
                    }
                }
                for (String input : keys) customIndex.computeIfAbsent(input, ignored -> new ArrayList<>()).add(binding);
            }
        }
        return customIndex.getOrDefault(key, List.of());
    }

    private void addRemoteBindings(List<InputDispatcher.Binding> result) {
        for (var definition : remote.definitions()) {
            if (!remote.selected(definition.key())) continue;
            var shortcut = remote.shortcut(definition);
            var gesture = effectiveActionGesture(remote.gesture(definition), shortcut);
            String ref = "remote:" + definition.key();
            List<ClientConfig.SubBinding> subs = config.subBindings(ref);
            switch (definition.kind()) {
                case CALLBACK -> {
                    if (shortcut != null) {
                        Runnable onPress = ErbiumAchievements.tracksTrigger(shortcut) ? () -> {
                            ErbiumAchievements.checkShortcutTriggered(this, shortcut);
                            remote.input(definition.key(), true);
                        } : () -> remote.input(definition.key(), true);
                        result.add(new InputDispatcher.Binding(ref, shortcut, gesture,
                            onPress, () -> remote.input(definition.key(), false),
                            order -> {}, config.bindingDoubleMs(ref), config.bindingHoldMs(ref)));
                    }
                    for (int si = 0; si < subs.size(); si++) {
                        ClientConfig.SubBinding sub = subs.get(si);
                        if (sub.shortcut() == null) continue;
                        Runnable subPress = ErbiumAchievements.tracksTrigger(sub.shortcut()) ? () -> {
                            ErbiumAchievements.checkShortcutTriggered(this, sub.shortcut());
                            remote.input(definition.key(), true);
                        } : () -> remote.input(definition.key(), true);
                        result.add(new InputDispatcher.Binding(ref + "#sub:" + si, sub.shortcut(), sub.gesture(),
                            subPress, () -> remote.input(definition.key(), false)));
                    }
                }
                case COMMAND -> {
                    var command = new Action.Command(definition.action().substring(1));
                    if (shortcut != null) add(result, ref, shortcut, command, null, null, gesture);
                    for (int si = 0; si < subs.size(); si++) {
                        ClientConfig.SubBinding sub = subs.get(si);
                        if (sub.shortcut() == null) continue;
                        add(result, ref + "#sub:" + si, sub.shortcut(), command, null, null, sub.gesture());
                    }
                }
                case REDIRECT -> {
                    var macro = new Action.Macro(definition.action());
                    if (shortcut != null) add(result, ref, shortcut, macro, null, null, gesture);
                    for (int si = 0; si < subs.size(); si++) {
                        ClientConfig.SubBinding sub = subs.get(si);
                        if (sub.shortcut() == null) continue;
                        add(result, ref + "#sub:" + si, sub.shortcut(), macro, null, null, sub.gesture());
                    }
                }
            }
        }
    }

    public KeyMapping dispatchingGlobal() { return dispatchingGlobal; }
    public KeyMapping dispatchingSynthetic() { return syntheticInput.dispatchingTarget(); }
    public InputConstants.Key syntheticEventKey() { return syntheticInput.dispatchingKey(); }
    public Boolean scopedSyntheticMatch(KeyMapping candidate, InputConstants.Key suppliedKey) {
        return syntheticInput.scopedMatch(candidate, suppliedKey);
    }
    public InputConstants.Key scopedSyntheticKey(KeyMapping candidate, InputConstants.Key actualKey) {
        return syntheticInput.scopedKey(candidate, actualKey, InputConstants.UNKNOWN);
    }

    Shortcut screenShortcut(String ref) {
        Shortcut defaults = SCREEN_DEFAULTS.get(ref);
        if (defaults == null) return null;
        return ref.equals(SCREEN_VANILLA_CONTROLS) ? defaults : liveShortcut(ref, defaults);
    }

    boolean isScreenShortcutHeld(String ref) {
        Shortcut current = screenShortcut(ref);
        if (current == null) return false;
        for (String key : current.keys()) {
            if (!isKeyPhysicallyDown(key)) return false;
        }
        for (Modifier mod : current.modifiers()) {
            boolean modDown = switch (mod) {
                case CTRL -> isKeyPhysicallyDown("key.keyboard.left.control") || isKeyPhysicallyDown("key.keyboard.right.control");
                case SHIFT -> isKeyPhysicallyDown("key.keyboard.left.shift") || isKeyPhysicallyDown("key.keyboard.right.shift");
                case ALT -> isKeyPhysicallyDown("key.keyboard.left.alt") || isKeyPhysicallyDown("key.keyboard.right.alt");
                case SUPER -> isKeyPhysicallyDown("key.keyboard.left.win") || isKeyPhysicallyDown("key.keyboard.right.win");
            };
            if (!modDown) return false;
        }
        return !config.liveValues().conflicts().triggers().strictOrder()
            || InputDispatcher.isShortcutHeld(current, physicalKeys, currentModifiers(), true);
    }

    //? if mc >= 1.21.9
    boolean matchesScreenShortcut(String ref, String key, InputWithModifiers input) {
        Shortcut defaults = SCREEN_DEFAULTS.get(ref);
        if (defaults == null) return false;
        Shortcut current = ref.equals(SCREEN_VANILLA_CONTROLS) ? defaults : liveShortcut(ref, defaults);
        if (current == null) return false;
        Set<String> heldKeys = new java.util.LinkedHashSet<>(physicalKeys);
        heldKeys.add(key);
        EnumSet<Modifier> held = input != null ? modifiers(input) : currentModifiers();
        boolean strictOrder = config.liveValues().conflicts().triggers().strictOrder();
        return InputDispatcher.matchesShortcut(current, key, heldKeys, held, strictOrder);
    }
    //? else
//?~     boolean matchesScreenShortcut(String ref, String key, int modifiers) {
//?~         Shortcut defaults = SCREEN_DEFAULTS.get(ref);
//?~         if (defaults == null) return false;
//?~         Shortcut current = ref.equals(SCREEN_VANILLA_CONTROLS) ? defaults : liveShortcut(ref, defaults);
//?~         if (current == null) return false;
//?~         Set<String> heldKeys = new java.util.LinkedHashSet<>(physicalKeys);
//?~         heldKeys.add(key);
//?~         EnumSet<Modifier> held = modifiers >= 0 ? modifiers(modifiers) : currentModifiers();
//?~         boolean strictOrder = config.liveValues().conflicts().triggers().strictOrder();
//?~         return InputDispatcher.matchesShortcut(current, key, heldKeys, held, strictOrder);
//?~     }
    //? end

    boolean screenShortcutSafeWhileTyping(String ref) {
        Shortcut defaults = SCREEN_DEFAULTS.get(ref);
        if (defaults == null) return false;
        Shortcut current = ref.equals(SCREEN_VANILLA_CONTROLS) ? defaults : liveShortcut(ref, defaults);
        if (current == null) return false;
        if (current.modifiers().contains(Modifier.CTRL)
            || current.modifiers().contains(Modifier.ALT)
            || current.modifiers().contains(Modifier.SUPER)) return true;
        for (String key : current.keys()) {
            if (key.equals("key.keyboard.left.control") || key.equals("key.keyboard.right.control")
                || key.equals("key.keyboard.left.alt") || key.equals("key.keyboard.right.alt")
                || key.equals("key.keyboard.left.win") || key.equals("key.keyboard.right.win")
                || key.equals("key.keyboard.left.super") || key.equals("key.keyboard.right.super")
                || key.equals("key.keyboard.page.up") || key.equals("key.keyboard.page.down")
                || key.matches("key\\.keyboard\\.f([1-9]|1[0-9]|2[0-5])")) return true;
        }
        return false;
    }

    //? if mc >= 1.21.9
    public boolean matchesVanilla(KeyMapping mapping, String key, InputWithModifiers input) {
        String id = "minecraft:" + mapping.getName();
        if (isGlobalKey(mapping) && liveGesture(id) != Gesture.SINGLE) return false;
        Shortcut fallback = KumaKeys.isManaged(mapping) ? KumaKeys.shortcut(mapping, false) : mappingShortcut(mapping, false);
        Shortcut current = KumaKeys.isManaged(mapping) ? fallback : liveShortcut(id, fallback);
        if (current == null) return false;
        Set<String> heldKeys = new java.util.LinkedHashSet<>(redirectedDebugKeys == null ? physicalKeys : redirectedDebugKeys);
        heldKeys.add(key);
        EnumSet<Modifier> held = input != null ? modifiers(input) : currentModifiers();
        boolean strictOrder = redirectedDebugKeys == null && config.liveValues().conflicts().triggers().strictOrder();
        return InputDispatcher.matchesShortcut(current, key, heldKeys, held, strictOrder);
    }
    //? else
//?~     public boolean matchesVanilla(KeyMapping mapping, String key, int modifiers) {
//?~         String id = "minecraft:" + mapping.getName();
//?~         if (isGlobalKey(mapping) && liveGesture(id) != Gesture.SINGLE) return false;
//?~         Shortcut fallback = KumaKeys.isManaged(mapping) ? KumaKeys.shortcut(mapping, false) : mappingShortcut(mapping, false);
//?~         Shortcut current = KumaKeys.isManaged(mapping) ? fallback : liveShortcut(id, fallback);
//?~         if (current == null) return false;
//?~         Set<String> heldKeys = new java.util.LinkedHashSet<>(redirectedDebugKeys == null ? physicalKeys : redirectedDebugKeys);
//?~         heldKeys.add(key);
//?~         EnumSet<Modifier> held = modifiers >= 0 ? modifiers(modifiers) : currentModifiers();
//?~         boolean strictOrder = redirectedDebugKeys == null && config.liveValues().conflicts().triggers().strictOrder();
//?~         return InputDispatcher.matchesShortcut(current, key, heldKeys, held, strictOrder);
//?~     }
    //? end

    public boolean matchesVanillaKey(KeyMapping mapping, InputConstants.Key key) {
        if (key == null || key.equals(InputConstants.UNKNOWN)) return false;
        //? if mc >= 1.21.9
        return matchesVanilla(mapping, key.getName(), null);
        //? else
//?~         return matchesVanilla(mapping, key.getName(), -1);
        //? end
    }

    public boolean matchesNativeVanilla(KeyMapping mapping, String keyName) {
        Shortcut nativeShortcut = KumaKeys.isManaged(mapping) ? KumaKeys.shortcut(mapping, false) : mappingShortcut(mapping, false);
        if (nativeShortcut == null) return false;
        Set<String> heldKeys = new java.util.LinkedHashSet<>(redirectedDebugKeys == null ? physicalKeys : redirectedDebugKeys);
        heldKeys.add(keyName);
        boolean strictOrder = redirectedDebugKeys == null && config.liveValues().conflicts().triggers().strictOrder();
        return InputDispatcher.matchesShortcut(nativeShortcut, keyName, heldKeys, currentModifiers(), strictOrder);
    }

    private EnumSet<Modifier> currentModifiers() {
        EnumSet<Modifier> set = EnumSet.noneOf(Modifier.class);
        if (physicalKeys.contains("key.keyboard.left.control") || physicalKeys.contains("key.keyboard.right.control")) set.add(Modifier.CTRL);
        if (physicalKeys.contains("key.keyboard.left.shift") || physicalKeys.contains("key.keyboard.right.shift")) set.add(Modifier.SHIFT);
        if (physicalKeys.contains("key.keyboard.left.alt") || physicalKeys.contains("key.keyboard.right.alt")) set.add(Modifier.ALT);
        if (physicalKeys.contains("key.keyboard.left.win") || physicalKeys.contains("key.keyboard.right.win")) set.add(Modifier.SUPER);
        return set;
    }

    private boolean isDirectVanillaKey(KeyMapping mapping, Gesture gesture) {
        if (mapping == null) return false;
        if (mapping.getName().startsWith("key.debug.")) return true;
        return isGlobalKey(mapping) && gesture == Gesture.SINGLE;
    }

    private KeyMapping debugModifier() {
        //? if mc < 26
        return debugMapping(DEBUG_MODIFIER);
        //? else
//?~         return minecraft.options.keyDebugModifier;
        //? end
    }

    private KeyMapping debugOverlay() {
        //? if mc < 26
        return debugMapping(DEBUG_OVERLAY);
        //? else
//?~         return minecraft.options.keyDebugOverlay;
        //? end
    }

    //? if mc < 26
    private static final java.lang.reflect.Field DEBUG_MODIFIER = optionalDebugMapping("keyDebugModifier", "field_63471");
    private static final java.lang.reflect.Field DEBUG_OVERLAY = optionalDebugMapping("keyDebugOverlay", "field_63470");

    private static java.lang.reflect.Field optionalDebugMapping(String name, String intermediary) {
        //? if loader == fabric
        name = net.fabricmc.loader.api.FabricLoader.getInstance().getMappingResolver().mapFieldName(
            "intermediary", "net.minecraft.class_315", intermediary, "Lnet/minecraft/class_304;");
        //? end
        try {
            return net.minecraft.client.Options.class.getField(name);
        } catch (NoSuchFieldException absent) {
            return null;
        }
    }

    private KeyMapping debugMapping(java.lang.reflect.Field field) {
        if (field == null) return null;
        try {
            return (KeyMapping) field.get(minecraft.options);
        } catch (IllegalAccessException inaccessible) {
            throw new IllegalStateException("Cannot read the Minecraft debug binding", inaccessible);
        }
    }
    //? end

    private static final Set<String> LEGACY_DEBUG_KEYS = Set.of(
        "key.keyboard.a", "key.keyboard.b", "key.keyboard.c", "key.keyboard.d",
        "key.keyboard.f", "key.keyboard.g", "key.keyboard.h", "key.keyboard.i",
        "key.keyboard.l", "key.keyboard.n", "key.keyboard.p", "key.keyboard.q",
        "key.keyboard.s", "key.keyboard.t", "key.keyboard.1", "key.keyboard.2",
        "key.keyboard.3", "key.keyboard.f4", "key.keyboard.f6", Shortcut.ESCAPE
    );

    private Shortcut activeDebugChordModifier(String key, Set<Modifier> held, boolean strictOrder) {
        KeyMapping modifier = debugModifier();
        if (modifier != null) {
            Shortcut modShortcut = effectiveVanillaShortcut(modifier);
            if (modShortcut == null || !InputDispatcher.isShortcutHeld(modShortcut, physicalKeys, held, strictOrder)) return null;
            if (modShortcut.matches(key, physicalKeys, held)) return null;
            if (Shortcut.ESCAPE.equals(key)) return modShortcut;
            KeyMapping overlay = debugOverlay();
            for (KeyMapping mapping : KeyMappingMixin.erbium$all().values()) {
                if (mapping == modifier || mapping == overlay) continue;
                if (!mapping.getName().startsWith("key.debug.")) continue;
                Shortcut debugKey = effectiveVanillaShortcut(mapping);
                if (debugKey != null && InputDispatcher.matchesShortcut(debugKey, key, physicalKeys, held, strictOrder)) return modShortcut;
            }
            return null;
        }
        if (physicalKeys.contains("key.keyboard.f3") && !"key.keyboard.f3".equals(key)
                && LEGACY_DEBUG_KEYS.contains(key)) {
            return new Shortcut("key.keyboard.f3", Set.of());
        }
        return null;
    }

    private static boolean shortcutCovers(Shortcut candidate, Shortcut required) {
        return BindingConflict.Chord.of(candidate).covers(BindingConflict.Chord.of(required));
    }

    private void syncDebugModifier(Set<Modifier> held) {
        KeyMapping modifier = debugModifier();
        if (modifier == null || isRedirected(modifier) || !isCustomVanilla(modifier)) return;
        Shortcut current = liveShortcut("minecraft:" + modifier.getName(), mappingShortcut(modifier, false));
        if (current == null) {
            modifier.setDown(false);
        } else if (current.size() > 1 || !current.modifiers().isEmpty()) {
            modifier.setDown(InputDispatcher.isShortcutHeld(current, physicalKeys, held,
                config.liveValues().conflicts().triggers().strictOrder()));
        }
    }

    private static final java.lang.invoke.MethodHandle GLOBAL_KEY_HANDLER = findGlobalKeyHandler();

    private static java.lang.invoke.MethodHandle findGlobalKeyHandler() {
        // The named global input entry point first appeared in Minecraft 26.2.
        //? if mc >= 26
        try {
            var method = Minecraft.class.getMethod("handleGlobalKeyPress", InputConstants.Key.class, boolean.class);
            var handle = java.lang.invoke.MethodHandles.publicLookup().unreflect(method);
            return handle.asType(handle.type().changeReturnType(void.class));
        } catch (NoSuchMethodException absent) {
            return null;
        } catch (IllegalAccessException inaccessible) {
            throw new IllegalStateException("Cannot access the Minecraft global key handler", inaccessible);
        }
        //? else
//?~         return null;
        //? end
    }

    private boolean isGlobalKey(KeyMapping mapping) {
        if (GLOBAL_KEY_HANDLER == null || mapping == null) return false;
        return switch (mapping.getName()) {
            case "key.friends", "key.fullscreen", "key.screenshot" -> true;
            default -> false;
        };
    }

    private boolean canTriggerInScreen(VanillaInput input, Screen active) {
        KeyMapping mapping = input.mapping();
        if (ModernUiCompat.isOpenCenter(mapping) && ModernUiCompat.available()) {
            return !(active instanceof ErbiumScreen) && ModernUiCompat.canOpen(active);
        }
        if (MuoniumCompat.isManagedByErbium(mapping, isCustomVanilla(mapping))) {
            return MuoniumCompat.canTrigger(mapping, minecraft, active);
        }
        if (PonderCompat.canTriggerInScreen(mapping.getName(), input.trigger(), active)) return true;
        if (!isGlobalKey(mapping)) return false;
        if (!mapping.getName().equals("key.friends") || active == null) return true;
        if (active.getFocused() instanceof net.minecraft.client.gui.components.EditBox box && box.canConsumeInput()) return false;
        return active instanceof TitleScreen || active instanceof PauseScreen
            || active.getClass().getName().equals("net.minecraft.client.gui.screens.friends.FriendsOverlayScreen");
    }

    private void triggerGlobal(KeyMapping mapping) {
        boolean controlDown = physicalKeys.contains("key.keyboard.left.control")
            || physicalKeys.contains("key.keyboard.right.control");
        dispatchingGlobal = mapping;
        try {
            GLOBAL_KEY_HANDLER.invokeExact(minecraft, InputConstants.getKey(mapping.saveString()), controlDown);
        } catch (RuntimeException | Error failure) {
            throw failure;
        } catch (Throwable failure) {
            throw new IllegalStateException("Cannot dispatch the Minecraft global key", failure);
        } finally {
            dispatchingGlobal = null;
        }
    }

    private void add(List<InputDispatcher.Binding> result, String id, Shortcut shortcut, Action action,
                     ExternalBindings.State state, KeyMapping mapping) {
        add(result, id, shortcut, action, state, mapping, liveGesture(id));
    }

    private void add(List<InputDispatcher.Binding> result, String id, Shortcut shortcut, Action action,
                     ExternalBindings.State state, KeyMapping mapping, Gesture trigger) {
        if (shortcut == null) return;
        trigger = mapping == null ? effectiveActionGesture(trigger, shortcut) : effectiveVanillaGesture(mapping, trigger, shortcut);
        Runnable press = () -> {};
        Runnable release = () -> {};
        if (action instanceof Action.Macro macro) {
            var targets = new ArrayList<KeyMapping>();
            press = () -> {
                List<KeyMapping> resolved = List.copyOf(resolveMacroMappings(macro.shortcut()));
                for (KeyMapping target : resolved) {
                    targets.add(target);
                    boolean accepted = macroPress(target);
                    // A listener can reset bindings and release this activation synchronously.
                    if (targets.isEmpty()) return;
                    if (!accepted) {
                        targets.remove(target);
                        macroRelease(target);
                    }
                }
                if (!targets.isEmpty()) {
                    dispatchRedirectedDebug(macroTargets(macro.shortcut()), List.copyOf(targets));
                    if (targets.isEmpty()) return;
                }
                if (state != null) state.press();
            };
            release = () -> {
                List<KeyMapping> activeTargets = List.copyOf(targets);
                targets.clear();
                for (int i = activeTargets.size() - 1; i >= 0; i--) macroRelease(activeTargets.get(i));
                if (state != null) state.release();
            };
        } else if (action instanceof Action.Command command) {
            press = () -> {
                var connection = minecraft.getConnection();
                if (minecraft.player != null && connection != null) connection.sendCommand(command.message());
            };
        } else if (action instanceof Action.Chat chat) {
            press = () -> {
                var connection = minecraft.getConnection();
                if (minecraft.player != null && connection != null) connection.sendChat(chat.message());
            };
        } else if (action instanceof Action.KeyState) {
            if (state != null) {
                press = state::press;
                release = state::release;
            } else if (ModernUiCompat.isOpenCenter(mapping) && ModernUiCompat.available()) {
                press = () -> {
                    Screen active = currentScreen();
                    if (!(active instanceof ErbiumScreen) && ModernUiCompat.canOpen(active)) {
                        resetBindings();
                        ModernUiCompat.openCenter(minecraft);
                    }
                };
                release = () -> {};
            } else if (MuoniumCompat.isManagedByErbium(mapping, isCustomVanilla(mapping))) {
                press = () -> {
                    if (MuoniumCompat.canTrigger(mapping, minecraft, currentScreen())) {
                        MuoniumCompat.trigger(mapping);
                    }
                };
                release = () -> {};
            } else if (oneConfig.dispatches(mapping)) {
                press = () -> oneConfig.trigger(mapping, true);
                release = () -> oneConfig.trigger(mapping, false);
            } else if (PonderCompat.isPonderKey(mapping.getName())) {
                press = () -> PonderCompat.press(mapping);
                release = () -> PonderCompat.release(mapping);
            } else if (isGlobalKey(mapping)) {
                press = () -> triggerGlobal(mapping);
                release = () -> {};
            } else {
                press = () -> {
                    mapping.setDown(true);
                    KeyMappingMixin access = (KeyMappingMixin) mapping;
                    if (access.erbium$clickCount() < Integer.MAX_VALUE) access.erbium$clickCount(access.erbium$clickCount() + 1);
                    if (pendingSyntheticEvents != null) pendingSyntheticEvents.add(new PendingSynthetic(mapping, true));
                    else syntheticPress(mapping);
                };
                release = () -> {
                    mapping.setDown(false);
                    if (pendingSyntheticEvents != null) pendingSyntheticEvents.add(new PendingSynthetic(mapping, false));
                    else syntheticRelease(mapping);
                };
            }
        }
        Runnable basePress = press;
        Runnable onPress = ErbiumAchievements.tracksTrigger(shortcut) ? () -> {
            ErbiumAchievements.checkShortcutTriggered(this, shortcut);
            basePress.run();
        } : basePress;
        boolean isSub = id.contains("#sub:");
        long dMs = isSub ? -1 : config.bindingDoubleMs(id);
        long hMs = isSub ? -1 : config.bindingHoldMs(id);
        result.add(new InputDispatcher.Binding(id, shortcut, trigger, onPress, release, order -> {}, dMs, hMs));
    }

    private void addSubCustomBindings(List<InputDispatcher.Binding> result, String ref, Action action, ExternalBindings.State state) {
        List<ClientConfig.SubBinding> subs = config.subBindings(ref);
        for (int i = 0; i < subs.size(); i++) {
            ClientConfig.SubBinding sub = subs.get(i);
            if (sub.shortcut() != null) add(result, ref + "#sub:" + i, sub.shortcut(), action, state, null, sub.gesture());
        }
    }

    private static List<String> macroTargets(Shortcut shortcut) {
        var targets = new java.util.LinkedHashSet<String>();
        for (var modifier : Shortcut.Modifier.values()) {
            if (shortcut.modifiers().contains(modifier)) targets.add(switch (modifier) {
                case CTRL -> "key.keyboard.left.control";
                case SHIFT -> "key.keyboard.left.shift";
                case ALT -> "key.keyboard.left.alt";
                case SUPER -> "key.keyboard.left.win";
            });
        }
        targets.addAll(shortcut.keys());
        return List.copyOf(targets);
    }

    private List<KeyMapping> resolveMacroMappings(Shortcut shortcut) {
        var keys = Set.copyOf(macroTargets(shortcut));
        var modifiers = EnumSet.noneOf(Modifier.class);
        for (String key : keys) {
            switch (key) {
                case "key.keyboard.left.control", "key.keyboard.right.control" -> modifiers.add(Modifier.CTRL);
                case "key.keyboard.left.shift", "key.keyboard.right.shift" -> modifiers.add(Modifier.SHIFT);
                case "key.keyboard.left.alt", "key.keyboard.right.alt" -> modifiers.add(Modifier.ALT);
                case "key.keyboard.left.win", "key.keyboard.right.win" -> modifiers.add(Modifier.SUPER);
            }
        }
        var result = new ArrayList<KeyMapping>();
        for (var row : vanillaRows(true, true)) {
            if (row.shortcut() != null && row.shortcut().isHeld(keys, modifiers)) result.add(row.vanilla());
        }
        return result;
    }

    //? if mc >= 26
    private static final int DEBUG_CONTROL_MASK = debugModifierMask("MOD_CONTROL");
    private static final int DEBUG_SHIFT_MASK = debugModifierMask("MOD_SHIFT");
    private static final int DEBUG_ALT_MASK = debugModifierMask("MOD_ALT");

    // GLFW and SDL use different masks. Read the value from the running game.
    private static int debugModifierMask(String field) {
        try {
            return InputConstants.class.getField(field).getInt(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Missing input modifier " + field, e);
        }
    }
    //? elif mc >= 1.21.9

    private static final int DEBUG_CONTROL_MASK = InputConstants.MOD_CONTROL;
    private static final int DEBUG_SHIFT_MASK = InputConstants.MOD_SHIFT;
    private static final int DEBUG_ALT_MASK = InputConstants.MOD_ALT;
    //? else
//?~     private static final int DEBUG_CONTROL_MASK = org.lwjgl.glfw.GLFW.GLFW_MOD_CONTROL;
//?~     private static final int DEBUG_SHIFT_MASK = org.lwjgl.glfw.GLFW.GLFW_MOD_SHIFT;
//?~     private static final int DEBUG_ALT_MASK = org.lwjgl.glfw.GLFW.GLFW_MOD_ALT;
    //? end

    private void dispatchRedirectedDebug(List<String> keys, List<KeyMapping> targets) {
        //? if mc >= 1.21.9
        KeyMapping modifier = debugModifier();
        if (modifier == null) return;
        if (keys.size() == 1 && targets.contains(debugOverlay())) {
            //? if mc < 26
            try {
                String method = "toggleDebugOverlay";
                //? if loader == fabric
                method = net.fabricmc.loader.api.FabricLoader.getInstance().getMappingResolver().mapMethodName(
                    "intermediary", "net.minecraft.class_11633", "method_72774", "()V");
                //? end
                minecraft.debugEntries.getClass().getMethod(method).invoke(minecraft.debugEntries);
            } catch (ReflectiveOperationException failure) {
                throw new IllegalStateException("Cannot toggle the Minecraft debug overlay", failure);
            }
            //? else
//?~             minecraft.debugEntries.toggleDebugOverlay();
            //? end
            return;
        }
        if (!targets.contains(modifier)) return;
        redirectedDebugKeys = Set.copyOf(keys);
        try {
            var keyboard = (io.github.zct_studio.erbium.mixin.DebugKeyHandler) minecraft.keyboardHandler;
            int flags = 0;
            if (keys.contains("key.keyboard.left.control") || keys.contains("key.keyboard.right.control")) flags |= DEBUG_CONTROL_MASK;
            if (keys.contains("key.keyboard.left.shift") || keys.contains("key.keyboard.right.shift")) flags |= DEBUG_SHIFT_MASK;
            if (keys.contains("key.keyboard.left.alt") || keys.contains("key.keyboard.right.alt")) flags |= DEBUG_ALT_MASK;
            for (String key : keys) {
                if (!key.startsWith("key.keyboard.")) continue;
                var input = InputConstants.getKey(key);
//? if mc >= 26.4
//?~                 keyboard.erbium$handleDebugKeys(new net.minecraft.client.input.KeyEvent(input.getValue(), input.getNumericKeyValue().orElse(input.getValue()), flags, false));
//? else
                keyboard.erbium$handleDebugKeys(new net.minecraft.client.input.KeyEvent(input.getValue(), input.getNumericKeyValue().orElse(input.getValue()), flags));
//? end
            }
        } finally {
            redirectedDebugKeys = null;
        }
        //? end
    }

    private boolean macroPress(KeyMapping mapping) {
        if (isGlobalKey(mapping)) {
            triggerGlobal(mapping);
            return true;
        }
        redirectedMappings.merge(mapping, 1, Integer::sum);
        mapping.setDown(true);
        var access = (KeyMappingMixin) mapping;
        if (access.erbium$clickCount() < Integer.MAX_VALUE) access.erbium$clickCount(access.erbium$clickCount() + 1);
        return syntheticPress(mapping, true);
    }

    private void macroRelease(KeyMapping mapping) {
        Integer count = redirectedMappings.get(mapping);
        if (count == null) return;
        if (count > 1) {
            redirectedMappings.put(mapping, count - 1);
        } else {
            redirectedMappings.remove(mapping);
            String key = mapping.saveString();
            if (isCustomVanilla(mapping) || !physicalKeys.contains(key) || consumedKeys.contains(key)) mapping.setDown(false);
        }
        syntheticRelease(mapping);
    }
    
    private void flushPendingSynthetic(List<PendingSynthetic> events, String passthroughKey, long resetCount) {
        // A listener can open a screen and reset the bindings while this batch is replaying.
        for (int i = 0; i < events.size() && bindingResetCount == resetCount; i++) {
            PendingSynthetic item = events.get(i);
            if (item.press()) {
                if (passthroughKey != null && matchesPassthroughKey(item.mapping(), passthroughKey)
                        && !hasLaterRelease(events, i, item.mapping())) {
                    continue;
                }
                syntheticPress(item.mapping());
            } else {
                syntheticRelease(item.mapping());
            }
        }
    }

    private boolean matchesPassthroughKey(KeyMapping mapping, String key) {
        if (key.equals(mapping.saveString())) return true;
        return CreateCompat.pollsPhysicalInput(mapping.getName()) && hasVanillaOverride(mapping)
            && key.equals(vanillaOverrideKey(mapping).getName());
    }

    private static boolean hasLaterRelease(List<PendingSynthetic> events, int afterIndex, KeyMapping mapping) {
        for (int i = afterIndex + 1; i < events.size(); i++) {
            PendingSynthetic next = events.get(i);
            if (!next.press() && next.mapping() == mapping) return true;
        }
        return false;
    }

    private void syntheticPress(KeyMapping target) {
        syntheticPress(target, false);
    }

    private boolean syntheticPress(KeyMapping target, boolean redirected) {
        if (target == null || isVanillaMinecraftMapping(target)) return true;
        var outcome = syntheticInput.press(target, this::resolveSyntheticEventKey, syntheticDispatcher);
        if (outcome == io.github.zct_studio.erbium.core.SyntheticInputState.PressOutcome.CANCELED) {
            KeyMappingMixin access = (KeyMappingMixin) target;
            if (access.erbium$clickCount() > 0) access.erbium$clickCount(access.erbium$clickCount() - 1);
            if (!redirected && !isRedirected(target)) {
                target.setDown(false);
            }
            return false;
        }
        return true;
    }

    private void syntheticRelease(KeyMapping target) {
        syntheticInput.release(target, syntheticDispatcher);
    }

    private void releaseAllSynthetic() {
        syntheticInput.releaseAll(syntheticDispatcher);
    }

    private InputConstants.Key resolveSyntheticEventKey(KeyMapping target) {
        InputConstants.Key key = InputConstants.getKey(target.saveString());
        if (!key.equals(InputConstants.UNKNOWN)) return key;
        InputConstants.Key defaults = target.getDefaultKey();
        if (defaults != null && !defaults.equals(InputConstants.UNKNOWN)) return defaults;
        InputConstants.Key override = vanillaOverrideKey(target);
        return override != null && !override.equals(InputConstants.UNKNOWN) ? override : null;
    }

    private static boolean dispatchSyntheticEvent(InputConstants.Key eventKey, int action) {
        if (eventKey.getType() == InputConstants.Type.MOUSE) {
            return SyntheticInputBridge.dispatchMouse(eventKey.getValue(), action, 0);
        } else if (eventKey.getName().startsWith("scancode.")) {
            SyntheticInputBridge.dispatchKey(-1, eventKey.getValue(), action, 0);
            return false;
        } else {
            int keyCode = eventKey.getValue();
            int scanCode = SyntheticInputBridge.keyScanCode(keyCode);
            SyntheticInputBridge.dispatchKey(keyCode, scanCode, action, 0);
            return false;
        }
    }

    public boolean isRedirected(KeyMapping mapping) { return redirectedMappings.containsKey(mapping); }

    private net.minecraft.network.Connection advertisementConnection;
    private boolean advertised;
    private int advertisementAttempts;
    private long nextAdvertisementAttempt;

    private void advertiseChannel(net.minecraft.network.Connection connection) {
        if (connection != advertisementConnection) {
            advertisementConnection = connection;
            advertised = false;
            advertisementAttempts = 0;
            nextAdvertisementAttempt = System.nanoTime();
        }
        if (connection == null || advertised || advertisementAttempts >= 3
                || !connection.isConnected() || connection.isMemoryConnection() || remote.available()
                || System.nanoTime() - nextAdvertisementAttempt < 0) return;

        advertisementAttempts++;
        try {
            //? if mc >= 1.20.5
            io.github.zct_studio.erbium.network.BindingPayload.sendChannelRegistration(connection);
            //? elif mc >= 1.20.2
//?~             connection.send(new net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket(
//?~                 io.github.zct_studio.erbium.network.BindingPayload.channelRegistration()));
            //? else
//?~             connection.send(io.github.zct_studio.erbium.network.BindingPayload.channelRegistrationPacket());
            //? end
            advertised = true;
        } catch (RuntimeException failure) {
            nextAdvertisementAttempt = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(1);
            if (advertisementAttempts == 3) ErbiumLog.warn("Cannot advertise the Erbium binding channel", failure);
        }
    }

    private boolean updateChecked;

    public void tick() {
        if (!updateChecked && currentScreen() instanceof TitleScreen) {
            updateChecked = true;
            UpdateCheck.start(minecraft);
        }
        if (pendingWheelRelease != null) {
            Runnable release = pendingWheelRelease;
            pendingWheelRelease = null;
            release.run();
        }
        if (minecraft.options != null) {
            initializeThirdParty();
            syncOneConfig();
            checkSeasonalAchievements();
        }
        ErbiumToast.flushPendingSound(minecraft);
        MuoniumCompat.flushPendingSearch(minecraft, currentScreen());
        if (!MuoniumCompat.isDispatchPatched()) MuoniumCompat.patchDispatch();
        var listener = minecraft.getConnection();
        if (listener == null) {
            advertiseChannel(null);
        } else if (minecraft.player != null) {
            advertiseChannel(listener.getConnection());
        }
        if (!minecraft.isWindowActive()) {
            if (currentScreen() instanceof ErbiumScreen screen) screen.cancelCapture();
            reset();
        } else if (!(currentScreen() instanceof ErbiumScreen screen) || !screen.isCapturing()) {
            if (!physicalKeys.isEmpty()) {
                List<String> stale = null;
                for (String k : physicalKeys) {
                    if (!isKeyPhysicallyDown(k)) {
                        if (stale == null) stale = new ArrayList<>(2);
                        stale.add(k);
                    }
                }
                if (stale != null) {
                    long now = InputDispatcher.now();
                    for (String k : stale) {
                        physicalKeys.remove(k);
                        consumedKeys.remove(k);
                        EnumSet<Modifier> mods = currentModifiers();
                        managerDispatcher.release(k, physicalKeys, mods, now);
                        dispatcher.release(k, physicalKeys, mods, now);
                    }
                    syncDebugModifier(currentModifiers());
                }
            }
            long now = InputDispatcher.now();
            managerDispatcher.tick(now);
            dispatcher.tick(now);
        }
        handleProfileShortcuts();
    }

    public boolean handlesMaLiLibWheel(Object keybind) {
        return maLiLibWheel.contains(keybind) && minecraft.player != null && currentScreen() == null;
    }

    public void refreshMaLiLibWheel() {
        maLiLibWheel.refresh(config.liveValues().gestures());
        indexedConfig = null;
    }

    public boolean suppressKumaWheel(Object managed) {
        return minecraft.player != null && currentScreen() == null && kumaWheel.suppressNative(managed);
    }

    public Boolean kumaWheelPressed(Object managed) {
        return minecraft.player != null && currentScreen() == null ? kumaWheel.pressed(managed) : null;
    }

    private void refreshKumaWheel(ClientConfig.Values values) {
        Map<String, List<KumaWheel.SubTrigger>> subs = new HashMap<>();
        for (var entry : config.allSubBindings().entrySet()) {
            String ref = entry.getKey();
            if (!ref.startsWith("minecraft:") && !ref.startsWith("kuma:")) continue;
            var list = entry.getValue().stream()
                .map(s -> new KumaWheel.SubTrigger(s.shortcut(), s.gesture()))
                .toList();
            if (!list.isEmpty()) subs.put(ref, list);
        }
        kumaWheel.refresh(values.gestures(), subs, KeyMappingMixin.erbium$all().values());
    }

    public void resetBindings() {
        refreshMaLiLibWheel();
        bindingResetCount++;
        invalidateInputIndex();
        pendingEscape = false;
        profilePresses.clear();
        managerDispatcher.reset();
        dispatcher.reset();
        releaseAllSynthetic();
        if (minecraft.options != null) syncOneConfig();
        refreshKumaWheel(config.liveValues());
        kumaWheelDirty = false;
    }

    public void reset() {
        physicalKeys.clear();
        consumedKeys.clear();
        resetBindings();
    }

    public boolean isCustomVanilla(KeyMapping mapping) {
        if (nativeOnly(mapping)) return false;
        return oneConfig.dispatches(mapping) || (!oneConfig.manages(mapping) && isCustomVanilla(mapping, config.liveValues()));
    }

    private boolean isCustomVanilla(KeyMapping mapping, ClientConfig.Values values) {
        String id = "minecraft:" + mapping.getName();
        Gesture gesture = values.gestures().getOrDefault(id, Gesture.SINGLE);
        if (gesture.isWheel()) {
            var shortcut = KumaKeys.isManaged(mapping) ? KumaKeys.shortcut(mapping, false) : shortcut(values, id, mappingShortcut(mapping, false));
            gesture = effectiveVanillaGesture(mapping, gesture, shortcut);
        }
        return gesture != Gesture.SINGLE
            || values.overrides().containsKey(id) && !KumaKeys.isManaged(mapping)
            || (MuoniumCompat.isQuickSearch(mapping) && MuoniumCompat.available());
    }

    public boolean overrideVanillaDisplay() {
        return config.liveValues().conflicts().overrideVanillaDisplay();
    }

    public boolean hasVanillaOverride(KeyMapping mapping) {
        // Kuma sorts its registry by calling getKey() while resolving a mapping!
        return mapping != null && !nativeOnly(mapping) && !KumaKeys.resolvingManaged()
            && config.liveValues().overrides().containsKey("minecraft:" + mapping.getName())
            && !KumaKeys.isManaged(mapping);
    }

    public Shortcut vanillaOverrideShortcut(KeyMapping mapping) {
        return liveShortcut("minecraft:" + mapping.getName(), null);
    }

    public Shortcut effectiveVanillaShortcut(KeyMapping mapping) {
        if (oneConfig.hasNativeBridge(mapping)) {
            Shortcut fallback = oneConfig.manages(mapping) ? oneConfig.shortcut(mapping) : mappingShortcut(mapping, false);
            return oneConfig.combo(mapping, false, fallback);
        }
        if (nativeOnly(mapping)) return mappingShortcut(mapping, false);
        return KumaKeys.isManaged(mapping) ? KumaKeys.shortcut(mapping, false)
            : liveShortcut("minecraft:" + mapping.getName(), mappingShortcut(mapping, false));
    }

    public boolean isVanillaShortcutHeld(KeyMapping mapping) {
        String id = "minecraft:" + mapping.getName();
        Shortcut current = effectiveVanillaShortcut(mapping);
        if (current == null) return false;
        if (effectiveVanillaGesture(mapping, liveGesture(id), current) != Gesture.SINGLE) return mapping.isDown();
        return isPhysicallyHeld(current);
    }

    public boolean isVanillaShortcutPhysicallyHeld(KeyMapping mapping) {
        Shortcut current = effectiveVanillaShortcut(mapping);
        return current != null && isPhysicallyHeld(current);
    }

    private boolean isPhysicallyHeld(Shortcut current) {
        return InputDispatcher.isShortcutHeld(current, physicalKeys, currentModifiers(),
            config.liveValues().conflicts().triggers().strictOrder());
    }

    static InputConstants.Key physicalKey(String key) {
        return WHEEL_KEYS.contains(key) ? InputConstants.UNKNOWN : InputConstants.getKey(key);
    }

    public InputConstants.Key vanillaOverrideKey(KeyMapping mapping) {
        Shortcut current = vanillaOverrideShortcut(mapping);
        if (current != null && current.size() == 1 && current.modifiers().isEmpty()) {
            return physicalKey(current.key());
        }
        return InputConstants.UNKNOWN;
    }

    public InputConstants.Key vanillaPollingKey(KeyMapping mapping) {
        Shortcut current = vanillaOverrideShortcut(mapping);
        if (current == null || (current.size() > 1 && !isPhysicallyHeld(current))) return InputConstants.UNKNOWN;
        return physicalKey(current.key());
    }

    public static InputConstants.Key resolveGetKey(KeyMapping self, InputConstants.Key actual) {
        ClientErbium client = existing();
        if (client == null) return actual;
        if (client.dispatchingSynthetic() == self) {
            InputConstants.Key eventKey = client.syntheticEventKey();
            if (eventKey != null) return eventKey;
        }
        if (client.hasVanillaOverride(self)) {
            return client.scopedSyntheticKey(self, client.vanillaPollingKey(self));
        }
        if (client.dispatchingSynthetic() != null) {
            return client.scopedSyntheticKey(self, actual);
        }
        return actual;
    }

    public Component vanillaTranslatedKeyMessage(KeyMapping mapping) {
        Shortcut current = vanillaOverrideShortcut(mapping);
        if (current == null) return InputConstants.UNKNOWN.getDisplayName();
        if (current.size() == 1 && current.modifiers().isEmpty()) {
            return bindingKeyName(current.key());
        }
        var text = Component.empty();
        boolean first = true;
        for (Modifier mod : current.modifiers()) {
            if (!first) text.append(" + ");
            first = false;
            text.append(switch (mod) {
                case CTRL -> "Ctrl";
                case SHIFT -> "Shift";
                case ALT -> "Alt";
                case SUPER -> "Super";
            });
        }
        for (String key : current.keys()) {
            if (!first) text.append(" + ");
            first = false;
            text.append(bindingKeyName(key));
        }
        return text;
    }

    public Screen replaceVanilla(Screen screen) {
        resetBindings();
        if (screen instanceof KeyBindsScreen vanilla && screen != vanillaFallback)
            return new ErbiumScreen(this, ((io.github.zct_studio.erbium.mixin.KeyBindsParent) vanilla).erbium$parent(), vanilla);
        return screen;
    }

    void openVanilla(Screen vanilla) {
        vanillaFallback = vanilla;
        try { screen(vanilla); }
        finally { vanillaFallback = null; }
    }

    static Component bindingKeyName(String key) {
        return WHEEL_KEYS.contains(key) ? Component.translatable(key) : InputConstants.getKey(key).getDisplayName();
    }

    private static void validateBindingKey(String key) {
        if (!WHEEL_KEYS.contains(key)) validateKey(key);
    }

    static void validateKey(String key) {
        if (InputConstants.getKey(key).equals(InputConstants.UNKNOWN)) throw new IllegalArgumentException("Unknown key: " + key);
    }

    List<Row> remoteRows() {
        return remote.definitions().stream().map(definition -> {
            var defaultTrigger = Gesture.valueOf(definition.defaultTrigger().name());
            var shortcut = remote.shortcut(definition);
            var trigger = effectiveActionGesture(remote.gesture(definition), shortcut);
            return new Row("remote:" + definition.key(), definition.name(), definition.category(),
                shortcut, definition.defaultShortcut(), null, null, trigger, defaultTrigger,
                null, null, null, definition.context());
        }).toList();
    }

    List<Row> rows() { return rows(conflictOptions().displayAll()); }

    List<Row> rows(boolean displayAll) {
        List<Row> rows = new ArrayList<>();
        String erbiumCategory = erbiumCategory();
        String profileCategory = profileCategory();
        rows.add(new Row("manager", Translations.label("open").getString(), erbiumCategory, config.values().manager(),
            config.defaults().manager(), null, null, gesture("manager"), defaultGesture("manager", Gesture.SINGLE)));
        rows.add(new Row(SCREEN_VANILLA_CONTROLS, Translations.label("minecraft").getString(), erbiumCategory,
            SCREEN_DEFAULTS.get(SCREEN_VANILLA_CONTROLS), SCREEN_DEFAULTS.get(SCREEN_VANILLA_CONTROLS), null, null, Gesture.SINGLE));
        addScreenShortcutRow(rows, SCREEN_FOCUS_SEARCH, "shortcut.focus_search");
        addScreenShortcutRow(rows, SCREEN_UNFOCUS_SEARCH, "shortcut.unfocus_search");
        addScreenShortcutRow(rows, SCREEN_PREV_CATEGORY, "shortcut.prev_category");
        addScreenShortcutRow(rows, SCREEN_NEXT_CATEGORY, "shortcut.next_category");
        addScreenShortcutRow(rows, SCREEN_SCROLL_TOP, "shortcut.scroll_top");
        addScreenShortcutRow(rows, SCREEN_JUMP_CONFLICT, "shortcut.jump_conflict");
        for (var user : config.values().users()) {
            String ref = "user:" + user.id();
            rows.add(new Row(ref, user.name(), user.category(), user.shortcut(), null, user, null, effectiveActionGesture(gesture(ref), user.shortcut())));
        }
        Shortcut profileWheel = config.profileShortcut(PROFILE_WHEEL_REF);
        rows.add(new Row(PROFILE_WHEEL_REF, Translations.label("profiles.wheel").getString(),
            profileCategory, profileWheel, null, null, null,
            !InputDispatcher.supportsWheelShortcut(profileWheel) || profileWheelShortTarget().isEmpty()
                ? Gesture.WHEEL : Gesture.WHEEL_DEFAULT, Gesture.WHEEL));
        for (var binding : external.entries()) {
            String ref = "external:" + binding.id();
            var profile = profileShortcuts.get(ref);
            if (profile != null) {
                rows.add(new Row(ref, Translations.label("profiles.switch_to", profile.card().name()).getString(),
                    profileCategory, config.profileShortcut(ref), null, null, null, Gesture.SINGLE));
            } else {
                var shortcut = shortcut(ref, binding.defaultShortcut());
                rows.add(new Row(ref, Component.translatable(binding.name()).getString(),
                    Component.translatable(binding.category()).getString(), shortcut,
                    defaultShortcut(ref, binding.defaultShortcut()), null, null,
                    effectiveActionGesture(gesture(ref, binding.defaultGesture()), shortcut), defaultGesture(ref, binding.defaultGesture())));
            }
        }
        rows.addAll(vanillaRows(displayAll, true));
        rows.addAll(kumaVirtualRows(displayAll));
        rows.addAll(malilibRows());
        rows.addAll(reiRows());
        for (var entry : thirdParty.emiEntries()) {
            rows.add(new Row(entry.ref(), entry.name(), "EMI", entry.current(), entry.defaults(),
                null, null, Gesture.SINGLE, Gesture.SINGLE, null, null, null, entry.context()));
        }
        for (var entry : IpnKeys.entries()) {
            rows.add(new Row(entry.ref(), entry.name(), "Inventory Profiles Next", entry.current(), entry.defaults(),
                null, null, Gesture.SINGLE, Gesture.SINGLE, null, null, null, entry.context()));
        }
        return rows.stream().map(thirdParty::display).toList();
    }

    private void addScreenShortcutRow(List<Row> rows, String ref, String labelKey) {
        Shortcut defaults = SCREEN_DEFAULTS.get(ref);
        rows.add(new Row(ref, Translations.label(labelKey).getString(), erbiumCategory(),
            shortcut(ref, defaults), defaultShortcut(ref, defaults), null, null, Gesture.SINGLE));
    }

    private List<Row> kumaVirtualRows(boolean displayAll) {
        var mappings = displayAll ? KeyMappingMixin.erbium$all().values() : java.util.Arrays.asList(minecraft.options.keyMappings);
        List<Row> rows = new ArrayList<>();
        for (var entry : KumaKeys.virtualEntries(mappings)) {
            rows.add(new Row(entry.ref(), entry.name(), entry.category(), entry.shortcut(), entry.defaults(),
                null, null, KumaWheel.supports(entry) ? effectiveActionGesture(gesture(entry.ref()), entry.shortcut()) : Gesture.SINGLE,
                Gesture.SINGLE, null, null, entry, null));
        }
        return rows;
    }

    private List<Row> malilibRows() {
        List<Row> rows = new ArrayList<>();
        for (var entry : MaLiLibKeys.entries()) {
            Gesture conflictGesture = entry.trigger() == MaLiLibKeys.Trigger.RELEASE ? Gesture.HOLD : Gesture.SINGLE;
            Gesture selected = gesture(entry.ref());
            if (selected.isWheel() && MaLiLibWheel.supports(entry)) conflictGesture = selected;
            rows.add(new Row(entry.ref(), entry.name(), entry.category(), entry.shortcut(), entry.defaults(),
                null, null, conflictGesture, Gesture.SINGLE, entry, null, null, null));
        }
        return rows;
    }

    private List<Row> reiRows() {
        List<Row> rows = new ArrayList<>();
        for (var entry : ReiKeys.entries()) {
            rows.add(new Row(entry.ref(), entry.name(), entry.category(), entry.shortcut(), entry.defaults(),
                null, null, Gesture.SINGLE, Gesture.SINGLE, null, entry, null, null));
        }
        return rows;
    }

    List<Row> extraHiddenVanillaRows() {
        var visible = Set.copyOf(java.util.Arrays.asList(minecraft.options.keyMappings));
        List<Row> rows = new ArrayList<>();
        for (KeyMapping mapping : KeyMappingMixin.erbium$all().values().stream().distinct()
                .filter(m -> !visible.contains(m))
                .sorted(java.util.Comparator.comparing(KeyMapping::getName)).toList()) {
            rows.add(toVanillaRow(mapping, true));
        }
        return rows;
    }

    private List<Row> vanillaRows(boolean displayAll, boolean includeJeiModifiers) {
        List<Row> rows = new ArrayList<>();
        var mappings = java.util.Arrays.stream(minecraft.options.keyMappings);
        if (displayAll) {
            // OneConfig keeps mirrors in Options and removes them from Minecraft's global registry.
            mappings = java.util.stream.Stream.concat(KeyMappingMixin.erbium$all().values().stream(),
                mappings.filter(oneConfig::owns));
        }
        for (KeyMapping mapping : mappings.distinct()
                .sorted(java.util.Comparator.comparing(KeyMapping::getName)).toList()) {
            rows.add(toVanillaRow(mapping, includeJeiModifiers));
        }
        return rows;
    }

    private Set<KeyMapping> vanillaMinecraftMappings;

    boolean isVanillaMinecraftMapping(KeyMapping mapping) {
        if (mapping == null) return false;
        if (vanillaMinecraftMappings == null) vanillaMinecraftMappings = collectVanillaMappings(minecraft.options);
        return vanillaMinecraftMappings.contains(mapping);
    }

    private static Set<KeyMapping> collectVanillaMappings(net.minecraft.client.Options options) {
        Set<KeyMapping> result = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        if (options == null) return result;
        for (java.lang.reflect.Field field : net.minecraft.client.Options.class.getDeclaredFields()) {
            int modifiers = field.getModifiers();
            if (java.lang.reflect.Modifier.isStatic(modifiers)) continue;
            Class<?> type = field.getType();
            if (type != KeyMapping.class && type != KeyMapping[].class) continue;
            try {
                if (!java.lang.reflect.Modifier.isPublic(modifiers)) field.setAccessible(true);
                Object value = field.get(options);
                if (value == options.keyMappings) continue;
                if (value instanceof KeyMapping key) {
                    result.add(key);
                } else if (value instanceof KeyMapping[] array) {
                    for (KeyMapping key : array) {
                        if (key != null) result.add(key);
                    }
                }
            } catch (ReflectiveOperationException | RuntimeException ignored) {
            }
        }
        return result;
    }

    private Row toVanillaRow(KeyMapping mapping, boolean includeJeiModifiers) {
        String id = "minecraft:" + mapping.getName();
        Shortcut current;
        Shortcut defaults;
        boolean kumaManaged = KumaKeys.isManaged(mapping);
        if (kumaManaged) {
            current = KumaKeys.shortcut(mapping, false);
            defaults = KumaKeys.shortcut(mapping, true);
        } else {
            current = MuoniumCompat.effectiveNativeShortcut(mapping,
                ModernUiCompat.effectiveNativeShortcut(mapping, mappingShortcut(mapping, false)), false);
            defaults = MuoniumCompat.effectiveNativeShortcut(mapping,
                ModernUiCompat.effectiveNativeShortcut(mapping, mappingShortcut(mapping, true)), true);
        }
        //? if mc >= 1.21.9
        String categoryLabel = mapping.getCategory().label().getString();
        //? else
//?~         String categoryLabel = Component.translatable(mapping.getCategory()).getString();
        //? end
        if (!isVanillaMinecraftMapping(mapping) && KeyContexts.categoryId(mapping).startsWith("minecraft:")) {
            categoryLabel = Translations.label("mod_category", categoryLabel).getString();
        }
        if (nativeOnly(mapping)) {
            return new Row(id, Component.translatable(mapping.getName()).getString(), categoryLabel,
                effectiveVanillaShortcut(mapping), oneConfig.combo(mapping, true, defaults), null, mapping, Gesture.SINGLE, Gesture.SINGLE);
        }
        var shortcut = kumaManaged ? current : shortcut(id, current);
        return new Row(id, Component.translatable(mapping.getName()).getString(), categoryLabel,
            shortcut, defaultShortcut(id, defaults), null, mapping,
            effectiveVanillaGesture(mapping, gesture(id), shortcut), defaultGesture(id, Gesture.SINGLE));
    }

    String contextKey(Row row) {
        if (row.vanilla() != null) return row.vanilla().getName();
        if (row.ref().equals("manager")) return "erbium.open";
        if (row.ref().startsWith("external:")) return row.ref().substring("external:".length());
        if (row.ref().startsWith("remote:")) return row.ref().substring("remote:".length());
        return row.ref();
    }

    BindingConflict.Policy conflictPolicy(Row row) { return keyContexts.policy(contextKey(row)); }

    void refreshContexts() { keyContexts.refresh(); }

    KeyContexts.Resolved context(Row row) {
        if (isProfileWheel(row.ref())) return new KeyContexts.Resolved(KeyContext.of("IN_GAME"), null);
        if (isProfileShortcut(row.ref())) return new KeyContexts.Resolved(PROFILE_SHORTCUT_CONTEXT, null);
        if (row.ref().startsWith("erbium:")) return new KeyContexts.Resolved(ERBIUM_SCREEN_CONTEXT, null);
        if (row.ref().startsWith("remote:")) return keyContexts.resolveRemote(contextKey(row), row.remoteContext());
        if (row.malilib() != null) return new KeyContexts.Resolved(row.malilib().context(), null);
        if (row.ref().startsWith("ipn:") || row.ref().startsWith("emi:")) return new KeyContexts.Resolved(row.remoteContext(), null);
        if (row.rei() != null) return new KeyContexts.Resolved(row.rei().context(), null);
        if (row.kuma() != null) return new KeyContexts.Resolved(row.kuma().context(), null);
        return keyContexts.resolve(contextKey(row), row.vanilla());
    }

    boolean contextsConflict(KeyContexts.Resolved first, KeyContexts.Resolved second) {
        return keyContexts.conflicts(first, second, true);
    }

    private Shortcut mappingShortcut(KeyMapping mapping, boolean defaults) {
        String key = defaults ? mapping.getDefaultKey().getName() : oneConfig.nativeKey(mapping);
        if (key.equals(InputConstants.UNKNOWN.getName())) return null;
        key = switch (key) {
            case "key.amecs_mouse_inputs.scroll.up" -> "key.mouse.scroll.up";
            case "key.amecs_mouse_inputs.scroll.down" -> "key.mouse.scroll.down";
            case "key.amecs_mouse_inputs.scroll.left" -> "key.mouse.scroll.left";
            case "key.amecs_mouse_inputs.scroll.right" -> "key.mouse.scroll.right";
            default -> key;
        };
        Set<Modifier> modifiers = JeiKeys.modifiers(mapping, defaults);
        try {
            return key.equals(Shortcut.ESCAPE) && modifiers.isEmpty() ? null : AmecsKeys.display(mapping, new Shortcut(key, modifiers), defaults);
        } catch (IllegalArgumentException unsupportedNativeInput) {
            // Other mods can register inputs that Erbium cannot represent.
            return null;
        }
    }

    private Shortcut defaultShortcut(String id, Shortcut fallback) {
        String value = config.defaults().overrides().get(id);
        return value == null ? fallback : value.isEmpty() ? null : Shortcut.parse(value);
    }

    private Gesture defaultGesture(String id, Gesture fallback) {
        return config.defaults().gestures().getOrDefault(id, fallback);
    }

    private Shortcut liveShortcut(String id, Shortcut defaults) {
        return profileShortcuts.containsKey(id) ? config.profileShortcut(id) : shortcut(config.liveValues(), id, defaults);
    }

    private Shortcut shortcut(String id, Shortcut defaults) {
        return shortcut(config.values(), id, defaults);
    }

    private static Shortcut shortcut(ClientConfig.Values profile, String id, Shortcut defaults) {
        String override = profile.overrides().get(id);
        return override == null ? defaults : override.isEmpty() ? null : Shortcut.parse(override);
    }

    private Gesture liveGesture(String ref) { return liveGesture(ref, Gesture.SINGLE); }

    private Gesture liveGesture(String ref, Gesture fallback) {
        var gesture = config.liveValues().gestures().getOrDefault(ref, fallback);
        return gesture.isWheel() && ref.equals("manager") ? Gesture.SINGLE : gesture;
    }

    private Gesture gesture(String ref) {
        return gesture(ref, Gesture.SINGLE);
    }

    private Gesture gesture(String ref, Gesture fallback) {
        var gesture = config.values().gestures().getOrDefault(ref, fallback);
        return gesture.isWheel() && ref.equals("manager") ? Gesture.SINGLE : gesture;
    }

    boolean isKumaBinding(Row row) {
        return row.kuma() != null || KumaKeys.isManaged(row.vanilla());
    }

    boolean supportsKumaSubBindings(Row row) {
        if (row.kuma() != null) return KumaWheel.supports(row.kuma());
        if (row.vanilla() != null && KumaKeys.isManaged(row.vanilla())) return KumaWheel.supports(row.vanilla());
        return true;
    }

    void cycleGesture(Row row, int direction) throws IOException {
        if (isKumaBinding(row)) {
            if (supportsWheel(row)) saveGesture(row, row.gesture().isWheel() ? Gesture.SINGLE : Gesture.WHEEL);
            return;
        }
        Gesture[] uiCycle = supportsWheel(row)
            ? new Gesture[] { Gesture.SINGLE, Gesture.DOUBLE, Gesture.HOLD, Gesture.RELEASE, Gesture.CHANGE, Gesture.WHEEL }
            : new Gesture[] { Gesture.SINGLE, Gesture.DOUBLE, Gesture.HOLD, Gesture.RELEASE, Gesture.CHANGE };
        Gesture cur = row.gesture() == Gesture.WHEEL_DEFAULT ? Gesture.WHEEL : row.gesture();
        int idx = 0;
        for (int i = 0; i < uiCycle.length; i++) if (uiCycle[i] == cur) { idx = i; break; }
        saveGesture(row, uiCycle[Math.floorMod(idx + direction, uiCycle.length)]);
    }

    private boolean supportsVanillaWheel(KeyMapping mapping) {
        return !nativeOnly(mapping) && !mapping.getName().startsWith("key.debug.")
            && !KeyContexts.categoryId(mapping).equals("minecraft:debug")
            && (!KumaKeys.isManaged(mapping) || KumaWheel.supports(mapping))
            && (!oneConfig.manages(mapping) || oneConfig.dispatches(mapping));
    }

    boolean supportsWheel(Row row) {
        if (!InputDispatcher.supportsWheelShortcut(row.shortcut()) || row.hasFixedTrigger() || row.isReadOnly()) return false;
        if (row.malilib() != null) return MaLiLibWheel.supports(row.malilib());
        if (row.kuma() != null) return KumaWheel.supports(row.kuma());
        if (row.vanilla() != null) return supportsVanillaWheel(row.vanilla());
        return row.user() != null && row.user().action() != null
            || row.ref().startsWith("external:") || row.ref().startsWith("remote:");
    }

    private Gesture effectiveVanillaGesture(KeyMapping mapping, Gesture gesture, Shortcut shortcut) {
        if (nativeOnly(mapping) || mapping != null && mapping.getName().startsWith("key.debug.")) return Gesture.SINGLE;
        if (!gesture.isWheel()) return gesture;
        return supportsVanillaWheel(mapping) && InputDispatcher.supportsWheelShortcut(shortcut) ? gesture : Gesture.SINGLE;
    }

    private static Gesture effectiveActionGesture(Gesture gesture, Shortcut shortcut) {
        return gesture.isWheel() && !InputDispatcher.supportsWheelShortcut(shortcut) ? Gesture.SINGLE : gesture;
    }

    List<Row> wheelCandidates(Shortcut shortcut) {
        var bindings = new ArrayList<>(rows(true));
        bindings.addAll(remoteRows());
        boolean strict = conflictOptions().triggers().strictOrder();
        return bindings.stream()
            .filter(this::supportsWheel)
            .filter(row -> BindingConflict.sameShortcut(shortcut, row.shortcut(), strict))
            .toList();
    }

    boolean needsWheelWarning(Row row) {
        return row.gesture().isWheel() && row.vanilla() != null
            && !KumaKeys.isManaged(row.vanilla()) && !isVanillaMinecraftMapping(row.vanilla());
    }

    void groupInWheel(Shortcut shortcut) throws IOException {
        var current = config.values();
        var gestures = new LinkedHashMap<>(current.gestures());
        var serverRows = new ArrayList<Row>();
        for (var row : wheelCandidates(shortcut)) {
            if (row.gesture().isWheel()) continue;
            if (row.ref().startsWith("remote:")) serverRows.add(row);
            else putGesture(gestures, row, Gesture.WHEEL);
        }
        boolean localChanged = !gestures.equals(current.gestures());
        if (localChanged) {
            config.save(new ClientConfig.Values(current.manager(), current.users(), current.overrides(), gestures, current.conflicts(), current.extras()));
        }
        try {
            if (!serverRows.isEmpty()) remote.addToWheel(serverRows);
        } finally {
            if (localChanged || !serverRows.isEmpty()) resetBindings();
        }
    }

    private void putGesture(Map<String, Gesture> gestures, Row row, Gesture target) {
        if (target == row.defaultGesture() && !config.defaults().gestures().containsKey(row.ref())) gestures.remove(row.ref());
        else gestures.put(row.ref(), target);
    }

    void saveGesture(Row row, Gesture target) throws IOException {
        if (nativeOnly(row.vanilla()) || row.hasFixedTrigger()) return;
        if (target.isWheel() && !supportsWheel(row)) return;
        if (row.ref().startsWith("remote:")) {
            remote.editGesture(row.ref().substring("remote:".length()), target, row.defaultGesture());
            resetBindings();
            return;
        }
        if (row.malilib() != null && !target.isWheel()) target = Gesture.SINGLE;
        if (row.rei() != null || row.ref().startsWith("ipn:")) return;
        if ((row.kuma() != null || KumaKeys.isManaged(row.vanilla())) && !target.isWheel()) target = Gesture.SINGLE;
        var current = config.values();
        var gestures = new LinkedHashMap<>(current.gestures());
        putGesture(gestures, row, target);
        config.save(new ClientConfig.Values(current.manager(), current.users(), current.overrides(), gestures, current.conflicts(), current.extras()));
        resetBindings();
    }

    void setWheelDefault(Row row, List<Row> sameShortcutWheelRows, boolean makeDefault) throws IOException {
        if (makeDefault) {
            if (isProfileWheel(row.ref())) return;
            if (!profileWheelShortTarget().isEmpty() && BindingConflict.sameShortcut(row.shortcut(),
                    config.profileShortcut(PROFILE_WHEEL_REF), conflictOptions().triggers().strictOrder())) {
                setProfileWheelShortTarget("");
            }
            for (Row other : sameShortcutWheelRows) {
                if (!isProfileWheel(other.ref()) && !other.ref().equals(row.ref()) && other.gesture() == Gesture.WHEEL_DEFAULT) {
                    saveGesture(other, Gesture.WHEEL);
                }
            }
            saveGesture(row, Gesture.WHEEL_DEFAULT);
        } else {
            saveGesture(row, Gesture.WHEEL);
        }
    }

    private static String profileShortcutPath(ProfileLibrary.Card card) {
        return "switch/" + java.util.HexFormat.of().formatHex(card.id().getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    static String profileShortcutRef(ProfileLibrary.Card card) {
        return "external:" + PROFILE_SHORTCUT_OWNER + ":" + profileShortcutPath(card);
    }

    static boolean isProfileShortcut(String ref) { return ref.startsWith(PROFILE_SHORTCUT_PREFIX); }

    static boolean isProfileWheel(String ref) { return PROFILE_WHEEL_REF.equals(ref); }

    String profileWheelShortTarget() {
        String target = config.profileWheelShortTarget();
        if (target.isEmpty()) return "";
        return profileShortcuts.values().stream()
            .map(ProfileShortcut::card)
            .anyMatch(card -> card.inWheel() && card.id().equals(target)) ? target : "";
    }

    void setProfileWheelShortTarget(String profileId) throws IOException {
        if (!profileId.isEmpty()) {
            Shortcut shortcut = config.profileShortcut(PROFILE_WHEEL_REF);
            if (!InputDispatcher.supportsWheelShortcut(shortcut)) return;
            boolean strict = conflictOptions().triggers().strictOrder();
            List<Row> candidates = new ArrayList<>(rows(true));
            candidates.addAll(remoteRows());
            for (Row other : candidates) {
                if (!isProfileWheel(other.ref()) && other.gesture() == Gesture.WHEEL_DEFAULT
                        && BindingConflict.sameShortcut(shortcut, other.shortcut(), strict)) {
                    saveGesture(other, Gesture.WHEEL);
                }
            }
        }
        config.setProfileWheelShortTarget(profileId);
        indexedConfig = null;
        resetBindings();
    }

    int profileWheelHoldMs() { return config.profileWheelHoldMs(); }

    int wheelHoldMs(List<Row> group) {
        return group.stream().mapToInt(row -> isProfileWheel(row.ref()) ? profileWheelHoldMs() : bindingHoldMs(row.ref()))
            .filter(ms -> ms > 0).min().orElse(-1);
    }

    void setWheelHoldMs(List<Row> group, int ms) throws IOException {
        var refs = group.stream().map(Row::ref).filter(ref -> !isProfileWheel(ref)).toList();
        var current = config.values();
        if (!refs.isEmpty()) config.save(current.withExtras(current.extras().withHoldMs(refs, ms)));
        if (group.stream().anyMatch(row -> isProfileWheel(row.ref()))) config.setProfileWheelHoldMs(ms);
        indexedConfig = null;
        resetBindings();
    }

    void resetProfileWheelAdvanced() throws IOException {
        config.setProfileWheelShortTarget("");
        indexedConfig = null;
        resetBindings();
    }

    List<ProfileLibrary.Card> allProfileCards() {
        try {
            return profiles.cards();
        } catch (IOException | IllegalArgumentException failure) {
            ErbiumLog.warn("Could not read Erbium profiles", failure);
            return List.of();
        }
    }

    List<ProfileLibrary.Card> wheelProfileCards() {
        return allProfileCards().stream().filter(ProfileLibrary.Card::inWheel).toList();
    }

    private void switchProfileInGame(ProfileLibrary.Card target) {
        if (target == null || !minecraft.isWindowActive() || currentScreen() != null || minecraft.player == null) return;
        if (target.id().equals(activeProfile())) {
            showProfileShortcutToast(target, Translations.label("profiles.already_active"), false);
            return;
        }
        try {
            activateProfile(target);
            showProfileShortcutToast(target, Translations.label("profiles.switched_to"), false);
        } catch (IOException | IllegalArgumentException failure) {
            showProfileShortcutToast(target, Translations.label("profiles.switch_failed"), true);
            ErbiumLog.warn("Could not switch Erbium profile to " + target.id(), failure);
        }
    }

    private void executeProfileWheelShortPress() {
        if (!minecraft.isWindowActive() || currentScreen() != null || minecraft.player == null) return;
        String targetId = profileWheelShortTarget();
        if (targetId.isEmpty()) return;
        wheelProfileCards().stream()
            .filter(c -> c.id().equals(targetId))
            .findFirst()
            .ifPresent(this::switchProfileInGame);
    }

    private void reloadProfileShortcuts() {
        try {
            syncProfileShortcuts(profiles.cards());
        } catch (IOException | IllegalArgumentException failure) {
            ErbiumLog.warn("Could not load Erbium profile shortcuts", failure);
        }
    }

    void syncProfileShortcuts(List<ProfileLibrary.Card> cards) {
        var current = new LinkedHashMap<String, ProfileShortcut>();
        for (var card : cards) {
            String ref = profileShortcutRef(card);
            var existing = profileShortcuts.remove(ref);
            if (existing != null) {
                current.put(ref, new ProfileShortcut(card, existing.handle()));
                continue;
            }
            var registration = Api.registerKey(this, PROFILE_SHORTCUT_OWNER, profileShortcutPath(card),
                "erbium.profiles.bind_shortcut", PROFILE_SHORTCUT_CATEGORY_KEY, null, Erbium.Trigger.SINGLE);
            if (registration.binding() != null) current.put(ref, new ProfileShortcut(card, registration.binding()));
        }
        profileShortcuts.forEach((ref, binding) -> {
            profilePresses.cancel(ref);
            binding.handle().close();
        });
        boolean changed = !profileShortcuts.equals(current);
        profileShortcuts.clear();
        profileShortcuts.putAll(current);
        if (changed) indexedConfig = null;
    }

    private void handleProfileShortcuts() {
        var ref = profilePresses.poll();
        if (ref == null) return;
        var profile = profileShortcuts.get(ref);
        if (profile == null || !minecraft.isWindowActive()) return;
        var target = profile.card();
        Screen active = currentScreen();
        if (active instanceof ErbiumScreen menu) {
            if (menu.acceptsProfileShortcuts()) menu.switchProfile(target);
            return;
        }
        if (active != null || minecraft.player == null) return;
        switchProfileInGame(target);
    }

    private void showProfileShortcutToast(ProfileLibrary.Card target, Component status, boolean failed) {
        ErbiumToast.show(minecraft, ErbiumToast.profileSwitch(target, status, failed));
    }

    String activeProfile() { return config.activeProfile(); }

    void snapshotProfile() throws IOException {
        if (config.saveThirdParty() && !config.usingDefaultProfile()) thirdParty.captureProfile(config.profileDirectory(false), rows(true));
    }

    void resetProfileToDefaults(ProfileLibrary.Card card) throws IOException {
        if (card.isDefault()) {
            config.resetDefaultProfile();
            thirdParty.resetDefaultProfile();
            if (config.usingDefaultProfile()) {
                if (config.saveThirdParty()) thirdParty.switchProfile(config.profileDirectory(false), rows(true));
                applyLiveProfile();
            } else resetBindings();
            return;
        }
        replaceProfileWithDefaults(card.id());
    }

    private void replaceProfileWithDefaults(String id) throws IOException {
        var folder = profiles.directory(id);
        if (config.saveThirdParty()) thirdParty.copyDefaultsToProfile(folder);
        config.resetProfileToDefaults(id);
        if (!id.equals(config.activeProfile())) return;
        if (config.saveThirdParty()) thirdParty.switchProfile(folder, rows(true));
        applyLiveProfile();
    }

    void resetProfileToBuiltInDefaults(ProfileLibrary.Card card) throws IOException {
        if (card.isDefault()) {
            resetProfileToDefaults(card);
            return;
        }
        var folder = profiles.directory(card.id());
        if (config.saveThirdParty()) thirdParty.clearProfile(folder);
        config.resetProfileToBuiltInDefaults(card.id());
        if (!card.id().equals(config.activeProfile())) return;
        if (config.saveThirdParty()) thirdParty.switchProfile(folder, rows(true));
        applyLiveProfile();
    }

    void activateProfile(ProfileLibrary.Card card) throws IOException {
        if (card.id().equals(config.activeProfile())) return;
        snapshotProfile();
        String previous = config.activeProfile();
        var previousBindings = config.liveValues();
        config.activateProfile(card.id());
        try {
            thirdParty.switchProfile(config.profileDirectory(false), rows(true));
        } catch (IOException | IllegalArgumentException failure) {
            try {
                config.activateProfile(previous);
                if (config.saveThirdParty()) thirdParty.switchProfile(config.profileDirectory(false), rows(true));
            } catch (IOException | IllegalArgumentException rollback) {
                failure.addSuppressed(rollback);
            }
            throw failure;
        }
        previousActiveProfile = previous;
        applyLiveProfile();
        // The new profile filters vanilla releases for mappings it takes over.
        for (KeyMapping mapping : KeyMappingMixin.erbium$all().values()) {
            if (isCustomVanilla(mapping) && !isCustomVanilla(mapping, previousBindings) && mapping.isDown()) {
                mapping.setDown(false);
            }
        }
    }

    private void applyLiveProfile() {
        applyTiming(config.liveValues().conflicts());
        resetBindings();
    }

    boolean defaultChangesPending() { return config.defaultChangesPending(); }
    boolean saveThirdParty() { return config.saveThirdParty(); }
    void setSaveThirdParty(boolean value) throws IOException { config.setSaveThirdParty(value); }
    boolean rememberCategoryCollapse() { return config.rememberCategoryCollapse(); }
    void setRememberCategoryCollapse(boolean value) throws IOException { config.setRememberCategoryCollapse(value); }

    boolean hasAchievement(String id) { return userData.hasAchievement(id); }
    String achievementUnlockedAt(String id) { return userData.achievementUnlockedAt(id); }
    int unlockedAchievementCount() { return userData.unlockedAchievementCount(); }
    boolean hasTheme(String id) { return userData.hasTheme(id); }
    int unlockedThemeCount() { return userData.unlockedThemeCount(); }

    ErbiumTheme activeTheme() {
        String id = config.selectedTheme();
        return hasTheme(id) ? ErbiumThemes.byId(id) : ErbiumThemes.defaultTheme();
    }

    void selectTheme(String id) throws IOException {
        if (!hasTheme(id)) return;
        config.setSelectedTheme(id);
    }

    ClientConfig.SidebarIcons sidebarIcons() { return config.sidebarIcons(); }
    void setSidebarIcons(ClientConfig.SidebarIcons mode) throws IOException { config.setSidebarIcons(mode); }

    boolean thickScrollbars() { return config.thickScrollbars(); }
    void setThickScrollbars(boolean value) throws IOException { config.setThickScrollbars(value); }

    boolean autoHideScrollbars() { return config.autoHideScrollbars(); }
    void setAutoHideScrollbars(boolean value) throws IOException { config.setAutoHideScrollbars(value); }

    List<ErbiumTheme> orderedUnlockedThemes() {
        List<ErbiumTheme> unlocked = new ArrayList<>();
        for (ErbiumTheme t : ErbiumThemes.all()) {
            if (hasTheme(t.id())) unlocked.add(t);
        }
        List<String> order = config.themeOrder();
        if (order.isEmpty()) return List.copyOf(unlocked);
        Map<String, Integer> rank = new HashMap<>();
        for (int i = 0; i < order.size(); i++) rank.put(order.get(i), i);
        unlocked.sort((a, b) -> {
            int ra = rank.getOrDefault(a.id(), Integer.MAX_VALUE);
            int rb = rank.getOrDefault(b.id(), Integer.MAX_VALUE);
            if (ra != rb) return Integer.compare(ra, rb);
            return Integer.compare(ErbiumThemes.all().indexOf(a), ErbiumThemes.all().indexOf(b));
        });
        return List.copyOf(unlocked);
    }

    void saveThemeOrder(List<String> ids) throws IOException { config.saveThemeOrder(ids); }

    boolean themeEffectEnabled(String themeId, String effectKey) {
        return config.themeEffectEnabled(themeId, effectKey);
    }

    void setThemeEffectEnabled(String themeId, String effectKey, boolean value) throws IOException {
        config.setThemeEffectEnabled(themeId, effectKey, value);
    }

    io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.SeasonsConfig seasonsConfig() {
        return config.seasonsConfig();
    }

    void saveSeasonsConfig(io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.SeasonsConfig cfg) throws IOException {
        config.saveSeasonsConfig(cfg);
        io.github.zct_studio.erbium.client.themes.ErbiumSeasonsTheme.setConfig(config.seasonsConfig());
    }
    boolean tooltipShowBindings() { return config.tooltipShowBindings(); }
    void setTooltipShowBindings(boolean value) throws IOException { config.setTooltipShowBindings(value); }
    ErbiumIcons icons() { return icons; }
    String wheelIcon(String ref) { return config.wheelIcon(ref); }
    void setWheelIcon(String ref, String iconId) throws IOException { config.setWheelIcon(ref, iconId); }
    String wheelName(String ref) { return config.wheelName(ref); }
    void setWheelName(String ref, String name) throws IOException { config.setWheelName(ref, name); }
    int wheelOrder(String ref) { return config.wheelOrder(ref); }
    void swapWheelOrder(List<Row> group, int idxA, int idxB) throws IOException {
        if (idxA < 0 || idxB < 0 || idxA >= group.size() || idxB >= group.size() || idxA == idxB) return;
        List<Row> ordered = new ArrayList<>(group);
        Row tmp = ordered.get(idxA);
        ordered.set(idxA, ordered.get(idxB));
        ordered.set(idxB, tmp);
        for (int i = 0; i < ordered.size(); i++) {
            config.setWheelOrder(ordered.get(i).ref(), i);
        }
    }
    int bindingDoubleMs(String ref) { return config.bindingDoubleMs(ref); }
    void setBindingDoubleMs(String ref, int ms) throws IOException {
        config.setBindingDoubleMs(ref, ms);
        settingsRevision++;
        resetBindings();
    }
    int bindingHoldMs(String ref) { return config.bindingHoldMs(ref); }
    void setBindingHoldMs(String ref, int ms) throws IOException {
        config.setBindingHoldMs(ref, ms);
        settingsRevision++;
        resetBindings();
    }
    List<ClientConfig.SubBinding> subBindings(String ref) {
        return nativeRefs.contains(ref) ? List.of() : config.subBindings(ref);
    }
    void setSubBindings(String ref, List<ClientConfig.SubBinding> subs) throws IOException {
        config.setSubBindings(ref, subs);
        settingsRevision++;
        resetBindings();
    }
    void restoreBindingExtras(String ref) throws IOException {
        var current = config.values();
        var next = current.extras().restore(ref, config.defaults().extras());
        if (!next.equals(current.extras())) {
            config.save(current.withExtras(next));
            settingsRevision++;
            resetBindings();
        }
    }

    boolean shortcutDiffersFromDefaults(Row row) {
        if (row == null || row.isReadOnly() || row.user() != null) return false;
        boolean strict = conflictOptions().triggers().strictOrder();
        return !BindingConflict.sameShortcut(row.shortcut(), row.defaults(), strict);
    }

    void resetShortcutOnly(Row row) throws IOException {
        if (row != null && nativeOnly(row.vanilla())) {
            saveNativeKey(row, row.defaults());
            return;
        }
        if (row == null || row.isReadOnly() || row.user() != null) return;
        if (row.ref().startsWith("remote:")) {
            remote.resetShortcutOnly(row.ref().substring("remote:".length()));
            resetBindings();
            return;
        }
        if (isProfileShortcut(row.ref()) || isProfileWheel(row.ref())) {
            config.saveProfileShortcut(row.ref(), row.defaults());
            indexedConfig = null;
            resetBindings();
            return;
        }
        if (ThirdPartyProfiles.handles(row)) {
            thirdParty.resetShortcutOnly(row);
            resetBindings();
            return;
        }
        var current = config.values();
        Shortcut manager = current.manager();
        Map<String, String> overrides = new LinkedHashMap<>(current.overrides());
        if (row.ref().equals("manager")) {
            manager = config.defaults().manager();
        } else {
            String profileValue = config.defaults().overrides().get(row.ref());
            if (profileValue == null) overrides.remove(row.ref());
            else overrides.put(row.ref(), profileValue);
            if (row.vanilla() != null && profileValue == null && !oneConfig.manages(row.vanilla())) {
                row.vanilla().setKey(row.vanilla().getDefaultKey());
                KeyMapping.resetMapping();
                minecraft.options.save();
            }
        }
        config.save(new ClientConfig.Values(manager, current.users(), overrides, current.gestures(), current.conflicts(), current.extras()));
        resetBindings();
    }

    boolean hasModifiedNativeAdvanced(Row row) {
        if (row == null) return false;
        return row.gesture() != row.defaultGesture()
            || config.values().extras().differsAdvancedFor(row.ref(), config.defaults().extras());
    }

    void resetNativeAdvancedSettings(Row row) throws IOException {
        if (row == null) return;
        if (row.ref().startsWith("remote:")) {
            remote.editGesture(row.ref().substring("remote:".length()), row.defaultGesture(), row.defaultGesture());
            var current = config.values();
            var nextExtras = current.extras().restoreAdvanced(row.ref(), config.defaults().extras());
            if (!nextExtras.equals(current.extras())) config.save(current.withExtras(nextExtras));
            settingsRevision++;
            resetBindings();
            return;
        }
        var current = config.values();
        var gestures = new LinkedHashMap<>(current.gestures());
        restoreGesture(gestures, row.ref());
        var nextExtras = current.extras().restoreAdvanced(row.ref(), config.defaults().extras());
        config.save(new ClientConfig.Values(current.manager(), current.users(), current.overrides(),
            gestures, current.conflicts(), nextExtras));
        settingsRevision++;
        resetBindings();
    }
    Map<String, List<ClientConfig.SubBinding>> allSubBindings() { return config.allSubBindings(); }
    public boolean isWheelOpen() { return wheelOverlay.isOpen(); }
    public void wheelMouseMove(double dx, double dy) { wheelOverlay.onMouseMove(dx, dy); }

    public boolean wheelMouseButton(String key, int action) {
        if (action == InputConstants.RELEASE) {
            return wheelConsumedButtons.remove(key);
        }
        if (action == InputConstants.PRESS && wheelOverlay.isOpen()) {
            if ("key.mouse.left".equals(key)) {
                wheelConsumedButtons.add(key);
                dispatcher.commitOpenWheel();
                return true;
            }
            if ("key.mouse.right".equals(key)) {
                wheelConsumedButtons.add(key);
                dispatcher.cancelOpenWheel();
                return true;
            }
        }
        return false;
    }
    boolean isShiftDown() {
        return isKeyPhysicallyDown("key.keyboard.left.shift") || isKeyPhysicallyDown("key.keyboard.right.shift");
    }
//? if mc >= 26
    public void renderWheelHud(GuiGraphicsExtractor g) { wheelOverlay.render(g, this); }
//? else
//?~     public void renderWheelHud(GuiGraphics g) { wheelOverlay.render(g, this); }
//? end
    String contributorDisplayName() { return ErbiumContributors.currentDisplayName(minecraft); }

    boolean unlockAchievement(ErbiumAchievement achievement) {
        if (achievement == null) return false;
        java.time.Instant now = java.time.Instant.now();
        boolean isTimeTravel = ErbiumAchievements.TIME_TRAVEL.id().equals(achievement.id());
        java.time.Instant previousLatest = isTimeTravel
            ? null : userData.latestAchievementTimeExcluding(ErbiumAchievements.TIME_TRAVEL.id());
        if (!userData.recordAchievement(achievement.id(), now)) return false;
        ErbiumToast.show(minecraft, ErbiumToast.achievement(achievement, this));
        if (achievement.unlocksThemeId() != null) {
            ErbiumTheme theme = ErbiumThemes.byId(achievement.unlocksThemeId());
            if (theme.id().equals(achievement.unlocksThemeId()) && userData.recordTheme(theme.id())) {
                ErbiumToast.show(minecraft, ErbiumToast.theme(theme));
            }
        }
        if (!isTimeTravel && previousLatest != null && now.isBefore(previousLatest)) {
            unlockAchievement(ErbiumAchievements.TIME_TRAVEL);
        }
        return true;
    }

    private void checkSeasonalAchievements() {
        if (seasonalAchievementsChecked) return;
        seasonalAchievementsChecked = true;
        ErbiumAchievements.checkStartup(this);
    }

    private boolean hasAnyBoundKey(String targetKey) {
        var values = config.liveValues();
        if (values.manager() != null && values.manager().keys().contains(targetKey)) return true;
        for (var user : values.users()) {
            if (user.shortcut() != null && user.shortcut().keys().contains(targetKey)) return true;
        }
        for (String raw : values.overrides().values()) {
            if (raw != null && raw.contains(targetKey)) {
                try {
                    if (Shortcut.parse(raw).keys().contains(targetKey)) return true;
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        for (KeyMapping mapping : KeyMappingMixin.erbium$all().values()) {
            String ref = "minecraft:" + mapping.getName();
            if (values.overrides().containsKey(ref)) continue;
            Shortcut current = KumaKeys.isManaged(mapping)
                ? KumaKeys.shortcut(mapping, false)
                : mappingShortcut(mapping, false);
            if (current != null && current.keys().contains(targetKey)) return true;
        }
        for (String ref : profileShortcuts.keySet()) {
            Shortcut sc = config.profileShortcut(ref);
            if (sc != null && sc.keys().contains(targetKey)) return true;
        }
        for (var def : remote.definitions()) {
            if (!remote.selected(def.key())) continue;
            Shortcut sc = remote.shortcut(def);
            if (sc != null && sc.keys().contains(targetKey)) return true;
        }
        return false;
    }

    boolean categoryCollapsed(String id, boolean defaultValue) { return config.categoryCollapsed(id, defaultValue); }
    void saveCategoryCollapsed(String id, boolean collapsed) throws IOException {
        config.saveCategoryCollapsed(id, collapsed);
    }

    void syncDefaultToUser() throws IOException {
        if (config.usingDefaultProfile()) config.flushProfile();
        replaceProfileWithDefaults(ProfileLibrary.USER);
        config.acknowledgeDefaultChanges();
    }

    void syncDefaultToCurrent() throws IOException {
        String target = config.activeProfile();
        if (target.equals(ProfileLibrary.DEFAULT)) return;
        replaceProfileWithDefaults(target);
        config.acknowledgeDefaultChanges();
    }

    void saveDefaultOnly() throws IOException {
        config.flushProfile();
        config.acknowledgeDefaultChanges();
    }

    boolean differsFromDefaults(Row row) {
        if (nativeOnly(row.vanilla())) return !java.util.Objects.equals(row.shortcut(), row.defaults());
        if (isProfileWheel(row.ref())) {
            return row.shortcut() != null || !profileWheelShortTarget().isEmpty() || profileWheelHoldMs() > 0;
        }
        if (!row.isReadOnly() && config.values().extras().differsFor(row.ref(), config.defaults().extras())) return true;
        if (row.malilib() != null || row.kuma() != null || KumaKeys.isManaged(row.vanilla())) {
            var defaultMode = config.defaults().gestures().getOrDefault(row.ref(), Gesture.SINGLE);
            if (defaultMode.isWheel() ? row.gesture() != defaultMode : row.gesture().isWheel()) return true;
        }
        return ThirdPartyProfiles.handles(row) ? thirdParty.differs(row)
            : row.differsFromDefaults(conflictOptions().triggers().strictOrder());
    }

    private final OneConfigCompat oneConfig = new OneConfigCompat();

    boolean isOneConfig(KeyMapping mapping) {
        return mapping != null && (oneConfig.owns(mapping) || KeyContexts.categoryId(mapping).startsWith("oneconfig:"));
    }
    private boolean initializedThirdParty;

    private final NativeBindings nativeBindings = new NativeBindings();
    private KeyMapping[] nativeMappings;
    private ClientConfig.Values nativeProfile;
    private final Set<String> nativeRefs = new HashSet<>();

    public void nativeOptionsSave(boolean entering) {
        if (entering && !nativeRefs.isEmpty() && currentScreen() instanceof KeyBindsScreen) {
            var edits = nativeBindings.edits();
            if (!edits.isEmpty()) {
                var values = config.values();
                var overrides = new LinkedHashMap<>(values.overrides());
                overrides.putAll(edits);
                try {
                    config.save(new ClientConfig.Values(values.manager(), values.users(), overrides,
                        values.gestures(), values.conflicts(), values.extras()));
                    syncNativeBindings(config.liveValues());
                } catch (IOException failure) {
                    ErbiumLog.warn("Could not save vanilla controls in the current profile", failure);
                }
            }
        }
        nativeBindings.optionsSave(entering);
    }

    public boolean nativeOnly(KeyMapping mapping) {
        return mapping != null && (nativeBindings.contains(mapping) || oneConfig.hasNativeBridge(mapping));
    }

    public boolean protectsFromOneConfig(KeyMapping mapping) {
        if (mapping == null || nativeOnly(mapping) || isOneConfig(mapping)) return false;
        return eligibleForNative(mapping) || isCustomVanilla(mapping);
    }

    void setNativeCategory(String id, boolean enabled) throws IOException {
        var values = config.values();
        var categories = new java.util.LinkedHashSet<>(values.extras().nativeCategories());
        if (enabled ? !categories.add(id) : !categories.remove(id)) return;
        config.save(values.withExtras(values.extras().withNativeCategories(categories)));
        resetBindings();
    }

    private boolean eligibleForNative(KeyMapping mapping) {
        if (oneConfig.owns(mapping) || oneConfig.manages(mapping) || KumaKeys.isManaged(mapping)) return false;
        if (isVanillaMinecraftMapping(mapping)) return true;
        String name = mapping.getName().toLowerCase(java.util.Locale.ROOT);
        String category = KeyContexts.categoryId(mapping).toLowerCase(java.util.Locale.ROOT);
        String type = mapping.getClass().getName().toLowerCase(java.util.Locale.ROOT);
        for (String id : List.of("rei", "roughlyenoughitems", "emi", "ipn", "inventoryprofilesnext",
                "malilib", "mafglib", "oneconfig", "kuma")) {
            if (name.startsWith("key." + id + ".") || name.startsWith(id + ".")
                    || category.startsWith(id + ":") || category.equals("key.categories." + id)
                    || type.contains("." + id + ".")) return false;
        }
        return !name.startsWith("key.debug.");
    }

    String nativeCategoryId(Row row) {
        return row.vanilla() == null ? null : nativeCategoryId(row.vanilla());
    }

    private String nativeCategoryId(KeyMapping mapping) {
        if (!eligibleForNative(mapping)) return null;
        String id = KeyContexts.categoryId(mapping);
        // The UI separates mod bindings registered under a Minecraft category.
        return id.startsWith("minecraft:") && !isVanillaMinecraftMapping(mapping) ? "mod/" + id : id;
    }

    private void saveNativeKey(Row row, Shortcut shortcut) throws IOException {
        Shortcut normalized = oneConfig.hasNativeBridge(row.vanilla())
            ? OneConfigCompat.normalize(shortcut) : NativeBindings.normalize(row.vanilla(), shortcut);
        if (shortcut != null && normalized == null) {
            throw new IllegalArgumentException(Translations.label("compat.single").getString());
        }
        if (normalized != null) normalized.keys().forEach(ClientErbium::validateBindingKey);
        var values = config.values();
        var overrides = new LinkedHashMap<>(values.overrides());
        overrides.put(row.ref(), normalized == null ? "" : normalized.toString());
        config.save(new ClientConfig.Values(values.manager(), values.users(), overrides, values.gestures(),
            values.conflicts(), values.extras()));
        resetBindings();
    }

    private void syncNativeBindings(ClientConfig.Values values) {
        var mappings = minecraft.options.keyMappings;
        if (nativeMappings == mappings && nativeProfile != null
                && (nativeProfile == values || nativeProfile.extras().nativeCategories().equals(values.extras().nativeCategories())
                    && nativeProfile.overrides().equals(values.overrides()))) {
            nativeProfile = values;
            return;
        }
        var categories = values.extras().nativeCategories();
        Map<KeyMapping, String> selected = new java.util.IdentityHashMap<>();
        nativeRefs.clear();
        if (!categories.isEmpty()) {
            for (var mapping : mappings) {
                String id = nativeCategoryId(mapping);
                if (id == null || !categories.contains(id)) continue;
                selected.put(mapping, values.overrides().get("minecraft:" + mapping.getName()));
            }
        }
        nativeBindings.sync(selected);
        for (var mapping : mappings) {
            if (nativeOnly(mapping)) nativeRefs.add("minecraft:" + mapping.getName());
        }
        nativeProfile = values;
        nativeMappings = mappings;
        invalidateInputIndex();
    }

    private void syncOneConfig() {
        var values = config.liveValues();
        if (oneConfig.sync(minecraft.options.keyMappings, values.overrides(), values.gestures())) {
            nativeMappings = null;
            invalidateInputIndex();
        }
        syncNativeBindings(values);
    }

    private void initializeThirdParty() {
        if (initializedThirdParty) return;
        initializedThirdParty = true;
        MuoniumCompat.patchDispatch();
        try {
            if (config.initializeThirdParty()) {
                thirdParty.restore(rows(true), true);
                config.initializedThirdParty();
            } else if (config.saveThirdParty()) {
                thirdParty.applyUserProfile(() -> rows(true));
            }
            resetBindings();
        } catch (IOException | IllegalArgumentException e) {
            ErbiumLog.warn("Could not apply Erbium's third-party profile", e);
        }
    }

    void resetThirdParty() throws IOException {
        thirdParty.restore(rows(true), false);
        resetBindings();
    }

    ClientConfig.ConflictOptions conflictOptions() { return config.values().conflicts(); }

    private void applyTiming(ClientConfig.ConflictOptions options) {
        var timing = options.triggers();
        for (var input : List.of(managerDispatcher, dispatcher)) {
            input.setHoldMs(options.holdMs());
            input.setTiming(timing.chordMs(), timing.doubleMs(), timing.preferLonger(), timing.strictOrder());
        }
    }

    void saveConflictOptions(ClientConfig.ConflictOptions options) throws IOException {
        var current = config.values();
        config.save(new ClientConfig.Values(current.manager(), current.users(), current.overrides(), current.gestures(), options, current.extras()));
        applyTiming(options);
    }

    void saveHoldThreshold(int value, java.util.function.Consumer<IOException> onFailure) {
        var current = config.values();
        config.saveSettingsAsync(new ClientConfig.Values(current.manager(), current.users(), current.overrides(),
            current.gestures(), current.conflicts().withHoldMs(value), current.extras()), error -> minecraft.execute(() -> onFailure.accept(error)));
        managerDispatcher.setHoldMs(value);
        dispatcher.setHoldMs(value);
    }

    void resetKeybindingsOnly() throws IOException {
        var current = config.values();
        var defaults = config.defaults();
        var overrides = new LinkedHashMap<>(defaults.overrides());
        boolean changed = false;
        for (KeyMapping mapping : KeyMappingMixin.erbium$all().values()) {
            if (oneConfig.owns(mapping) || KumaKeys.isManaged(mapping) || !isVanillaMinecraftMapping(mapping)) continue;
            if (nativeOnly(mapping)) {
                // Preserve options.txt even when reset exits native mode and restores its original key.
                if (!nativeBindings.originalIsDefault(mapping)) {
                    Shortcut shortcut = mappingShortcut(mapping, true);
                    overrides.putIfAbsent("minecraft:" + mapping.getName(), shortcut == null ? "" : shortcut.toString());
                }
                continue;
            }
            mapping.setKey(mapping.getDefaultKey());
            changed = true;
        }
        if (changed) {
            KeyMapping.resetMapping();
            minecraft.options.save();
        }
        config.save(new ClientConfig.Values(defaults.manager(),
            config.hasDefaultProfile() && !config.usingDefaultProfile() ? defaults.users() : current.users(),
            overrides, defaults.gestures(), current.conflicts(), defaults.extras()));
        resetBindings();
    }

    void resetSettingsOnly() throws IOException {
        var current = config.values();
        config.save(new ClientConfig.Values(current.manager(), current.users(),
            current.overrides(), current.gestures(), config.defaults().conflicts(), current.extras()));
        applyTiming(config.values().conflicts());
        resetBindings();
    }

    String addCustom(BindingKind kind, String category) throws IOException {
        var current = config.values();
        var users = new ArrayList<>(current.users());
        UUID id = UUID.randomUUID();
        users.add(new ClientConfig.UserBinding(id, "", category, null, kind, ""));
        config.save(new ClientConfig.Values(current.manager(), users, current.overrides(), current.gestures(), current.conflicts(), current.extras()));
        return "user:" + id;
    }

    private void restoreGesture(Map<String, Gesture> gestures, String ref) {
        Gesture value = config.defaults().gestures().get(ref);
        if (value == null) gestures.remove(ref);
        else gestures.put(ref, value);
    }

    void save(Row row, String name, String category, Shortcut shortcut, String expression,
              boolean delete, boolean restoreDefault) throws IOException {
        save(row, name, category, shortcut, expression, delete, restoreDefault, true);
    }

    void save(Row row, String name, String category, Shortcut shortcut, String expression,
              boolean delete, boolean restoreDefault, boolean includeSubs) throws IOException {
        var current = config.values();
        List<ClientConfig.UserBinding> users = new ArrayList<>(current.users());
        Map<String, String> overrides = new LinkedHashMap<>(current.overrides());
        var gestures = new LinkedHashMap<>(current.gestures());
        ClientConfig.BindingExtras extras = current.extras();
        Shortcut manager = current.manager();
        if (row.isReadOnly()) return;
        if (nativeOnly(row.vanilla())) {
            saveNativeKey(row, restoreDefault ? row.defaults() : shortcut);
            return;
        }
        if (isProfileShortcut(row.ref()) || isProfileWheel(row.ref())) {
            if (shortcut != null) shortcut.keys().forEach(ClientErbium::validateBindingKey);
            config.saveProfileShortcut(row.ref(), shortcut);
            if (isProfileWheel(row.ref()) && restoreDefault) {
                config.setProfileWheelShortTarget("");
                config.setProfileWheelHoldMs(-1);
            }
            indexedConfig = null;
            resetBindings();
            if (!delete && !restoreDefault) ErbiumAchievements.checkShortcutSaved(this, row.ref(), shortcut);
            return;
        }
        if (ThirdPartyProfiles.handles(row)) {
            thirdParty.edit(row, shortcut, restoreDefault, includeSubs);
            if (restoreDefault && (row.malilib() != null || row.kuma() != null || KumaKeys.isManaged(row.vanilla()))) {
                restoreGesture(gestures, row.ref());
                extras = includeSubs
                    ? extras.restore(row.ref(), config.defaults().extras())
                    : extras.restoreAdvanced(row.ref(), config.defaults().extras());
                config.save(new ClientConfig.Values(manager, users, overrides, gestures, current.conflicts(), extras));
            }
            resetBindings();
            if (!delete && !restoreDefault) ErbiumAchievements.checkShortcutSaved(this, row.ref(), shortcut);
            return;
        }
        if (shortcut != null) shortcut.keys().forEach(ClientErbium::validateBindingKey);
        if (row.ref().equals("manager")) {
            manager = shortcut;
            if (restoreDefault) {
                restoreGesture(gestures, row.ref());
                extras = includeSubs
                    ? extras.restore(row.ref(), config.defaults().extras())
                    : extras.restoreAdvanced(row.ref(), config.defaults().extras());
            }
        } else if (row.user() != null) {
            UUID id = row.user().id();
            int index = 0;
            while (index < users.size() && !users.get(index).id().equals(id)) index++;
            if (delete) {
                users.remove(index);
                gestures.remove(row.ref());
                extras = extras.without(row.ref());
            } else {
                var user = new ClientConfig.UserBinding(id, name.strip(), category.strip(), shortcut, row.user().kind(), expression);
                if (user.action() instanceof Action.Macro macro) macroTargets(macro.shortcut()).forEach(ClientErbium::validateKey);
                users.set(index, user);
            }
        } else if (restoreDefault) {
            String profileValue = config.defaults().overrides().get(row.ref());
            if (profileValue == null) overrides.remove(row.ref());
            else overrides.put(row.ref(), profileValue);
            restoreGesture(gestures, row.ref());
            extras = includeSubs
                ? extras.restore(row.ref(), config.defaults().extras())
                : extras.restoreAdvanced(row.ref(), config.defaults().extras());
            if (row.vanilla() != null && profileValue == null && !oneConfig.manages(row.vanilla())) {
                row.vanilla().setKey(row.vanilla().getDefaultKey());
                KeyMapping.resetMapping();
                minecraft.options.save();
            }
        } else {
            overrides.put(row.ref(), shortcut == null ? "" : shortcut.toString());
        }
        config.save(new ClientConfig.Values(manager, users, overrides, gestures, current.conflicts(), extras));
        resetBindings();
        if (!delete && !restoreDefault) ErbiumAchievements.checkShortcutSaved(this, row.ref(), shortcut);
    }
}
