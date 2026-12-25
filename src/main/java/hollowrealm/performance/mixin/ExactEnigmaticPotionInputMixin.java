package hollowrealm.performance.mixin;

import hollowrealm.performance.BrewingCompatibility;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "auviotre.enigmatic.addon.contents.brewing.AddonBrewingRecipe", remap = false)
public abstract class ExactEnigmaticPotionInputMixin {
    @Unique private static Tag hrCore$potionKey(ItemStack stack) {
        CompoundTag tag = stack.m_41783_();
        return tag == null ? null : tag.m_128423_("EnigmaticPotion");
    }

    @Redirect(method = "isInput(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/crafting/Ingredient;)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/crafting/Ingredient;m_43908_()[Lnet/minecraft/world/item/ItemStack;", remap = false),
            remap = false, require = 1, allow = 1)
    private ItemStack[] hrCore$keepExactIds(Ingredient choices, ItemStack input, Ingredient ignored) {
        return BrewingCompatibility.exactChoices(choices.m_43908_(), input, ExactEnigmaticPotionInputMixin::hrCore$potionKey);
    }
}
