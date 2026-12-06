package hollowrealm.performance.mixin;

import hollowrealm.performance.EsoteraScaleClamp;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Minecraft.class, remap = false)
public abstract class EsoteraScreenScaleMixin {
    @Inject(
            method = "m_91152_(Lnet/minecraft/client/gui/screens/Screen;)V",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/client/Minecraft;f_91080_:Lnet/minecraft/client/gui/screens/Screen;",
                    opcode = Opcodes.PUTFIELD,
                    shift = At.Shift.AFTER,
                    remap = false),
            require = 1,
            remap = false)
    private void hrFixes$clampEsoteraScaleOnSetScreen(Screen screen, CallbackInfo ci) {
        EsoteraScaleClamp.onScreenChanged((Minecraft) (Object) this);
    }

    @Inject(
            method = "m_5741_()V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/platform/Window;m_85378_(D)V",
                    shift = At.Shift.AFTER,
                    remap = false),
            require = 1,
            remap = false)
    private void hrFixes$clampEsoteraScaleOnResize(CallbackInfo ci) {
        EsoteraScaleClamp.onResizeDisplay((Minecraft) (Object) this);
    }

    @Inject(
            method = "m_91383_(Z)V",
            at = @At("HEAD"),
            require = 1,
            remap = false)
    private void hrFixes$ensureEsoteraScaleRestored(boolean renderLevel, CallbackInfo ci) {
        EsoteraScaleClamp.ensureRestoredIfNeeded((Minecraft) (Object) this);
    }
}
