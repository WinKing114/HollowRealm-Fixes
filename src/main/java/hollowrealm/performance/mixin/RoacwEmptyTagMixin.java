package hollowrealm.performance.mixin;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagLoader;
import net.minecraftforge.resource.PathPackResources;
import net.minecraftforge.resource.ResourcePackLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Replace one 0-byte upstream contribution in place; preserve the rest of the tag stack. */
@Mixin(value = TagLoader.class, remap = false)
public abstract class RoacwEmptyTagMixin {
    private static final ResourceLocation HR_EMPTY_TAG = new ResourceLocation("minecraft", "tags/blocks/needs_iron_tool.json");
    private static final byte[] HR_NEUTRAL = "{\"replace\":false,\"values\":[]}".getBytes(StandardCharsets.UTF_8);

    @Redirect(method = "m_144495_(Lnet/minecraft/server/packs/resources/ResourceManager;)Ljava/util/Map;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/resources/FileToIdConverter;m_246760_(Lnet/minecraft/server/packs/resources/ResourceManager;)Ljava/util/Map;"),
            require = 1, allow = 1)
    private Map<ResourceLocation, List<Resource>> hr$replaceEmptySource(FileToIdConverter converter, ResourceManager manager) {
        var stacks = converter.m_246760_(manager);
        var entries = stacks.get(HR_EMPTY_TAG);
        if (entries == null) return stacks;
        var roacw = ResourcePackLoader.getPackFor("roacw").orElse(null);
        if (roacw == null) return stacks;
        for (int i = 0; i < entries.size(); i++) {
            var original = entries.get(i);
            var source = original.m_247173_();
            if (!(source instanceof PathPackResources path) || path.getClass() != roacw.getClass()
                    || !path.getSource().equals(roacw.getSource())) continue;
            try (var stream = original.m_215507_()) {
                if (stream.read() != -1) return stacks; // Nonempty malformed or explicit null remains visible to vanilla.
            } catch (IOException ignored) {
                return stacks; // Let vanilla report unreadable input normally.
            }
            var fixed = new ArrayList<>(entries);
            fixed.set(i, new Resource(source, () -> new ByteArrayInputStream(HR_NEUTRAL), original::m_215509_));
            var copy = new HashMap<>(stacks);
            copy.put(HR_EMPTY_TAG, fixed);
            return copy;
        }
        return stacks;
    }
}
