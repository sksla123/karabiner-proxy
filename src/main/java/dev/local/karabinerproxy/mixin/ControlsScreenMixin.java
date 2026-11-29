package dev.local.karabinerproxy.mixin;

import dev.local.karabinerproxy.ProxySettingsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.options.controls.ControlsScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ControlsScreen.class, remap = false)
public abstract class ControlsScreenMixin extends OptionsSubScreen {
    protected ControlsScreenMixin(Screen parent, Options options, Component title) {
        super(parent, options, title);
    }

    @Inject(method = "addOptions()V", at = @At("TAIL"), remap = false)
    private void karabinerProxy$addSettings(CallbackInfo ci) {
        list.addBig(Button.builder(Component.literal("Karabiner Proxy Settings..."), button ->
                Minecraft.getInstance().gui.setScreen(new ProxySettingsScreen(this))).width(310).build());
    }
}
