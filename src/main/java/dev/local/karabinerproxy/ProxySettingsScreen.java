package dev.local.karabinerproxy;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class ProxySettingsScreen extends Screen {
    private final Screen parent;
    private int nextY;
    private int buttonX;
    private int buttonWidth;

    public ProxySettingsScreen(Screen parent) {
        super(Component.literal("Karabiner Proxy"));
        this.parent = parent;
    }

    private static Component label(String name, boolean value) {
        return Component.literal(name + ": " + (value ? "ON" : "OFF"));
    }

    private Button addOption(Component text, Button.OnPress action, String help) {
        Button.Builder builder = Button.builder(text, action).bounds(buttonX, nextY, buttonWidth, 20);
        if (help != null) builder.tooltip(Tooltip.create(Component.literal(help)));
        Button button = addRenderableWidget(builder.build());
        nextY += 22;
        return button;
    }

    @Override protected void init() {
        buttonWidth = Math.min(220, width - 20);
        buttonX = (width - buttonWidth) / 2;
        nextY = Math.max(26, (height - 194) / 2);
        addOption(label("Enabled", KarabinerProxy.isEnabled()), button -> {
            KarabinerProxy.setEnabled(!KarabinerProxy.isEnabled()); rebuildWidgets();
        }, null);
        addOption(label("Override attack/use keys", KarabinerProxy.isKeyOverride()), button -> {
            KarabinerProxy.setKeyOverride(!KarabinerProxy.isKeyOverride()); rebuildWidgets();
        }, "Configure attack and use below while override is enabled.");
        Button attack = addOption(Component.literal("Attack: Mouse " + KarabinerProxy.attackButton()), button -> {
            KarabinerProxy.setAttackButton(KarabinerProxy.nextButton(KarabinerProxy.attackButton(), KarabinerProxy.useButton())); rebuildWidgets();
        }, null);
        attack.active = KarabinerProxy.isKeyOverride();
        Button use = addOption(Component.literal("Use: Mouse " + KarabinerProxy.useButton()), button -> {
            KarabinerProxy.setUseButton(KarabinerProxy.nextButton(KarabinerProxy.useButton(), KarabinerProxy.attackButton())); rebuildWidgets();
        }, null);
        use.active = KarabinerProxy.isKeyOverride();
        addOption(label("Fn to left Control", KarabinerProxy.isFnControl()), button -> {
            KarabinerProxy.setFnControl(!KarabinerProxy.isFnControl()); rebuildWidgets();
        }, null);
        addOption(label("Chat mouse switching", KarabinerProxy.isChatMouseSwitch()), button -> {
            KarabinerProxy.setChatMouseSwitch(!KarabinerProxy.isChatMouseSwitch()); rebuildWidgets();
        }, "ON restores normal clicks in chat.");
        addOption(label("Container mouse switching", KarabinerProxy.isContainerMouseSwitch()), button -> {
            KarabinerProxy.setContainerMouseSwitch(!KarabinerProxy.isContainerMouseSwitch()); rebuildWidgets();
        }, "ON restores normal clicks in inventories and containers.");
        nextY += 4;
        addOption(Component.translatable("gui.done"), button -> onClose(), null);
    }

    @Override public void onClose() { minecraft.gui.setScreen(parent); }

    @Override public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(font, title, width / 2, Math.max(10, (height - 194) / 2 - 16), 0xffffff);
    }
}
