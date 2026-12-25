package hollowrealm.performance;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;

class ClamConditionPatchTest {
    @Test
    void ownsOnlyTheServerDataResourceAndDefersToOlderTweaksVersions() throws Exception {
        assertFalse(CoreDataFixes.oldTweaksOwnsClams("0.2.0"));
        assertTrue(CoreDataFixes.oldTweaksOwnsClams("0.2.1"));
        assertTrue(CoreDataFixes.oldTweaksOwnsClams("1.3.0"));
        assertFalse(CoreDataFixes.oldTweaksOwnsClams("1.4.0"));
        var server = net.minecraft.server.packs.PackType.SERVER_DATA;
        var client = net.minecraft.server.packs.PackType.CLIENT_RESOURCES;
        var target = new net.minecraft.resources.ResourceLocation("crittersandcompanions", "loot_modifiers/inject_clams.json");
        try (var pack = new CoreDataFixes("fixture", new byte[] {1})) {
            assertNotNull(pack.m_214146_(server, target));
            assertNull(pack.m_214146_(client, target));
            assertEquals(java.util.Set.of("crittersandcompanions"), pack.m_5698_(server));
            pack.m_8031_(server, "crittersandcompanions", "loot", (id, input) -> fail("partial segment"));
            var listed = new java.util.ArrayList<net.minecraft.resources.ResourceLocation>();
            pack.m_8031_(server, "crittersandcompanions", "loot_modifiers/", (id, input) -> listed.add(id));
            assertEquals(java.util.List.of(target), listed);
        }
    }

    private byte[] original() throws Exception {
        String path = System.getenv("HR_REAL_CRITTERS");
        org.junit.jupiter.api.Assumptions.assumeTrue(path != null, "Set HR_REAL_CRITTERS to the audited local JAR");
        try (var jar = new java.util.zip.ZipFile(path);
             var input = jar.getInputStream(jar.getEntry(ClamConditionPatch.RESOURCE_PATH))) {
            return input.readAllBytes();
        }
    }

    @Test void syntheticFixtureChangesOnlyTheConditionId() {
        var input = "{\"condition\":\"neoforge:loot_table_id\",\"loot_table_id\":\"example:sample\",\"chance\":0.72}";
        byte[] source = input.getBytes(StandardCharsets.UTF_8);
        assertEquals(input.replace("neoforge:", "forge:"), new String(ClamConditionPatch.repairConditionIds(source), StandardCharsets.UTF_8));
        assertTrue(ClamConditionPatch.apply(source).isEmpty());
    }

    @Test void repairsOnlyTheThreeConditionIdsOnTheAuditedInput() throws Exception {
        byte[] source = original();
        byte[] result = ClamConditionPatch.apply(source).orElseThrow();
        var actual = JsonParser.parseString(new String(result, StandardCharsets.UTF_8)).getAsJsonObject();
        var expected = JsonParser.parseString(new String(source, StandardCharsets.UTF_8)).getAsJsonObject();
        var terms = expected.getAsJsonArray("conditions").get(0).getAsJsonObject().getAsJsonArray("terms");
        assertEquals(3, terms.size());
        for (var term : terms) term.getAsJsonObject().addProperty("condition", "forge:loot_table_id");
        assertEquals(expected, actual);
        assertEquals(0.1, actual.getAsJsonArray("conditions").get(1).getAsJsonObject().get("chance").getAsDouble());
        assertArrayEquals(original(), source);
    }

    @Test void refusesChangedOrAlreadyRepairedResources() throws Exception {
        String source = new String(original(), StandardCharsets.UTF_8);
        assertTrue(ClamConditionPatch.apply(source.replace("0.1", "0.2").getBytes(StandardCharsets.UTF_8)).isEmpty());
        assertTrue(ClamConditionPatch.apply(source.replace("neoforge:loot_table_id", "forge:loot_table_id").getBytes(StandardCharsets.UTF_8)).isEmpty());
        assertTrue(ClamConditionPatch.apply(new byte[0]).isEmpty());
    }
}
