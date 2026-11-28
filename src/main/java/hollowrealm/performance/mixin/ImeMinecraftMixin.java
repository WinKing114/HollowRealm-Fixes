package hollowrealm.performance.mixin;

import hollowrealm.performance.ime.ImeClientTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class ImeMinecraftMixin {
    @Inject(method = "m_91152_(Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("TAIL"), remap = false)
    private void hrFixes$onSetScreen(Screen screen, CallbackInfo ci) {
        ImeClientTracker.onScreenChanged(screen);
    }

    @Inject(method = "m_7440_(Z)V", at = @At("TAIL"), remap = false)
    private void hrFixes$onSetWindowActive(boolean active, CallbackInfo ci) {
        ImeClientTracker.onWindowActiveChanged(active);
    }

    @Inject(method = "m_91398_()V", at = @At("TAIL"), remap = false)
    private void hrFixes$onTick(CallbackInfo ci) {
        ImeClientTracker.onClientTick();
    }
}
