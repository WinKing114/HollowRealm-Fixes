package hollowrealm.performance;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

/** Only the audited 2.3.5 resource is eligible; upstream changes require a new audit. */
final class ClamConditionPatch {
    static final String RESOURCE_PATH = "data/crittersandcompanions/loot_modifiers/inject_clams.json";
    private static final String AUDITED_SHA256 = "4273eaa880484a7f3b3ee8567d45b780929822f98b64a785a6ccbce054449355";

    private ClamConditionPatch() {}

    private static boolean matches(byte[] original) {
        if (original == null) return false;
        try {
            var digest = java.security.MessageDigest.getInstance("SHA-256").digest(original);
            return AUDITED_SHA256.equals(java.util.HexFormat.of().formatHex(digest));
        } catch (java.security.NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    static Optional<byte[]> apply(byte[] original) {
        return matches(original) ? Optional.of(repairConditionIds(original)) : Optional.empty();
    }

    static byte[] repairConditionIds(byte[] original) {
        return new String(original, StandardCharsets.UTF_8)
                .replace("neoforge:loot_table_id", "forge:loot_table_id")
                .getBytes(StandardCharsets.UTF_8);
    }
}
