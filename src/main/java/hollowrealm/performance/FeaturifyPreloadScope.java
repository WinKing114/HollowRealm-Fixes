package hollowrealm.performance;

/** Recognize only the audited Featurify preload frames, not arbitrary absent-server work. */
public final class FeaturifyPreloadScope {
    private static final String PROVIDER = "com.faboslav.featurify.common.registry.RegistryManagerProvider";
    private static final String BIOME_MODIFIERS = "com.faboslav.featurify.forge.platform.ForgeBiomeModifications";
    private FeaturifyPreloadScope() {}

    public static boolean loadingFunctions() {
        return loadingFunctions(Thread.currentThread().getStackTrace());
    }

    public static boolean applyingTemporaryBiomeModifiers() {
        return applyingTemporaryBiomeModifiers(Thread.currentThread().getStackTrace());
    }

    static boolean loadingFunctions(StackTraceElement[] frames) {
        return has(frames, PROVIDER, "lambda$loadRegistryManager$1")
                && (has(frames, "net.minecraft.server.WorldLoader", "m_214362_")
                    || has(frames, "net.minecraft.server.WorldLoader", "load"));
    }

    static boolean applyingTemporaryBiomeModifiers(StackTraceElement[] frames) {
        return has(frames, PROVIDER, "loadRegistryManager") && has(frames, BIOME_MODIFIERS, "applyBiomeModifiers");
    }

    private static boolean has(StackTraceElement[] frames, String cls, String method) {
        for (StackTraceElement frame : frames) {
            if (cls.equals(frame.getClassName()) && method.equals(frame.getMethodName())) return true;
        }
        return false;
    }
}
