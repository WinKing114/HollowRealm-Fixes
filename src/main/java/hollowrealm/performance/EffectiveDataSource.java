package hollowrealm.performance;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraftforge.resource.PathPackResources;
import net.minecraftforge.resource.ResourcePackLoader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Read the effective JSON as seen by vanilla resource listing, including pack filters. */
final class EffectiveDataSource {
    static final Logger LOG = LogManager.getLogger("HollowRealm Core");
    private EffectiveDataSource() {}

    static Optional<byte[]> read(MultiPackResourceManager view, ResourceLocation id) {
        return read(view, id, ResourcePackLoader.getPackFor(id.m_135827_()).orElse(null));
    }

    static Optional<byte[]> read(MultiPackResourceManager view, ResourceLocation id, PackResources upstream) {
        var resource = view.m_214159_(id.m_135815_().substring(0, id.m_135815_().lastIndexOf('/')), id::equals).get(id);
        if (resource == null) {
            LOG.info("SKIP {}: no effective resource (absent or filtered)", id);
            return Optional.empty();
        }
        var source = resource.m_247173_();
        var lookup = view.m_213713_(id);
        if (lookup.isEmpty() || lookup.get().m_247173_() != source || !isUpstream(source, upstream, id)) {
            LOG.info("SKIP {}: preserving effective pack {}", id, resource.m_215506_());
            return Optional.empty();
        }
        try (var stream = resource.m_215507_()) {
            var bytes = stream.readNBytes(65537);
            if (bytes.length <= 65536) return Optional.of(bytes);
            LOG.warn("SKIP {}: effective resource exceeds audit bound", id);
        } catch (IOException e) {
            LOG.warn("SKIP {}: cannot read effective resource from {}", id, resource.m_215506_(), e);
        }
        return Optional.empty();
    }

    static List<PackResources> insertAboveUpstream(List<PackResources> packs, PackResources marker,
            PackResources overlay, String namespace) {
        PackResources upstream = ResourcePackLoader.getPackFor(namespace).orElse(null);
        if (upstream == null) return packs;
        int found = -1;
        var out = new ArrayList<PackResources>();
        for (PackResources pack : packs) {
            if (pack == marker) continue;
            out.add(pack);
            var children = pack.getChildren();
            if (sameOrigin(pack, upstream) || (children != null && children.stream().anyMatch(child -> sameOrigin(child, upstream)))) found = out.size();
        }
        if (found < 0) return packs;
        out.add(found, overlay);
        return out;
    }

    private static boolean isUpstream(PackResources source, PackResources upstream, ResourceLocation id) {
        if (upstream == null) return false;
        if (sameOrigin(source, upstream)) return true;
        var children = source.getChildren();
        if (children == null || children.stream().noneMatch(child -> sameOrigin(child, upstream))) return false;
        // If another delegate also claims this key, provenance differs between lookup/listing
        // on some Forge builds. Treat that resource as ambiguous; do not shadow it.
        for (PackResources child : children) {
            if (!sameOrigin(child, upstream) && child.m_214146_(PackType.SERVER_DATA, id) != null) return false;
        }
        return true;
    }
    private static boolean sameOrigin(PackResources candidate, PackResources upstream) {
        // Forge can recreate its PathPackResources when opening a second repository.
        // Match only the same Forge adapter class at the same actual mod-file root.
        return candidate == upstream || (candidate instanceof PathPackResources found
                && upstream instanceof PathPackResources expected && found.getClass() == expected.getClass()
                && found.getSource().equals(expected.getSource()));
    }
}
