package hollowrealm.performance;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class KeyBindBundlesDefaultGuardTest {
    @Test
    void copiesDefaultTemplateWhenTargetIsMissing(@TempDir Path gameDir) throws IOException {
        Path template = gameDir.resolve(KeyBindBundlesDefaultGuard.TEMPLATE_RELATIVE_PATH);
        Files.createDirectories(template.getParent());
        byte[] templateBytes = "{\"bundles\":[{\"name\":\"Default\"}]}\n".getBytes(StandardCharsets.UTF_8);
        Files.write(template, templateBytes);

        KeyBindBundlesDefaultGuard.Outcome outcome = KeyBindBundlesDefaultGuard.ensureDefaultIfMissing(gameDir);

        assertEquals(KeyBindBundlesDefaultGuard.Outcome.COPIED_FROM_TEMPLATE, outcome);
        Path target = gameDir.resolve(KeyBindBundlesDefaultGuard.TARGET_RELATIVE_PATH);
        assertTrue(Files.isRegularFile(target));
        assertArrayEquals(templateBytes, Files.readAllBytes(target));
    }

    @Test
    void neverModifiesExistingPlayerKeybindBundlesFile(@TempDir Path gameDir) throws IOException {
        Path template = gameDir.resolve(KeyBindBundlesDefaultGuard.TEMPLATE_RELATIVE_PATH);
        Files.createDirectories(template.getParent());
        Files.writeString(template, "{\"bundles\":[{\"name\":\"Template\"}]}", StandardCharsets.UTF_8);

        Path target = gameDir.resolve(KeyBindBundlesDefaultGuard.TARGET_RELATIVE_PATH);
        byte[] playerBytes = "{\"bundles\":[{\"name\":\"PlayerCustom\"}]}".getBytes(StandardCharsets.UTF_8);
        Files.write(target, playerBytes);

        KeyBindBundlesDefaultGuard.Outcome outcome = KeyBindBundlesDefaultGuard.ensureDefaultIfMissing(gameDir);

        assertEquals(KeyBindBundlesDefaultGuard.Outcome.TARGET_ALREADY_EXISTS, outcome);
        assertArrayEquals(playerBytes, Files.readAllBytes(target));
    }

    @Test
    void skipsQuietlyWhenTemplateIsAbsent(@TempDir Path gameDir) {
        KeyBindBundlesDefaultGuard.Outcome outcome = KeyBindBundlesDefaultGuard.ensureDefaultIfMissing(gameDir);

        assertEquals(KeyBindBundlesDefaultGuard.Outcome.SKIPPED_NO_TEMPLATE, outcome);
        assertFalse(Files.exists(gameDir.resolve(KeyBindBundlesDefaultGuard.TARGET_RELATIVE_PATH)));
    }

    @Test
    void leavesEmptyExistingTargetUntouched(@TempDir Path gameDir) throws IOException {
        Path template = gameDir.resolve(KeyBindBundlesDefaultGuard.TEMPLATE_RELATIVE_PATH);
        Files.createDirectories(template.getParent());
        Files.writeString(template, "{\"bundles\":[]}", StandardCharsets.UTF_8);

        Path target = gameDir.resolve(KeyBindBundlesDefaultGuard.TARGET_RELATIVE_PATH);
        Files.write(target, new byte[0]);

        KeyBindBundlesDefaultGuard.Outcome outcome = KeyBindBundlesDefaultGuard.ensureDefaultIfMissing(gameDir);

        assertEquals(KeyBindBundlesDefaultGuard.Outcome.TARGET_ALREADY_EXISTS, outcome);
        assertEquals(0L, Files.size(target));
    }
}
