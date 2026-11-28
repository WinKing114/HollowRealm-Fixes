package hollowrealm.performance.mixin;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DefaultAttributes.class)
public abstract class IllageAndSpillageAttributesGuardMixin {
    @Inject(method = "m_22299_(Lnet/minecraft/resources/ResourceLocation;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private static void hrFixes$skipNonLivingProjectileAttributeWarning(ResourceLocation id, CallbackInfo ci) {
        if (id != null
                && "illageandspillage".equals(id.m_135827_())
                && ("bone".equals(id.m_135815_()) || "axe".equals(id.m_135815_()))) {
            ci.cancel();
        }
    }
}
