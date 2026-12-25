package hollowrealm.performance.mixin;

import hollowrealm.performance.BrewingCompatibility;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "auviotre.enigmatic.addon.EnigmaticAddons", remap = false)
public abstract class DeferredEnigmaticAddonsMixin {
    @Shadow(remap = false) public abstract void onLoadComplete(FMLLoadCompleteEvent event);

    // Recipe constructors already mutate Legacy's shared index. Defer the whole callback.
    @Inject(method = "onLoadComplete(Lnet/minecraftforge/fml/event/lifecycle/FMLLoadCompleteEvent;)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 1, allow = 1)
    private void hrCore$deferBrewingRegistration(FMLLoadCompleteEvent event, CallbackInfo callback) {
        if (BrewingCompatibility.defer(work -> event.enqueueWork(work), () -> onLoadComplete(event))) {
            callback.cancel();
        }
    }
}
