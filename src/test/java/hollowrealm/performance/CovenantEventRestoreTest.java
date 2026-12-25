package hollowrealm.performance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Proxy;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CovenantEventRestoreTest {
    private static final String MODS_PROP = System.getProperty(
            "hrfixes.mods",
            "../deps/mods");

    private static final AtomicReference<Object> CAPTURED_EVENT = new AtomicReference<>();

    public static void sampleHandler(SampleEvent event) {
        CAPTURED_EVENT.set(event);
    }

    public static final class SampleEvent extends Event {
    }

    @Test
    void inventoryHasExact76UniqueListenersMatchingJsScript() {
        assertEquals(76, CovenantEventRestore.LISTENER_SPECS.size());
        long genericCount = CovenantEventRestore.LISTENER_SPECS.stream().filter(CovenantEventRestore.ListenerSpec::genericEntity).count();
        long clientCount = CovenantEventRestore.LISTENER_SPECS.stream().filter(CovenantEventRestore.ListenerSpec::clientOnly).count();
        long commonCount = CovenantEventRestore.LISTENER_SPECS.size() - genericCount - clientCount;

        assertEquals(1, genericCount);
        assertEquals(69, commonCount);
        assertEquals(6, clientCount);

        Set<String> uniqueKeys = new HashSet<>();
        for (CovenantEventRestore.ListenerSpec spec : CovenantEventRestore.LISTENER_SPECS) {
            String key = spec.ownerClass() + "#" + spec.methodName() + "(" + spec.eventClass() + ")";
            assertTrue(uniqueKeys.add(key), "Duplicate listener spec: " + key);
        }
    }

    @Test
    void bindsAll76ListenersAgainstRealCovenantAndIronsSpellbooksJars() throws IOException {
        Path modsDir = Path.of(MODS_PROP);
        Path covenantJar = findJar(modsDir, "covenant_of_the_seven");
        Path ironsJar = findJar(modsDir, "irons_spellbooks");
        Path curiosJar = findJar(modsDir, "curios-forge");

        URL[] urls = new URL[]{covenantJar.toUri().toURL(), ironsJar.toUri().toURL(), curiosJar.toUri().toURL()};
        try (URLClassLoader loader = new URLClassLoader(urls, CovenantEventRestore.class.getClassLoader())) {
            RecordingBus clientBus = new RecordingBus();
            CovenantEventRestore.RegistrationResult clientResult =
                    CovenantEventRestore.registerAll(clientBus.asEventBus(), loader, true);
            assertEquals(76, clientResult.registered());
            assertEquals(0, clientResult.failed());
            assertEquals(1, clientBus.genericRegistrations.size());
            assertEquals(75, clientBus.normalRegistrations.size());
            assertSame(Entity.class, clientBus.genericRegistrations.get(0));

            RecordingBus serverBus = new RecordingBus();
            CovenantEventRestore.RegistrationResult serverResult =
                    CovenantEventRestore.registerAll(serverBus.asEventBus(), loader, false);
            assertEquals(70, serverResult.registered());
            assertEquals(0, serverResult.failed());
            assertEquals(1, serverBus.genericRegistrations.size());
            assertEquals(69, serverBus.normalRegistrations.size());
        }
    }

    @Test
    void skipsGracefullyWhenModClassesAreAbsent() {
        ClassLoader emptyLoader = new ClassLoader(null) {
        };
        RecordingBus bus = new RecordingBus();
        CovenantEventRestore.RegistrationResult result =
                CovenantEventRestore.registerAll(bus.asEventBus(), emptyLoader, true);
        assertEquals(0, result.registered());
        assertEquals(76, result.failed());
        assertTrue(bus.normalRegistrations.isEmpty());
        assertTrue(bus.genericRegistrations.isEmpty());
    }

    @Test
    void lambdaMetafactoryDispatchesDirectlyWithoutReflection() throws Throwable {
        CAPTURED_EVENT.set(null);
        MethodHandles.Lookup lookup = MethodHandles.lookup();
        MethodHandle mh = lookup.findStatic(
                CovenantEventRestoreTest.class,
                "sampleHandler",
                MethodType.methodType(void.class, SampleEvent.class));
        Consumer<Object> consumer = CovenantEventRestore.createConsumer(lookup, mh, SampleEvent.class);

        SampleEvent event = new SampleEvent();
        consumer.accept(event);
        assertSame(event, CAPTURED_EVENT.get());
    }

    @Test
    void detectsLegacyKubeJsScriptPresence(@TempDir Path tempGameDir) throws IOException {
        assertFalse(CovenantEventRestore.isLegacyJsPresent(tempGameDir));
        Path legacyJs = tempGameDir.resolve(CovenantEventRestore.LEGACY_JS_RELATIVE_PATH);
        Files.createDirectories(legacyJs.getParent());
        Files.writeString(legacyJs, "// legacy");
        assertTrue(CovenantEventRestore.isLegacyJsPresent(tempGameDir));
    }

    @Test
    void clientSetupRestoreResolvesKeyFieldsAndMethodOnRealCovenantJar() throws Exception {
        Path modsDir = Path.of(MODS_PROP);
        Path covenantJar = findJar(modsDir, "covenant_of_the_seven");
        URL[] urls = new URL[]{covenantJar.toUri().toURL()};
        try (URLClassLoader loader = new URLClassLoader(urls, CovenantClientSetupRestore.class.getClassLoader())) {
            Class<?> cls = Class.forName(CovenantClientSetupRestore.CLIENT_SETUP_CLASS, false, loader);
            assertEquals(net.minecraft.client.KeyMapping.class, cls.getField("CONCEPT_KEYMAPPING").getType());
            assertEquals(net.minecraft.client.KeyMapping.class, cls.getField("CALAMITY_KEYMAPPING").getType());
            assertEquals(void.class, cls.getMethod("onClientSetup", net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent.class).getReturnType());
        }
    }

    private static Path findJar(Path modsDir, String needle) throws IOException {
        try (Stream<Path> files = Files.list(modsDir)) {
            return files
                    .filter(p -> {
                        String name = p.getFileName().toString().toLowerCase();
                        return name.endsWith(".jar") && name.contains(needle);
                    })
                    .findFirst()
                    .orElseThrow(() -> new IOException("Could not find jar matching *" + needle + "*.jar in " + modsDir));
        }
    }

    private static final class RecordingBus {
        final List<Class<?>> normalRegistrations = new ArrayList<>();
        final List<Class<?>> genericRegistrations = new ArrayList<>();

        IEventBus asEventBus() {
            return (IEventBus) Proxy.newProxyInstance(
                    IEventBus.class.getClassLoader(),
                    new Class<?>[]{IEventBus.class},
                    (proxy, method, args) -> {
                        if ("addListener".equals(method.getName()) && args != null && args.length == 4) {
                            assertEquals(EventPriority.NORMAL, args[0]);
                            assertEquals(Boolean.FALSE, args[1]);
                            normalRegistrations.add((Class<?>) args[2]);
                            return null;
                        }
                        if ("addGenericListener".equals(method.getName()) && args != null && args.length == 5) {
                            assertEquals(EventPriority.NORMAL, args[1]);
                            assertEquals(Boolean.FALSE, args[2]);
                            genericRegistrations.add((Class<?>) args[0]);
                            return null;
                        }
                        throw new UnsupportedOperationException("Unexpected IEventBus call: " + method.getName());
                    });
        }
    }
}
