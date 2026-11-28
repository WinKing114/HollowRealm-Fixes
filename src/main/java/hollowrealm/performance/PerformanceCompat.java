package hollowrealm.performance;

import hollowrealm.performance.ime.ImeClientTracker;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod("hollowrealm_performance_compat")
public final class PerformanceCompat {
    private static final Logger LOG = LogManager.getLogger("HR Fixes");

    public PerformanceCompat() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ImeClientTracker.initClient(modBus));
        LOG.info("HollowRealm Fixes (HR Fixes) loaded; APPLY/SKIP reports preparation gates, MERGED reports mixin application");
    }
}
