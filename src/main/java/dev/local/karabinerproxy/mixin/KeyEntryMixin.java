package dev.local.karabinerproxy.mixin;

import dev.local.karabinerproxy.KarabinerProxy;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.screens.options.controls.KeyBindsList$KeyEntry", remap = false)
public abstract class KeyEntryMixin {
    @Shadow @Final private KeyMapping key;
    @Shadow @Final private Button changeButton;

    @Inject(method = "updateChangeButtonMessage", at = @At("TAIL"), remap = false)
    private void karabinerProxy$showOverride(CallbackInfo ci) {
        var options = Minecraft.getInstance().options;
        if (KarabinerProxy.isKeyOverride() && (key == options.keyAttack || key == options.keyUse)) {
            changeButton.setMessage(Component.literal(changeButton.getMessage().getString() + " [Mod]"));
            changeButton.setTooltip(Tooltip.create(Component.literal("Karabiner Proxy controls this key. Changes here may not work. Configure it in Karabiner Proxy Settings.")));
        }
    }
}
