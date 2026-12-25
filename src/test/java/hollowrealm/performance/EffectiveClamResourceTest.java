package hollowrealm.performance;

import java.nio.charset.StandardCharsets;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EffectiveClamResourceTest {
    private static final ResourceLocation CLAMS = new ResourceLocation("crittersandcompanions", "loot_modifiers/inject_clams.json");
    private static final byte[] ORIGINAL = "{\"condition\":\"neoforge:loot_table_id\",\"loot_table_id\":\"example:table\"}".getBytes(StandardCharsets.UTF_8);

    @Test void onlyEffectiveUpstreamIsEligibleEvenWhenCustomPackCopiesItsBytes() {
        PackResources upstream = new CoreDataFixes("upstream", ORIGINAL);
        PackResources custom = new CoreDataFixes("custom", ORIGINAL);
        try (var normal = new MultiPackResourceManager(PackType.SERVER_DATA, List.of(upstream));
             var overridden = new MultiPackResourceManager(PackType.SERVER_DATA, List.of(upstream, custom));
             var lowPriority = new MultiPackResourceManager(PackType.SERVER_DATA, List.of(custom, upstream))) {
            assertArrayEquals(ORIGINAL, EffectiveDataSource.read(normal, CLAMS, upstream).orElseThrow());
            assertTrue(EffectiveDataSource.read(overridden, CLAMS, upstream).isEmpty());
            assertArrayEquals(ORIGINAL, EffectiveDataSource.read(lowPriority, CLAMS, upstream).orElseThrow());
            assertTrue(EffectiveDataSource.read(normal, CLAMS, null).isEmpty());
        }
    }

    @Test void absentEffectiveFileDoesNotBecomeAReplacement() {
        PackResources empty = new CoreDataFixes("empty", null);
        try (var view = new MultiPackResourceManager(PackType.SERVER_DATA, List.of(empty))) {
            assertTrue(EffectiveDataSource.read(view, CLAMS, empty).isEmpty());
        }
    }
}
