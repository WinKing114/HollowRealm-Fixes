package hollowrealm.performance;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Clears leaked {@code IJeiRuntime} references held by mod JEI plugins when {@code JeiStarter.stop()}
 * finishes tearing down JEI.
 *
 * <p>In Minecraft 1.20.1 + JEI 15.75, several mods store {@code IJeiRuntime} in {@code onRuntimeAvailable}
 * without overriding {@code onRuntimeUnavailable}, pinning the previous world's entire multi-gigabyte
 * {@code JeiRuntime} graph across world reloads / world switches.
 */
public final class JeiRuntimeLeakCleanup {
    private static final Logger LOG = LogManager.getLogger("HR Fixes");
    private static final Set<String> LOGGED_ERRORS = ConcurrentHashMap.newKeySet();

    static final List<StaticTarget> DEFAULT_STATIC_TARGETS = List.of(
            new StaticTarget("Patchouli", "vazkii.patchouli.client.jei.PatchouliJeiPlugin", "jeiRuntime"),
            new StaticTarget("ArsNouveau", "com.hollingsworth.arsnouveau.client.jei.JEIArsNouveauPlugin", "jeiRuntime"),
            new StaticTarget("ExtraSounds", "dev.arbor.extrasoundsnext.integration.jei.JeiRuntimeSoundHandler", "runtime"),
            new StaticTarget("FTBLibrary", "dev.ftb.mods.ftblibrary.integration.forge.JEIIntegration", "runtime"),
            new StaticTarget("FTBXModCompat", "dev.ftb.mods.ftbxmodcompat.ftbquests.jei.FTBQuestsJEIIntegration", "runtime")
    );

    static final List<InstanceTarget> DEFAULT_INSTANCE_TARGETS = List.of(
            new InstanceTarget("KubeJS", "dev.latvian.mods.kubejs.integration.forge.jei.JEIPlugin", "runtime")
    );

    private JeiRuntimeLeakCleanup() {
    }

    public static void clearLeakedRuntimes(Collection<?> plugins) {
        if (!HRFixesConfig.isClearLeakedJeiRuntimeOnStopEnabled()) {
            return;
        }
        CleanupSummary summary = clearLeakedRuntimes(
                plugins,
                DEFAULT_STATIC_TARGETS,
                DEFAULT_INSTANCE_TARGETS,
                JeiRuntimeLeakCleanup.class.getClassLoader());
        String clearedList = summary.clearedLabels().isEmpty()
                ? "none"
                : String.join(", ", summary.clearedLabels());
        LOG.info("JEI runtime leak cleanup on stop: cleared {}/{} active reference(s) [{}]",
                summary.clearedCount(), summary.scannedTargets(), clearedList);
    }

    static CleanupSummary clearLeakedRuntimes(
            Collection<?> plugins,
            List<StaticTarget> staticTargets,
            List<InstanceTarget> instanceTargets,
            ClassLoader classLoader) {
        int clearedCount = 0;
        int scannedTargets = 0;
        List<String> clearedLabels = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        for (StaticTarget target : staticTargets) {
            scannedTargets++;
            try {
                Class<?> owner = Class.forName(target.className(), false, classLoader);
                Field field = owner.getDeclaredField(target.fieldName());
                if (!Modifier.isStatic(field.getModifiers())) {
                    recordError(target.label(), target.className() + "#" + target.fieldName() + " is not static", errors);
                    continue;
                }
                field.setAccessible(true);
                if (field.get(null) != null) {
                    field.set(null, null);
                    clearedCount++;
                    clearedLabels.add(target.label());
                }
            } catch (ClassNotFoundException | NoClassDefFoundError ignored) {
                // Optional mod is not installed; skip cleanly.
            } catch (Throwable ex) {
                recordError(target.label(), target.className() + "#" + target.fieldName() + ": " + ex, errors);
            }
        }

        for (InstanceTarget target : instanceTargets) {
            scannedTargets++;
            if (plugins == null || plugins.isEmpty()) {
                continue;
            }
            boolean clearedThisTarget = false;
            for (Object plugin : plugins) {
                if (plugin == null || !target.className().equals(plugin.getClass().getName())) {
                    continue;
                }
                try {
                    Field field = plugin.getClass().getDeclaredField(target.fieldName());
                    if (Modifier.isStatic(field.getModifiers())) {
                        recordError(target.label(), target.className() + "#" + target.fieldName() + " is unexpectedly static", errors);
                        continue;
                    }
                    field.setAccessible(true);
                    if (field.get(plugin) != null) {
                        field.set(plugin, null);
                        clearedCount++;
                        if (!clearedThisTarget) {
                            clearedLabels.add(target.label());
                            clearedThisTarget = true;
                        }
                    }
                } catch (Throwable ex) {
                    recordError(target.label(), target.className() + "#" + target.fieldName() + ": " + ex, errors);
                }
            }
        }

        return new CleanupSummary(clearedCount, scannedTargets, List.copyOf(clearedLabels), List.copyOf(errors));
    }

    private static void recordError(String label, String detail, List<String> errors) {
        errors.add(label + ": " + detail);
        if (LOGGED_ERRORS.add(label + "|" + detail)) {
            LOG.warn("JEI runtime leak cleanup skipped {} ({})", label, detail);
        }
    }

    record StaticTarget(String label, String className, String fieldName) {
    }

    record InstanceTarget(String label, String className, String fieldName) {
    }

    record CleanupSummary(int clearedCount, int scannedTargets, List<String> clearedLabels, List<String> errors) {
    }
}
