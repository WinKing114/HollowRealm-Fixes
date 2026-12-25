package hollowrealm.performance;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.fml.ModList;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;

/** An audited Forge data fix, kept separate from HollowRealm's gameplay pack. */
public final class CoreDataFixes extends AbstractPackResources {
    private static final String PACK_ID = "hollowrealm_performance_compat:data_fixes";
    private static final String MOD_ID = "crittersandcompanions";
    private static final String CLAMS_PATH = "loot_modifiers/inject_clams.json";
    private static final ResourceLocation CLAMS = new ResourceLocation(MOD_ID, CLAMS_PATH);
    private static final DefaultArtifactVersion OLD_CLAM_OWNER = new DefaultArtifactVersion("0.2.1");
    private static final DefaultArtifactVersion TRANSFER = new DefaultArtifactVersion("1.4.0");
    private static final byte[] METADATA = "{\"pack\":{\"pack_format\":15,\"description\":\"HollowRealm Core data fixes\"}}".getBytes(StandardCharsets.UTF_8);
    private final byte[] clams;

    CoreDataFixes(String id, byte[] clams) {
        super(id, true);
        this.clams = clams == null ? null : clams.clone();
    }

    static void register(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.SERVER_DATA) return;
        var mods = ModList.get();
        if (mods == null) return;
        if (!mods.isLoaded(MOD_ID)) {
            EffectiveDataSource.LOG.info("SKIP {}: missing dependency {}", CLAMS, MOD_ID);
            return;
        }
        if (mods.getModContainerById("hollowrealm_tweaks")
                .map(mod -> oldTweaksOwnsClams(mod.getModInfo().getVersion().toString())).orElse(false)) {
            EffectiveDataSource.LOG.info("DEFER {}: installed legacy Tweaks owns clam compatibility", CLAMS);
            return;
        }
        var pack = Pack.m_245429_(PACK_ID, Component.m_237113_("HollowRealm Core data fixes"), true,
                id -> new CoreDataFixes(id, null), PackType.SERVER_DATA, Pack.Position.TOP, PackSource.f_10528_);
        if (pack == null) throw new IllegalStateException("Built-in Core data pack metadata is invalid");
        event.addRepositorySource(source -> source.accept(pack));
    }

    /** Keep the persisted pack ID, but only expose bytes for the audited effective upstream. */
    public static List<PackResources> activate(List<PackResources> packs) {
        var marker = packs.stream().filter(p -> p instanceof CoreDataFixes fix && fix.clams == null)
                .findFirst().orElse(null);
        if (marker == null) return packs;
        // A short-lived non-owning view over the same packs: do not close shared handles.
        var base = new MultiPackResourceManager(PackType.SERVER_DATA, packs.stream().filter(p -> p != marker).toList());
        var original = EffectiveDataSource.read(base, CLAMS);
        if (original.isEmpty()) return packs;
        var patched = ClamConditionPatch.apply(original.get());
        if (patched.isEmpty()) {
            EffectiveDataSource.LOG.warn("SKIP {}: effective upstream hash or payload mismatch", CLAMS);
            return packs;
        }
        var result = EffectiveDataSource.insertAboveUpstream(packs, marker, new CoreDataFixes(PACK_ID, patched.get()), MOD_ID);
        if (result != packs) EffectiveDataSource.LOG.info("APPLY {}: audited effective resource via {}", CLAMS, PACK_ID);
        return result;
    }

    static boolean oldTweaksOwnsClams(String installedVersion) {
        var version = new DefaultArtifactVersion(installedVersion);
        return version.compareTo(OLD_CLAM_OWNER) >= 0 && version.compareTo(TRANSFER) < 0;
    }

    @Override public IoSupplier<InputStream> m_8017_(String... parts) {
        return parts.length == 1 && "pack.mcmeta".equals(parts[0]) ? () -> new ByteArrayInputStream(METADATA) : null;
    }

    @Override public IoSupplier<InputStream> m_214146_(PackType type, ResourceLocation id) {
        return clams != null && type == PackType.SERVER_DATA && CLAMS.equals(id) ? () -> new ByteArrayInputStream(clams) : null;
    }

    @Override public void m_8031_(PackType type, String namespace, String prefix, ResourceOutput output) {
        if (clams == null || type != PackType.SERVER_DATA || !MOD_ID.equals(namespace)) return;
        String clean = prefix == null ? "" : prefix;
        while (clean.endsWith("/")) clean = clean.substring(0, clean.length() - 1);
        if (clean.isEmpty() || CLAMS_PATH.equals(clean) || CLAMS_PATH.startsWith(clean + "/")) {
            output.accept(CLAMS, () -> new ByteArrayInputStream(clams));
        }
    }

    @Override public Set<String> m_5698_(PackType type) {
        return clams != null && type == PackType.SERVER_DATA ? Set.of(MOD_ID) : Set.of();
    }

    @Override public void close() {}
}
