package hollowrealm.performance;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Companion to {@link CovenantEventRestore}: restores Covenant of the Seven's stripped client
 * MOD-bus setup ({@code ClientSetupEvents.onKeyRegister} and {@code ClientSetupEvents.onClientSetup})
 * so {@code CONCEPT_KEYMAPPING} (default K) and {@code CALAMITY_KEYMAPPING} register cleanly during
 * startup (allowing DefaultOptions to unbind them) and {@code ConceptHolderScreen} is registered.
 */
public final class CovenantClientSetupRestore {
    private static final Logger LOG = LogManager.getLogger("HR Fixes");
    private static final String COVENANT_MOD_ID = "covenant_of_the_seven";
    static final String CLIENT_SETUP_CLASS = "net.llenzzz.covenant_of_the_seven.events.ClientSetupEvents";
    private static final AtomicBoolean WIRED = new AtomicBoolean(false);

    private CovenantClientSetupRestore() {
    }

    public static void register(IEventBus modEventBus) {
        if (modEventBus == null || !FMLEnvironment.dist.isClient()) {
            return;
        }
        if (!ModList.get().isLoaded(COVENANT_MOD_ID)) {
            return;
        }
        if (!WIRED.compareAndSet(false, true)) {
            return;
        }
        registerOnBus(modEventBus, CovenantClientSetupRestore.class.getClassLoader());
    }

    static void registerOnBus(IEventBus modEventBus, ClassLoader loader) {
        modEventBus.addListener((RegisterKeyMappingsEvent event) -> {
            if (!HRFixesConfig.isCovenantRestoreEnabled()) {
                return;
            }
            try {
                Class<?> cls = Class.forName(CLIENT_SETUP_CLASS, true, loader);
                Field conceptField = cls.getField("CONCEPT_KEYMAPPING");
                Field calamityField = cls.getField("CALAMITY_KEYMAPPING");
                event.register((KeyMapping) conceptField.get(null));
                event.register((KeyMapping) calamityField.get(null));
                LOG.info("CovenantClientSetupRestore: registered CONCEPT_KEYMAPPING and CALAMITY_KEYMAPPING");
            } catch (Throwable t) {
                LOG.warn("CovenantClientSetupRestore failed to register key mappings: {}", t.toString());
            }
        });
        modEventBus.addListener((FMLClientSetupEvent event) -> {
            if (!HRFixesConfig.isCovenantRestoreEnabled()) {
                return;
            }
            try {
                Class<?> cls = Class.forName(CLIENT_SETUP_CLASS, true, loader);
                Method onClientSetup = cls.getMethod("onClientSetup", FMLClientSetupEvent.class);
                onClientSetup.invoke(null, event);
                LOG.info("CovenantClientSetupRestore: invoked ClientSetupEvents.onClientSetup");
            } catch (Throwable t) {
                LOG.warn("CovenantClientSetupRestore failed onClientSetup: {}", t.toString());
            }
        });
    }
}
