package hollowrealm.performance.mixin;

import hollowrealm.performance.JeiRuntimeLeakCleanup;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.library.startup.JeiStarter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = JeiStarter.class, remap = false)
public abstract class JeiRuntimeLeakCleanupMixin {
    @Shadow(remap = false)
    private List<IModPlugin> plugins;

    @Inject(
            method = "stop",
            at = @At(
                    value = "INVOKE",
                    target = "Lmezz/jei/common/Internal;onRuntimeStopped()V",
                    shift = At.Shift.AFTER
            ),
            remap = false
    )
    private void hrfixes$clearLeakedJeiRuntimesOnStop(CallbackInfo ci) {
        JeiRuntimeLeakCleanup.clearLeakedRuntimes(this.plugins);
    }
}
