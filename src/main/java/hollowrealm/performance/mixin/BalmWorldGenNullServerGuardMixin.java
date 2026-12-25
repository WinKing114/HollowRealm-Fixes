package hollowrealm.performance.mixin;

import hollowrealm.performance.FeaturifyPreloadScope;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.blay09.mods.balm.forge.world.ForgeBalmWorldGen", remap = false)
public abstract class BalmWorldGenNullServerGuardMixin {
    @Inject(method = "modifyBiome(Lnet/minecraft/core/Holder;Lnet/minecraftforge/common/world/BiomeModifier$Phase;Lnet/minecraftforge/common/world/ModifiableBiomeInfo$BiomeInfo$Builder;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraftforge/server/ServerLifecycleHooks;getCurrentServer()Lnet/minecraft/server/MinecraftServer;"),
            cancellable = true, require = 1, allow = 1, remap = false)
    private void hrFixes$skipWhenServerAbsent(CallbackInfo ci) {
        if (ServerLifecycleHooks.getCurrentServer() == null && FeaturifyPreloadScope.applyingTemporaryBiomeModifiers()) {
            ci.cancel();
        }
    }
}
