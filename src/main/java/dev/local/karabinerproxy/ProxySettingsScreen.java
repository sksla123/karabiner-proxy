package dev.local.karabinerproxy;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;

public final class ProxySettingsScreen extends OptionsSubScreen {
    public ProxySettingsScreen(Screen parent) {
        super(parent, Minecraft.getInstance().options, Component.literal("Karabiner Proxy Settings"));
    }

    private static Component label(String name, boolean value) {
        return Component.literal(name + ": " + (value ? "ON" : "OFF"));
    }

    @Override protected void addOptions() {
        list.addBig(Button.builder(label("Enabled", KarabinerProxy.isEnabled()), button -> {
            KarabinerProxy.setEnabled(!KarabinerProxy.isEnabled());
            rebuildWidgets();
        }).width(310).build());
        list.addBig(Button.builder(label("Override attack/use keys", KarabinerProxy.isKeyOverride()), button -> {
            KarabinerProxy.setKeyOverride(!KarabinerProxy.isKeyOverride());
            rebuildWidgets();
        }).tooltip(Tooltip.create(Component.literal("When enabled, configure attack and use below. Changes in Minecraft key settings may be overwritten."))).width(310).build());
        list.addBig(Button.builder(label("Fn to left Control", KarabinerProxy.isFnControl()), button -> {
            KarabinerProxy.setFnControl(!KarabinerProxy.isFnControl());
            rebuildWidgets();
        }).width(310).build());
        list.addBig(Button.builder(label("Chat mouse switching", KarabinerProxy.isChatMouseSwitch()), button -> {
            KarabinerProxy.setChatMouseSwitch(!KarabinerProxy.isChatMouseSwitch());
            rebuildWidgets();
        }).tooltip(Tooltip.create(Component.literal("ON: restore normal clicks in chat."))).width(310).build());
        list.addBig(Button.builder(label("Inventory and container mouse switching", KarabinerProxy.isContainerMouseSwitch()), button -> {
            KarabinerProxy.setContainerMouseSwitch(!KarabinerProxy.isContainerMouseSwitch());
            rebuildWidgets();
        }).tooltip(Tooltip.create(Component.literal("ON: restore normal clicks in inventories and containers."))).width(310).build());
        Button attack = Button.builder(Component.literal("Attack: Mouse " + KarabinerProxy.attackButton()), button -> {
            KarabinerProxy.setAttackButton(KarabinerProxy.nextButton(KarabinerProxy.attackButton(), KarabinerProxy.useButton()));
            rebuildWidgets();
        }).width(310).build();
        attack.active = KarabinerProxy.isKeyOverride();
        list.addBig(attack);
        Button use = Button.builder(Component.literal("Use: Mouse " + KarabinerProxy.useButton()), button -> {
            KarabinerProxy.setUseButton(KarabinerProxy.nextButton(KarabinerProxy.useButton(), KarabinerProxy.attackButton()));
            rebuildWidgets();
        }).width(310).build();
        use.active = KarabinerProxy.isKeyOverride();
        list.addBig(use);
    }
}
