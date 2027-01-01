// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026-2027 ZCT Studio

package io.github.zct_studio.erbium.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.zct_studio.erbium.client.ClientErbium;
import io.github.zct_studio.erbium.client.ExplicitKeyContext;
import io.github.zct_studio.erbium.compats.modernui.ModernUiCompat;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
//? if mc >= 1.21.9
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//? end
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(KeyMapping.class)
abstract class MinecraftInputMixin implements ExplicitKeyContext {
    @Redirect(method = "same", at = @At(value = "FIELD",
        target = "Lnet/minecraft/client/KeyMapping;key:Lcom/mojang/blaze3d/platform/InputConstants$Key;"),
        require = 0)
    private InputConstants.Key erbium$conflictKey(KeyMapping mapping) {
        ClientErbium client = ClientErbium.existing();
        if (client != null && client.hasVanillaOverride(mapping)) return client.vanillaOverrideKey(mapping);
        return ((KeyMappingMixin) mapping).erbium$rawKey();
    }

    @Inject(method = "same", at = @At("HEAD"), cancellable = true, require = 0)
    private void erbium$ignoreUnboundConflict(KeyMapping other, CallbackInfoReturnable<Boolean> callback) {
        ClientErbium client = ClientErbium.existing();
        KeyMapping self = (KeyMapping) (Object) this;
        if (client != null && ((client.hasVanillaOverride(self) && client.vanillaOverrideKey(self).equals(InputConstants.UNKNOWN))
                || (client.hasVanillaOverride(other) && client.vanillaOverrideKey(other).equals(InputConstants.UNKNOWN)))) {
            callback.setReturnValue(false);
        }
    }

    @Unique
    private boolean erbium$explicitContext;

    @Unique private boolean erbium$balmRegistration;

    @Override public void erbium$markBalmRegistration() {
        erbium$balmRegistration = true;
    }

    @Override public boolean erbium$registeredByBalm() {
        return erbium$balmRegistration;
    }

    @Override
    public boolean erbium$hasExplicitContext() {
        return erbium$explicitContext;
    }

    //? if mc >= 1.21.9
    @Inject(method = {
            "<init>(Ljava/lang/String;Lnet/neoforged/neoforge/client/settings/IKeyConflictContext;Lnet/neoforged/neoforge/client/settings/KeyModifier;Lcom/mojang/blaze3d/platform/InputConstants$Key;Lnet/minecraft/client/KeyMapping$Category;)V",
            "setKeyConflictContext(Lnet/neoforged/neoforge/client/settings/IKeyConflictContext;)V",
            "<init>(Ljava/lang/String;Lnet/minecraftforge/client/settings/IKeyConflictContext;Lnet/minecraftforge/client/settings/KeyModifier;Lcom/mojang/blaze3d/platform/InputConstants$Key;Lnet/minecraft/client/KeyMapping$Category;I)V",
            "<init>(Ljava/lang/String;Lnet/minecraftforge/client/settings/IKeyConflictContext;Lnet/minecraftforge/client/settings/KeyModifier;Lcom/mojang/blaze3d/platform/InputConstants$Key;Lnet/minecraft/client/KeyMapping$Category;)V",
            "setKeyConflictContext(Lnet/minecraftforge/client/settings/IKeyConflictContext;)V"
        }, at = @At("RETURN"), require = 0)
    //? else
//?~     @Inject(method = {
//?~             "<init>(Ljava/lang/String;Lnet/neoforged/neoforge/client/settings/IKeyConflictContext;Lnet/neoforged/neoforge/client/settings/KeyModifier;Lcom/mojang/blaze3d/platform/InputConstants$Key;Ljava/lang/String;)V",
//?~             "setKeyConflictContext(Lnet/neoforged/neoforge/client/settings/IKeyConflictContext;)V",
//?~             "<init>(Ljava/lang/String;Lnet/minecraftforge/client/settings/IKeyConflictContext;Lnet/minecraftforge/client/settings/KeyModifier;Lcom/mojang/blaze3d/platform/InputConstants$Key;Ljava/lang/String;I)V",
//?~             "<init>(Ljava/lang/String;Lnet/minecraftforge/client/settings/IKeyConflictContext;Lnet/minecraftforge/client/settings/KeyModifier;Lcom/mojang/blaze3d/platform/InputConstants$Key;Ljava/lang/String;)V",
//?~             "setKeyConflictContext(Lnet/minecraftforge/client/settings/IKeyConflictContext;)V"
//?~         }, at = @At("RETURN"), require = 0, remap = false)
    //? end
    private void erbium$markExplicitContext(CallbackInfo callback) {
        erbium$explicitContext = true;
    }

    //? if mc >= 1.21.9
    @Redirect(method = "forAllKeyMappings*", require = 1,
        at = @At(value = "INVOKE", target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V"))
    private static void erbium$filter(Consumer<KeyMapping> action, Object value) {
        KeyMapping mapping = (KeyMapping) value;
        ClientErbium client = ClientErbium.existing();
        if (client == null || (!client.isCustomVanilla(mapping) && !client.isRedirected(mapping))) action.accept(mapping);
    }
    //? else
//?~     @Inject(method = "click", at = @At("HEAD"), cancellable = true)
//?~     private static void erbium$filterClick(InputConstants.Key key, CallbackInfo callback) {
//?~         ClientErbium client = ClientErbium.existing();
//?~         if (client == null) return;
//?~         String keyName = key.getName();
//?~         boolean hasFiltered = false;
//?~         for (KeyMapping mapping : KeyMappingMixin.erbium$all().values()) {
//?~             if (mapping.saveString().equals(keyName) && (client.isCustomVanilla(mapping) || client.isRedirected(mapping))) {
//?~                 hasFiltered = true;
//?~                 break;
//?~             }
//?~         }
//?~         if (!hasFiltered) return;
//?~         callback.cancel();
//?~         for (KeyMapping mapping : KeyMappingMixin.erbium$all().values()) {
//?~             if (mapping.saveString().equals(keyName)
//?~                     && !client.isCustomVanilla(mapping)
//?~                     && !client.isRedirected(mapping)
//?~                     && client.matchesNativeVanilla(mapping, keyName)) {
//?~                 var accessor = (KeyMappingMixin) mapping;
//?~                 accessor.erbium$clickCount(accessor.erbium$clickCount() + 1);
//?~             }
//?~         }
//?~     }
//?~
//?~     @Inject(method = "set", at = @At("HEAD"), cancellable = true)
//?~     private static void erbium$filterSet(InputConstants.Key key, boolean down, CallbackInfo callback) {
//?~         ClientErbium client = ClientErbium.existing();
//?~         if (client == null) return;
//?~         String keyName = key.getName();
//?~         boolean hasFiltered = false;
//?~         for (KeyMapping mapping : KeyMappingMixin.erbium$all().values()) {
//?~             if (mapping.saveString().equals(keyName) && (client.isCustomVanilla(mapping) || client.isRedirected(mapping))) {
//?~                 hasFiltered = true;
//?~                 break;
//?~             }
//?~         }
//?~         if (!hasFiltered) return;
//?~         callback.cancel();
//?~         for (KeyMapping mapping : KeyMappingMixin.erbium$all().values()) {
//?~             if (mapping.saveString().equals(keyName)
//?~                     && !client.isCustomVanilla(mapping)
//?~                     && !client.isRedirected(mapping)
//?~                     && (!down || client.matchesNativeVanilla(mapping, keyName))) {
//?~                 mapping.setDown(down);
//?~             }
//?~         }
//?~     }
    //? end

    @Inject(method = "setAll", at = @At("TAIL"))
    private static void erbium$clearOverrides(CallbackInfo callback) {
        ClientErbium client = ClientErbium.existing();
        if (client == null) return;
        KeyMappingMixin.erbium$all().values().stream().filter(mapping -> client.isCustomVanilla(mapping) && !client.isRedirected(mapping))
            .forEach(mapping -> mapping.setDown(false));
    }

    //? if mc >= 1.21.9
    @Inject(method = "matches(Lnet/minecraft/client/input/KeyEvent;)Z", at = @At("HEAD"), cancellable = true)
    private void erbium$matchesKey(KeyEvent event, CallbackInfoReturnable<Boolean> callback) {
        ClientErbium client = ClientErbium.existing();
        if (client == null) return;
        KeyMapping self = (KeyMapping) (Object) this;
        InputConstants.Key supplied = InputConstants.getKey(event);
        if (client.nativeOnly(self)) return;
        Boolean scoped = client.scopedSyntheticMatch(self, supplied);
        if (scoped != null) {
            callback.setReturnValue(scoped);
            return;
        }
        if (ModernUiCompat.isOpenCenter(self) && ModernUiCompat.available()) {
            callback.setReturnValue(false);
            return;
        }
        if (client.isCustomVanilla(self)) {
            callback.setReturnValue(client.matchesVanilla(self, supplied.getName(), event));
        }
    }

    @Inject(method = "matchesMouse(Lnet/minecraft/client/input/MouseButtonEvent;)Z", at = @At("HEAD"), cancellable = true)
    private void erbium$matchesMouse(MouseButtonEvent event, CallbackInfoReturnable<Boolean> callback) {
        ClientErbium client = ClientErbium.existing();
        if (client == null) return;
        KeyMapping self = (KeyMapping) (Object) this;
        InputConstants.Key supplied = InputConstants.Type.MOUSE.getOrCreate(event.button());
        if (client.nativeOnly(self)) return;
        Boolean scoped = client.scopedSyntheticMatch(self, supplied);
        if (scoped != null) {
            callback.setReturnValue(scoped);
            return;
        }
        if (client.isCustomVanilla(self)) {
            callback.setReturnValue(client.matchesVanilla(self, supplied.getName(), event));
        }
    }
    //? else
//?~     @Inject(method = "matches(II)Z", at = @At("HEAD"), cancellable = true)
//?~     private void erbium$matchesKey(int keyCode, int scanCode, CallbackInfoReturnable<Boolean> callback) {
//?~         ClientErbium client = ClientErbium.existing();
//?~         if (client == null) return;
//?~         KeyMapping self = (KeyMapping) (Object) this;
//?~         InputConstants.Key supplied = InputConstants.getKey(keyCode, scanCode);
//?~         if (client.nativeOnly(self)) return;
//?~         Boolean scoped = client.scopedSyntheticMatch(self, supplied);
//?~         if (scoped != null) {
//?~             callback.setReturnValue(scoped);
//?~             return;
//?~         }
//?~         if (ModernUiCompat.isOpenCenter(self) && ModernUiCompat.available()) {
//?~             callback.setReturnValue(false);
//?~             return;
//?~         }
//?~         if (client.isCustomVanilla(self)) {
//?~             callback.setReturnValue(client.matchesVanilla(self, supplied.getName(), -1));
//?~         }
//?~     }
//?~
//?~     @Inject(method = "matchesMouse(I)Z", at = @At("HEAD"), cancellable = true)
//?~     private void erbium$matchesMouse(int button, CallbackInfoReturnable<Boolean> callback) {
//?~         ClientErbium client = ClientErbium.existing();
//?~         if (client == null) return;
//?~         KeyMapping self = (KeyMapping) (Object) this;
//?~         InputConstants.Key supplied = InputConstants.Type.MOUSE.getOrCreate(button);
//?~         if (client.nativeOnly(self)) return;
//?~         Boolean scoped = client.scopedSyntheticMatch(self, supplied);
//?~         if (scoped != null) {
//?~             callback.setReturnValue(scoped);
//?~             return;
//?~         }
//?~         if (client.isCustomVanilla(self)) {
//?~             callback.setReturnValue(client.matchesVanilla(self, supplied.getName(), -1));
//?~         }
//?~     }
    //? end

    //? if mc >= 26
    @Inject(method = "matches(Lcom/mojang/blaze3d/platform/InputConstants$Key;)Z", require = 0, at = @At("HEAD"), cancellable = true)
    private void erbium$matchesInputKey(InputConstants.Key key, CallbackInfoReturnable<Boolean> callback) {
        ClientErbium client = ClientErbium.existing();
        if (client == null) return;
        KeyMapping self = (KeyMapping) (Object) this;
        if (client.nativeOnly(self)) return;
        Boolean scoped = client.scopedSyntheticMatch(self, key);
        if (scoped != null) {
            callback.setReturnValue(scoped);
            return;
        }
        if (ModernUiCompat.isOpenCenter(self) && ModernUiCompat.available()) {
            callback.setReturnValue(false);
            return;
        }
        if (client.isCustomVanilla(self)) {
            KeyMapping target = client.dispatchingGlobal();
            if (target != null) callback.setReturnValue(self == target);
            else callback.setReturnValue(client.matchesVanilla(self, key.getName(), null));
        }
    }
    //? end

    @Inject(method = "getTranslatedKeyMessage", at = @At("HEAD"), cancellable = true)
    private void erbium$translatedKeyMessage(CallbackInfoReturnable<Component> callback) {
        ClientErbium client = ClientErbium.existing();
        KeyMapping self = (KeyMapping) (Object) this;
        if (client != null && client.overrideVanillaDisplay() && client.hasVanillaOverride(self)) {
            callback.setReturnValue(client.vanillaTranslatedKeyMessage(self));
        }
    }

    @Inject(method = "isUnbound", at = @At("HEAD"), cancellable = true)
    private void erbium$isUnbound(CallbackInfoReturnable<Boolean> callback) {
        ClientErbium client = ClientErbium.existing();
        KeyMapping self = (KeyMapping) (Object) this;
        if (client != null && client.overrideVanillaDisplay() && client.hasVanillaOverride(self)) {
            callback.setReturnValue(client.vanillaOverrideShortcut(self) == null);
        }
    }

    /**
     * During synthetic dispatch, the active target returns the dispatched event key, while unrelated
     * mappings only return {@link InputConstants#UNKNOWN} if their own key collides with the synthetic
     * event key (preventing direct {@code mapping.getKey().equals(eventKey)} listeners from misfiring
     * without disturbing listeners that inspect other bindings).
     */
    //? if mc >= 26
    @Inject(method = "getKey()Lcom/mojang/blaze3d/platform/InputConstants$Key;", at = @At("HEAD"), cancellable = true, require = 0)
    //? else
//?~     @Inject(method = "getKey()Lcom/mojang/blaze3d/platform/InputConstants$Key;", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    //? end
    private void erbium$getKey(CallbackInfoReturnable<InputConstants.Key> callback) {
        ClientErbium client = ClientErbium.existing();
        if (client == null) return;
        KeyMapping self = (KeyMapping) (Object) this;
        if (client.dispatchingSynthetic() == self) {
            InputConstants.Key eventKey = client.syntheticEventKey();
            if (eventKey != null) {
                callback.setReturnValue(eventKey);
                return;
            }
        }
        if (client.hasVanillaOverride(self)) {
            callback.setReturnValue(client.scopedSyntheticKey(self, client.vanillaPollingKey(self)));
        }
    }

    //? if mc >= 26
    @Inject(method = "getKey()Lcom/mojang/blaze3d/platform/InputConstants$Key;", at = @At("RETURN"), cancellable = true, require = 0)
    //? else
//?~     @Inject(method = "getKey()Lcom/mojang/blaze3d/platform/InputConstants$Key;", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
    //? end
    private void erbium$getKeyMaskCollision(CallbackInfoReturnable<InputConstants.Key> callback) {
        ClientErbium client = ClientErbium.existing();
        if (client == null || client.dispatchingSynthetic() == null) return;
        KeyMapping self = (KeyMapping) (Object) this;
        InputConstants.Key actual = callback.getReturnValue();
        InputConstants.Key scoped = client.scopedSyntheticKey(self, actual);
        if (scoped != actual) {
            callback.setReturnValue(scoped);
        }
    }

    //? if mc >= 26
    @Inject(method = {
            "getKeyModifier()Lnet/neoforged/neoforge/client/settings/KeyModifier;",
            "getKeyModifier()Lnet/minecraftforge/client/settings/KeyModifier;"
        }, at = @At("HEAD"), cancellable = true, require = 0)
    //? else
//?~     @Inject(method = {
//?~             "getKeyModifier()Lnet/neoforged/neoforge/client/settings/KeyModifier;",
//?~             "getKeyModifier()Lnet/minecraftforge/client/settings/KeyModifier;"
//?~         }, at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    //? end
    private void erbium$getKeyModifier(CallbackInfoReturnable<Object> callback) {
        ClientErbium client = ClientErbium.existing();
        if (client == null) return;
        KeyMapping self = (KeyMapping) (Object) this;
        if (client.dispatchingSynthetic() == self) {
            Object none = io.github.zct_studio.erbium.client.SyntheticInputBridge.noneKeyModifier();
            if (none != null) callback.setReturnValue(none);
        }
    }
}
