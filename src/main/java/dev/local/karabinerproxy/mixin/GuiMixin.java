package dev.local.karabinerproxy.mixin;

import dev.local.karabinerproxy.KarabinerProxy;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Gui.class, remap = false)
public abstract class GuiMixin {
    @Inject(method = "setScreen(Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("HEAD"), remap = false)
    private void karabinerProxy$beforeScreen(Screen screen, CallbackInfo ci) {
        if (net.minecraft.client.Minecraft.getInstance().gui.screen()
                instanceof net.minecraft.client.gui.screens.options.controls.KeyBindsScreen) KarabinerProxy.applyKeys();
        if (screen != null) KarabinerProxy.suspend();
    }
    @Inject(method = "setScreen(Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("TAIL"), remap = false)
    private void karabinerProxy$afterScreen(Screen screen, CallbackInfo ci) {
        KarabinerProxy.observe();
    }
    @Inject(method = "setOverlay(Lnet/minecraft/client/gui/screens/Overlay;)V", at = @At("HEAD"), remap = false)
    private void karabinerProxy$beforeOverlay(Overlay overlay, CallbackInfo ci) {
        if (overlay != null) KarabinerProxy.suspend();
    }
    @Inject(method = "setOverlay(Lnet/minecraft/client/gui/screens/Overlay;)V", at = @At("TAIL"), remap = false)
    private void karabinerProxy$afterOverlay(Overlay overlay, CallbackInfo ci) {
        KarabinerProxy.observe();
    }
}
