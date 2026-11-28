package hollowrealm.performance.ime;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraftforge.fml.loading.FMLPaths;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Persistent configuration for HollowRealm Fixes' integrated IMBlocker-compatible IME guard.
 * Stored at {@code config/hollowrealm-ime.json}.
 */
public final class ImeConfig {
    private static final Logger LOG = LogManager.getLogger("HR Fixes");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final String FILE_NAME = "hollowrealm-ime.json";

    public enum EnglishStateImpl {
        CONVERSION_STATUS,
        DISABLE_IM,
        RIME
    }

    public enum PrimaryEnglishState {
        CJK,
        ENG
    }

    public static final class BasicSettings {
        public boolean enabled = true;
        public List<String> screenWhitelist = new ArrayList<>();
        public List<String> screenBlacklist = new ArrayList<>();
        public boolean enableScreenRecovering = false;
        public List<String> recoveredScreens = new ArrayList<>();
        public EnglishStateImpl englishStateImpl = EnglishStateImpl.CONVERSION_STATUS;
        public PrimaryEnglishState primaryEnglishState = PrimaryEnglishState.CJK;
    }

    public static final class AdvanceSettings {
        public String commandPrefixRegex = "^/";
        public boolean enableUnlockKey = true;
    }

    public static final class WindowsCompatibilitySettings {
        public boolean enableConversionStatusApi = true;
        public boolean enableCursorPositionTracking = true;
        public boolean enableCompositionFontTweaks = true;
        public boolean enableIngameIME = false;
    }

    public BasicSettings basicSettings = new BasicSettings();
    public AdvanceSettings advanceSettings = new AdvanceSettings();
    public WindowsCompatibilitySettings windowsCompatibilitySettings = new WindowsCompatibilitySettings();

    private transient Pattern compiledCommandPrefix = Pattern.compile("^/");
    private transient Set<String> whitelistSet = Set.of();
    private transient Set<String> blacklistSet = Set.of();
    private transient Set<String> recoveredSet = new LinkedHashSet<>();

    private static volatile ImeConfig instance;

    public static ImeConfig get() {
        ImeConfig current = instance;
        if (current == null) {
            synchronized (ImeConfig.class) {
                current = instance;
                if (current == null) {
                    current = load();
                    instance = current;
                }
            }
        }
        return current;
    }

    public static synchronized ImeConfig load() {
        Path path = getConfigPath();
        ImeConfig cfg = null;
        if (path != null && Files.isRegularFile(path)) {
            try {
                String raw = Files.readString(path, StandardCharsets.UTF_8);
                cfg = GSON.fromJson(raw, ImeConfig.class);
            } catch (Throwable t) {
                LOG.warn("Failed to read {}: {}; falling back to defaults", FILE_NAME, t.toString());
            }
        }
        if (cfg == null) {
            cfg = new ImeConfig();
        }
        cfg.normalize();
        cfg.save();
        instance = cfg;
        return cfg;
    }

    public synchronized void save() {
        normalize();
        Path path = getConfigPath();
        if (path == null) {
            return;
        }
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(this) + "\n", StandardCharsets.UTF_8);
        } catch (Throwable t) {
            LOG.warn("Failed to save {}: {}", FILE_NAME, t.toString());
        }
    }

    public synchronized void normalize() {
        if (basicSettings == null) basicSettings = new BasicSettings();
        if (advanceSettings == null) advanceSettings = new AdvanceSettings();
        if (windowsCompatibilitySettings == null) windowsCompatibilitySettings = new WindowsCompatibilitySettings();

        if (basicSettings.screenWhitelist == null) basicSettings.screenWhitelist = new ArrayList<>();
        if (basicSettings.screenBlacklist == null) basicSettings.screenBlacklist = new ArrayList<>();
        if (basicSettings.recoveredScreens == null) basicSettings.recoveredScreens = new ArrayList<>();
        if (basicSettings.englishStateImpl == null) basicSettings.englishStateImpl = EnglishStateImpl.CONVERSION_STATUS;
        if (basicSettings.primaryEnglishState == null) basicSettings.primaryEnglishState = PrimaryEnglishState.CJK;
        if (advanceSettings.commandPrefixRegex == null) advanceSettings.commandPrefixRegex = "^/";

        whitelistSet = Set.copyOf(cleanList(basicSettings.screenWhitelist));
        blacklistSet = Set.copyOf(cleanList(basicSettings.screenBlacklist));
        recoveredSet = new LinkedHashSet<>(cleanList(basicSettings.recoveredScreens));

        try {
            compiledCommandPrefix = advanceSettings.commandPrefixRegex.isEmpty()
                    ? null
                    : Pattern.compile(advanceSettings.commandPrefixRegex);
        } catch (PatternSyntaxException ex) {
            LOG.warn("Invalid commandPrefixRegex '{}'; falling back to '^/'", advanceSettings.commandPrefixRegex);
            advanceSettings.commandPrefixRegex = "^/";
            compiledCommandPrefix = Pattern.compile("^/");
        }
    }

    private static List<String> cleanList(List<String> src) {
        List<String> out = new ArrayList<>();
        for (String item : src) {
            if (item != null) {
                String trimmed = item.trim();
                if (!trimmed.isEmpty() && !out.contains(trimmed)) {
                    out.add(trimmed);
                }
            }
        }
        return out;
    }

    public boolean isScreenWhitelisted(String className) {
        return className != null && whitelistSet.contains(className);
    }

    public boolean isScreenBlacklisted(String className) {
        return className != null && blacklistSet.contains(className);
    }

    public boolean matchesCommandPrefix(String text) {
        Pattern p = compiledCommandPrefix;
        return p != null && text != null && !text.isEmpty() && p.matcher(text).find();
    }

    public synchronized void recordRecoveredScreen(String className) {
        if (!basicSettings.enableScreenRecovering || className == null || className.isEmpty()) {
            return;
        }
        if (recoveredSet.add(className)) {
            basicSettings.recoveredScreens = new ArrayList<>(recoveredSet);
            save();
        }
    }

    public static ImeConfig createDefaultInMemory() {
        ImeConfig cfg = new ImeConfig();
        cfg.normalize();
        return cfg;
    }

    private static Path getConfigPath() {
        try {
            return FMLPaths.CONFIGDIR.get().resolve(FILE_NAME);
        } catch (Throwable ignored) {
            return null;
        }
    }
}
