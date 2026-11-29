package dev.local.karabinerproxy.mixin;

import dev.local.karabinerproxy.KarabinerProxy;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Minecraft.class, remap = false)
public abstract class MinecraftMixin {
    @Inject(method = "runTick(Z)V", at = @At("TAIL"), remap = false)
    private void karabinerProxy$observeFrame(boolean tick, CallbackInfo ci) {
        KarabinerProxy.observe();
    }
}
