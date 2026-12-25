package hollowrealm.performance.mixin;

import hollowrealm.performance.GoetyRefreshOverlayPackHelper;
import java.nio.file.Path;
import net.minecraftforge.forgespi.locating.IModFile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "com.chronaljade.client.OverlayPackFinder", remap = false)
public abstract class GoetyRefreshOverlayPackMixin {
    @Redirect(
            method = "lambda$onAddPackFinders$0(Lnet/minecraftforge/forgespi/locating/IModFile;Ljava/lang/String;)Lnet/minecraft/server/packs/PackResources;",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraftforge/forgespi/locating/IModFile;getFilePath()Ljava/nio/file/Path;"
            ),
            require = 1,
            allow = 1,
            remap = false)
    private static Path hrFixes$distinctOverlayPackSource(IModFile file) {
        if (file == null) {
            return null;
        }
        return GoetyRefreshOverlayPackHelper.chooseOverlaySource(
                file.findResource("resourcepacks", "goety_refresh_overlaytextures"),
                file.getFilePath());
    }
}
