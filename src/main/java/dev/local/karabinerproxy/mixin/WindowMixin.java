package dev.local.karabinerproxy.mixin;

import com.mojang.blaze3d.platform.Window;
import dev.local.karabinerproxy.KarabinerProxy;
import org.lwjgl.sdl.SDL_Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Window.class, remap = false)
public abstract class WindowMixin {
    @Inject(method = "handleEvent(Lorg/lwjgl/sdl/SDL_Event;)V", at = @At("TAIL"), remap = false)
    private void karabinerProxy$observeWindow(SDL_Event event, CallbackInfo ci) {
        KarabinerProxy.observe();
    }
}
