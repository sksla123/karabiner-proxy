package dev.local.karabinerproxy;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;

public final class ProxySettingsScreen extends OptionsSubScreen {
    public ProxySettingsScreen(Screen parent) {
        super(parent, Minecraft.getInstance().options, Component.literal("Karabiner Proxy Settings"));
    }

    private static Component enabledLabel() {
        return Component.literal("Enabled: " + (KarabinerProxy.isEnabled() ? "ON" : "OFF"));
    }

    @Override protected void addOptions() {
        list.addBig(Button.builder(enabledLabel(), button -> {
            KarabinerProxy.setEnabled(!KarabinerProxy.isEnabled());
            button.setMessage(enabledLabel());
        }).width(310).build());
    }
}
