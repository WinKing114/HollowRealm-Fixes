package hollowrealm.performance;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Ensures new installs receive the default KeyBindBundles profile without ever modifying
 * an existing player-customized keybind_bundles.json.
 *
 * Runs during client mod construction (CONSTRUCT phase), strictly before FMLClientSetupEvent
 * where KeyBindBundleManager.load() reads <gamedir>/keybind_bundles.json.
 */
public final class KeyBindBundlesDefaultGuard {
    private static final Logger LOG = LogManager.getLogger("HR Fixes");

    static final String TARGET_RELATIVE_PATH = "keybind_bundles.json";
    static final String TEMPLATE_RELATIVE_PATH = "config/hollowrealm/defaults/keybind_bundles.json";

    private KeyBindBundlesDefaultGuard() {
    }

    public static Outcome ensureDefaultIfMissing(Path gameDir) {
        if (gameDir == null) {
            return Outcome.SKIPPED_NO_TEMPLATE;
        }
        Path target = gameDir.resolve(TARGET_RELATIVE_PATH);
        if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
            return Outcome.TARGET_ALREADY_EXISTS;
        }
        Path template = gameDir.resolve(TEMPLATE_RELATIVE_PATH);
        if (!Files.isRegularFile(template)) {
            return Outcome.SKIPPED_NO_TEMPLATE;
        }
        try {
            // Never pass REPLACE_EXISTING so concurrent creation cannot clobber a player's file.
            Files.copy(template, target);
            LOG.info("Initialized missing {} from default template {}", target.getFileName(), TEMPLATE_RELATIVE_PATH);
            return Outcome.COPIED_FROM_TEMPLATE;
        } catch (FileAlreadyExistsException alreadyExists) {
            return Outcome.TARGET_ALREADY_EXISTS;
        } catch (IOException ex) {
            LOG.warn("Failed to copy default KeyBindBundles template {} -> {}: {}",
                    template, target, ex.toString());
            return Outcome.FAILED;
        }
    }

    public enum Outcome {
        TARGET_ALREADY_EXISTS,
        SKIPPED_NO_TEMPLATE,
        COPIED_FROM_TEMPLATE,
        FAILED
    }
}
