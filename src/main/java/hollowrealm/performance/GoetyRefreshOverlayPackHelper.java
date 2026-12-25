package hollowrealm.performance;

import java.nio.file.Files;
import java.nio.file.Path;

public final class GoetyRefreshOverlayPackHelper {
    private GoetyRefreshOverlayPackHelper() {
    }

    public static Path chooseOverlaySource(Path overlayRoot, Path jarPath) {
        return overlayRoot != null && Files.isDirectory(overlayRoot) ? overlayRoot : jarPath;
    }
}
