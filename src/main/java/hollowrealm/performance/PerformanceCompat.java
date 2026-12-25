package hollowrealm.performance;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod("hollowrealm_performance_compat")
public final class PerformanceCompat {
    private static final Logger LOG = LogManager.getLogger("HR Fixes");

    public PerformanceCompat(FMLJavaModLoadingContext context) {
        context.registerConfig(ModConfig.Type.COMMON, HRFixesConfig.COMMON_SPEC, "hollowrealm-fixes-common.toml");
        context.registerConfig(ModConfig.Type.CLIENT, HRFixesConfig.CLIENT_SPEC, "hollowrealm-fixes-client.toml");

        IEventBus modBus = context.getModEventBus();
        modBus.addListener(PerformanceCompat::onCommonSetup);
        modBus.addListener(CoreDataFixes::register);

        if (FMLEnvironment.dist.isClient()) {
            KeyBindBundlesDefaultGuard.ensureDefaultIfMissing(FMLPaths.GAMEDIR.get());
            CovenantClientSetupRestore.register(modBus);
        }

        LOG.info("HollowRealm Core (formerly HollowRealm Fixes) loaded; APPLY/SKIP reports preparation gates, MERGED reports mixin application");
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(CovenantEventRestore::registerIfEnabled);
    }
}
