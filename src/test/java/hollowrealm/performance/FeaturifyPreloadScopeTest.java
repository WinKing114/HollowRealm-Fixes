package hollowrealm.performance;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FeaturifyPreloadScopeTest {
    private static final String PROVIDER = "com.faboslav.featurify.common.registry.RegistryManagerProvider";
    private static final String WORLD_LOADER = "net.minecraft.server.WorldLoader";
    private static final String MODIFIERS = "com.faboslav.featurify.forge.platform.ForgeBiomeModifications";

    private static StackTraceElement frame(String type, String method) {
        return new StackTraceElement(type, method, "Fixture.java", 1);
    }

    @Test void commandBootstrapIsOnlyForTheAuditedTemporaryDispatcher() {
        var call = frame(PROVIDER, "lambda$loadRegistryManager$1");
        var loader = frame(WORLD_LOADER, "m_214362_");
        assertTrue(FeaturifyPreloadScope.loadingFunctions(new StackTraceElement[] {loader, call}));
        assertFalse(FeaturifyPreloadScope.loadingFunctions(new StackTraceElement[] {loader}));
        assertFalse(FeaturifyPreloadScope.loadingFunctions(new StackTraceElement[] {loader, frame(PROVIDER, "getRegistryManager")}));
    }

    @Test void loneWorldgenOrFeaturifyFramesDoNotTriggerTheBalmGuard() {
        var load = frame(PROVIDER, "loadRegistryManager");
        var biome = frame(MODIFIERS, "applyBiomeModifiers");
        assertTrue(FeaturifyPreloadScope.applyingTemporaryBiomeModifiers(new StackTraceElement[] {biome, load}));
        assertFalse(FeaturifyPreloadScope.applyingTemporaryBiomeModifiers(new StackTraceElement[] {biome}));
        assertFalse(FeaturifyPreloadScope.applyingTemporaryBiomeModifiers(new StackTraceElement[] {load}));
    }
}
