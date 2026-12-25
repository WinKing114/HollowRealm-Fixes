package hollowrealm.performance.mixin;

import com.mojang.brigadier.CommandDispatcher;
import hollowrealm.performance.FeaturifyPreloadScope;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.ServerFunctionLibrary;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Featurify reads functions before Forge posts RegisterCommandsEvent. Leave real servers alone. */
@Mixin(value = ServerFunctionLibrary.class, remap = false)
abstract class FeaturifyTFCommandsMixin {
    @Inject(method = "<init>(ILcom/mojang/brigadier/CommandDispatcher;)V", at = @At("RETURN"))
    private void hr$bootstrapCommands(int level, CommandDispatcher<CommandSourceStack> dispatcher, CallbackInfo ci) {
        if (dispatcher.getRoot().getChild("twilightforest") != null || !FeaturifyPreloadScope.loadingFunctions()) return;
        try {
            Class.forName("twilightforest.command.TFCommand").getMethod("register", CommandDispatcher.class).invoke(null, dispatcher);
        } catch (ReflectiveOperationException ex) {
            org.apache.logging.log4j.LogManager.getLogger("HollowRealm Core").error("Twilight Forest preload command bootstrap failed", ex);
        }
    }
}
