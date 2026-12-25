package hollowrealm.performance.mixin;

import hollowrealm.performance.CoreDataFixes;
import java.util.List;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(MultiPackResourceManager.class)
public abstract class CoreDataFixesEffectiveResourcesMixin {
    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false)
    private static List<PackResources> hr$selectEffectiveResources(List<PackResources> packs, PackType type) {
        return type == PackType.SERVER_DATA ? CoreDataFixes.activate(packs) : packs;
    }
}
