package hollowrealm.performance;

import java.lang.invoke.CallSite;
import java.lang.invoke.LambdaMetafactory;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.GenericEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Pure-Java restoration of the 76 Covenant of the Seven Forge-bus @SubscribeEvent listeners
 * stripped by Goety Revelation during class loading. Replaces kubejs/startup_scripts/covenant_timing_restore.js
 * without Rhino runtime overhead or lock contention.
 */
public final class CovenantEventRestore {
    private static final Logger LOG = LogManager.getLogger("HR Fixes");
    private static final String COVENANT_MOD_ID = "covenant_of_the_seven";
    static final String LEGACY_JS_RELATIVE_PATH = "kubejs/startup_scripts/covenant_timing_restore.js";

    private static final String PKG_EVENTS = "net.llenzzz.covenant_of_the_seven.events.";
    private static final String PKG_CALAMITY = PKG_EVENTS + "calamity.";
    private static final String PKG_CONCEPTS = PKG_CALAMITY + "concepts.";
    private static final String PKG_FINALITY = PKG_EVENTS + "finality.";

    private static final String EV_ATTACH_CAPS = "net.minecraftforge.event.AttachCapabilitiesEvent";
    private static final String EV_REGISTER_COMMANDS = "net.minecraftforge.event.RegisterCommandsEvent";
    private static final String EV_PLAYER_TICK = "net.minecraftforge.event.TickEvent$PlayerTickEvent";
    private static final String EV_SERVER_TICK = "net.minecraftforge.event.TickEvent$ServerTickEvent";
    private static final String EV_ENTITY_JOIN = "net.minecraftforge.event.entity.EntityJoinLevelEvent";
    private static final String EV_PROJECTILE_IMPACT = "net.minecraftforge.event.entity.ProjectileImpactEvent";
    private static final String EV_LIVING_ATTACK = "net.minecraftforge.event.entity.living.LivingAttackEvent";
    private static final String EV_LIVING_DAMAGE = "net.minecraftforge.event.entity.living.LivingDamageEvent";
    private static final String EV_LIVING_DEATH = "net.minecraftforge.event.entity.living.LivingDeathEvent";
    private static final String EV_LIVING_DROPS = "net.minecraftforge.event.entity.living.LivingDropsEvent";
    private static final String EV_LIVING_HEAL = "net.minecraftforge.event.entity.living.LivingHealEvent";
    private static final String EV_LIVING_HURT = "net.minecraftforge.event.entity.living.LivingHurtEvent";
    private static final String EV_ARROW_LOOSE = "net.minecraftforge.event.entity.player.ArrowLooseEvent";
    private static final String EV_PLAYER_CLONE = "net.minecraftforge.event.entity.player.PlayerEvent$Clone";
    private static final String EV_PLAYER_LOGIN = "net.minecraftforge.event.entity.player.PlayerEvent$PlayerLoggedInEvent";
    private static final String EV_PLAYER_RESPAWN = "net.minecraftforge.event.entity.player.PlayerEvent$PlayerRespawnEvent";
    private static final String EV_SPELL_MODIFY_LEVEL = "io.redspace.ironsspellbooks.api.events.ModifySpellLevelEvent";
    private static final String EV_SPELL_ON_CAST = "io.redspace.ironsspellbooks.api.events.SpellOnCastEvent";
    private static final String EV_SPELL_PRE_CAST = "io.redspace.ironsspellbooks.api.events.SpellPreCastEvent";
    private static final String EV_KEY_INPUT = "net.minecraftforge.client.event.InputEvent$Key";
    private static final String EV_ITEM_TOOLTIP = "net.minecraftforge.event.entity.player.ItemTooltipEvent";
    private static final String EV_TOOLTIP_COLOR = "net.minecraftforge.client.event.RenderTooltipEvent$Color";
    private static final String EV_PLAY_SOUND = "net.minecraftforge.client.event.sound.PlaySoundEvent";

    static final List<ListenerSpec> LISTENER_SPECS = List.of(
            // 1. Generic AttachCapabilitiesEvent<Entity> (1)
            new ListenerSpec(PKG_EVENTS + "CapabilityEvents", "onAttachCapabilitiesPlayer", EV_ATTACH_CAPS, true, false),

            // 2. Common / Server Forge-bus handlers (69)
            new ListenerSpec(PKG_EVENTS + "CapabilityEvents", "onPlayerClone", EV_PLAYER_CLONE, false, false),
            new ListenerSpec(PKG_EVENTS + "CommandRegistryEvents", "onRegisterCommands", EV_REGISTER_COMMANDS, false, false),
            new ListenerSpec(PKG_EVENTS + "CommonSyncEvents", "onPlayerTick", EV_PLAYER_TICK, false, false),
            new ListenerSpec(PKG_EVENTS + "CommonSyncEvents", "onPlayerLogin", EV_PLAYER_LOGIN, false, false),
            new ListenerSpec(PKG_EVENTS + "CommonSyncEvents", "onPlayerDeath", EV_LIVING_DEATH, false, false),
            new ListenerSpec(PKG_EVENTS + "CommonSyncEvents", "updateManaCost", EV_SPELL_ON_CAST, false, false),
            new ListenerSpec(PKG_EVENTS + "ResourceGenEvents", "onLivingDamage", EV_LIVING_DAMAGE, false, false),
            new ListenerSpec(PKG_EVENTS + "StatisticsEvents", "onLivingDamage", EV_LIVING_DAMAGE, false, false),
            new ListenerSpec(PKG_EVENTS + "StatisticsEvents", "onLivingDeath", EV_LIVING_DEATH, false, false),
            new ListenerSpec(PKG_EVENTS + "StatisticsEvents", "onPlayerRespawn", EV_PLAYER_RESPAWN, false, false),
            new ListenerSpec(PKG_EVENTS + "StatisticsEvents", "onPlayerTick", EV_PLAYER_TICK, false, false),
            new ListenerSpec(PKG_CALAMITY + "BlasphemyEvents", "onSpellLevelModification", EV_SPELL_MODIFY_LEVEL, false, false),
            new ListenerSpec(PKG_CALAMITY + "BlasphemyEvents", "onSpellPreCast", EV_SPELL_PRE_CAST, false, false),
            new ListenerSpec(PKG_CALAMITY + "BlasphemyEvents", "onAttributeModifierTick", EV_PLAYER_TICK, false, false),
            new ListenerSpec(PKG_CALAMITY + "CalamityRingEvents", "ringCursePlayerDeath", EV_LIVING_DROPS, false, false),
            new ListenerSpec(PKG_CALAMITY + "CalamityRingEvents", "updateSoulRemnantOnClone", EV_PLAYER_CLONE, false, false),
            new ListenerSpec(PKG_CALAMITY + "CalamityRingEvents", "updateSoulRemnantOnLogin", EV_PLAYER_LOGIN, false, false),
            new ListenerSpec(PKG_CALAMITY + "CalamityRingEvents", "updateSoulRemnantOnRespawn", EV_PLAYER_RESPAWN, false, false),
            new ListenerSpec(PKG_CALAMITY + "CalamityRingEvents", "ringCurseMonsterAggro", EV_PLAYER_TICK, false, false),
            new ListenerSpec(PKG_CALAMITY + "CalamityRingEvents", "ringCurseVulnerability", EV_LIVING_DAMAGE, false, false),
            new ListenerSpec(PKG_CALAMITY + "CalamityRingEvents", "ringCurseArrowCrit", EV_PROJECTILE_IMPACT, false, false),
            new ListenerSpec(PKG_CALAMITY + "CalamityRingEvents", "ringCurseDefenseReduction", EV_PLAYER_TICK, false, false),
            new ListenerSpec(PKG_CALAMITY + "CalamityRingEvents", "ringCurseIFrameIgnore", EV_LIVING_ATTACK, false, false),
            new ListenerSpec(PKG_CALAMITY + "CalamityRingEvents", "ringCurseInventoryEnchanting", EV_PLAYER_TICK, false, false),
            new ListenerSpec(PKG_CALAMITY + "CalamityRingEvents", "ringCurseExtendedFireTicks", EV_PLAYER_TICK, false, false),
            new ListenerSpec(PKG_CALAMITY + "CalamityRingEvents", "ringCurseHealingReduction", EV_PLAYER_TICK, false, false),
            new ListenerSpec(PKG_CALAMITY + "CalamityRingEvents", "ringCurseBloodlustCasting", EV_SPELL_PRE_CAST, false, false),
            new ListenerSpec(PKG_CALAMITY + "KhaslanaServerEvents", "onAttributeModifierTick", EV_PLAYER_TICK, false, false),
            new ListenerSpec(PKG_CALAMITY + "KhaslanaServerEvents", "onLivingDamage", EV_LIVING_DAMAGE, false, false),
            new ListenerSpec(PKG_CALAMITY + "KhaslanaServerEvents", "onLivingHurt", EV_LIVING_HURT, false, false),
            new ListenerSpec(PKG_CALAMITY + "KhaslanaServerEvents", "onPlayerTick", EV_PLAYER_TICK, false, false),
            new ListenerSpec(PKG_CALAMITY + "KhaslanaServerEvents", "onPlayerLogin", EV_PLAYER_LOGIN, false, false),
            new ListenerSpec(PKG_CALAMITY + "KhaslanaServerEvents", "onLivingDeath", EV_LIVING_DEATH, false, false),
            new ListenerSpec(PKG_CALAMITY + "KhaslanaServerEvents", "onLivingKill", EV_LIVING_DEATH, false, false),
            new ListenerSpec(PKG_CONCEPTS + "AnguishEvents", "onAttributeModifierTick", EV_PLAYER_TICK, false, false),
            new ListenerSpec(PKG_CONCEPTS + "ArroganceEvents", "onAttributeModifierTick", EV_PLAYER_TICK, false, false),
            new ListenerSpec(PKG_CONCEPTS + "BrutalityEvents", "onAttributeModifierTick", EV_PLAYER_TICK, false, false),
            new ListenerSpec(PKG_CONCEPTS + "DecadenceEvents", "onServerTick", EV_SERVER_TICK, false, false),
            new ListenerSpec(PKG_CONCEPTS + "DecadenceEvents", "onLivingAttack", EV_LIVING_ATTACK, false, false),
            new ListenerSpec(PKG_CONCEPTS + "DeceitEvents", "onLivingDamage", EV_LIVING_DAMAGE, false, false),
            new ListenerSpec(PKG_CONCEPTS + "DefianceEvents", "onArrowLoose", EV_ARROW_LOOSE, false, false),
            new ListenerSpec(PKG_CONCEPTS + "DefianceEvents", "onArrowSpawn", EV_ENTITY_JOIN, false, false),
            new ListenerSpec(PKG_CONCEPTS + "DefianceEvents", "onServerTick", EV_SERVER_TICK, false, false),
            new ListenerSpec(PKG_CONCEPTS + "DelusionEvents", "onAttributeModifierTick", EV_PLAYER_TICK, false, false),
            new ListenerSpec(PKG_CONCEPTS + "DerisionEvents", "onLivingHurt", EV_LIVING_HURT, false, false),
            new ListenerSpec(PKG_CONCEPTS + "DespairEvents", "onAttributeModifierTick", EV_PLAYER_TICK, false, false),
            new ListenerSpec(PKG_CONCEPTS + "FerocityEvents", "onAttributeModifierTick", EV_PLAYER_TICK, false, false),
            new ListenerSpec(PKG_CONCEPTS + "FrenzyEvents", "onArrowLoose", EV_ARROW_LOOSE, false, false),
            new ListenerSpec(PKG_CONCEPTS + "HubrisEvents", "onLivingDamage", EV_LIVING_DAMAGE, false, false),
            new ListenerSpec(PKG_CONCEPTS + "HypocrisyEvents", "onAttributeModifierTick", EV_PLAYER_TICK, false, false),
            new ListenerSpec(PKG_CONCEPTS + "InsanityEvents", "onAttributeModifierTick", EV_PLAYER_TICK, false, false),
            new ListenerSpec(PKG_CONCEPTS + "InsecurityEvents", "onAttributeModifierTick", EV_PLAYER_TICK, false, false),
            new ListenerSpec(PKG_CONCEPTS + "InsolenceEvents", "onPlayerClone", EV_PLAYER_CLONE, false, false),
            new ListenerSpec(PKG_CONCEPTS + "InsolenceEvents", "onPlayerRespawn", EV_PLAYER_RESPAWN, false, false),
            new ListenerSpec(PKG_CONCEPTS + "LethargyEvents", "onAttributeModifierTick", EV_PLAYER_TICK, false, false),
            new ListenerSpec(PKG_CONCEPTS + "LunacyEvents", "onAttributeModifierTick", EV_PLAYER_TICK, false, false),
            new ListenerSpec(PKG_CONCEPTS + "MiseryEvents", "onLivingDeath", EV_LIVING_DEATH, false, false),
            new ListenerSpec(PKG_CONCEPTS + "OppressionEvents", "onAttributeModifierTick", EV_PLAYER_TICK, false, false),
            new ListenerSpec(PKG_CONCEPTS + "ResentmentEvents", "onPlayerTick", EV_PLAYER_TICK, false, false),
            new ListenerSpec(PKG_CONCEPTS + "ResentmentEvents", "onLivingHeal", EV_LIVING_HEAL, false, false),
            new ListenerSpec(PKG_CONCEPTS + "RuinEvents", "onLivingAttack", EV_LIVING_ATTACK, false, false),
            new ListenerSpec(PKG_CONCEPTS + "SpiteEvents", "onArrowLoose", EV_ARROW_LOOSE, false, false),
            new ListenerSpec(PKG_CONCEPTS + "SpiteEvents", "onArrowSpawn", EV_ENTITY_JOIN, false, false),
            new ListenerSpec(PKG_CONCEPTS + "SpiteEvents", "onLivingHurt", EV_LIVING_HURT, false, false),
            new ListenerSpec(PKG_CONCEPTS + "StrifeEvents", "onLivingDamage", EV_LIVING_DAMAGE, false, false),
            new ListenerSpec(PKG_CONCEPTS + "TormentEvents", "onLivingHurt", EV_LIVING_HURT, false, false),
            new ListenerSpec(PKG_CONCEPTS + "TyrannyEvents", "onProjectileImpact", EV_PROJECTILE_IMPACT, false, false),
            new ListenerSpec(PKG_CONCEPTS + "VanityEvents", "onAttributeModifierTick", EV_PLAYER_TICK, false, false),
            new ListenerSpec(PKG_FINALITY + "CommonEvents", "ringDestruction", EV_PLAYER_TICK, false, false),

            // 3. Client-only Forge-bus handlers (6)
            new ListenerSpec(PKG_EVENTS + "CommonSyncEvents", "onKeyInput", EV_KEY_INPUT, false, true),
            new ListenerSpec(PKG_EVENTS + "TooltipEvents", "onRingEquipTimeTooltip", EV_ITEM_TOOLTIP, false, true),
            new ListenerSpec(PKG_EVENTS + "TooltipEvents", "onCurioSlotTooltip", EV_ITEM_TOOLTIP, false, true),
            new ListenerSpec(PKG_EVENTS + "TooltipEvents", "onTooltipColor", EV_TOOLTIP_COLOR, false, true),
            new ListenerSpec(PKG_CALAMITY + "KhaslanaClientEvents", "onPlayerTick", EV_PLAYER_TICK, false, true),
            new ListenerSpec(PKG_CALAMITY + "KhaslanaServerEvents", "onPlaySound", EV_PLAY_SOUND, false, true)
    );

    private static final AtomicBoolean REGISTERED = new AtomicBoolean(false);

    private CovenantEventRestore() {
    }

    public static RegistrationResult registerIfEnabled() {
        if (!HRFixesConfig.isCovenantRestoreEnabled()) {
            LOG.info("CovenantEventRestore disabled by config (enableCovenantEventRestore=false); skipping");
            return new RegistrationResult(0, 0, true, "disabled by config");
        }
        ModList modList = ModList.get();
        if (modList == null || !modList.isLoaded(COVENANT_MOD_ID)) {
            LOG.info("CovenantEventRestore skipped: {} is not loaded", COVENANT_MOD_ID);
            return new RegistrationResult(0, 0, true, "mod not loaded");
        }
        Path gameDir = FMLPaths.GAMEDIR.get();
        if (HRFixesConfig.isSkipCovenantRestoreIfLegacyJsPresent() && isLegacyJsPresent(gameDir)) {
            LOG.warn("CovenantEventRestore skipped: legacy script {} still exists. Disable or remove it so HollowRealm Fixes can take over cleanly without double-firing events.",
                    gameDir.resolve(LEGACY_JS_RELATIVE_PATH));
            return new RegistrationResult(0, 0, true, "legacy JS present");
        }
        if (!REGISTERED.compareAndSet(false, true)) {
            return new RegistrationResult(0, 0, true, "already registered");
        }
        boolean isClient = FMLEnvironment.dist.isClient();
        RegistrationResult result = registerAll(
                MinecraftForge.EVENT_BUS,
                CovenantEventRestore.class.getClassLoader(),
                isClient);
        LOG.info("CovenantEventRestore registered={} failed={} isClient={}",
                result.registered(), result.failed(), isClient);
        return result;
    }

    static boolean isLegacyJsPresent(Path gameDir) {
        if (gameDir == null) {
            return false;
        }
        return Files.exists(gameDir.resolve(LEGACY_JS_RELATIVE_PATH), LinkOption.NOFOLLOW_LINKS);
    }

    static RegistrationResult registerAll(IEventBus bus, ClassLoader classLoader, boolean isClient) {
        return registerAll(bus, classLoader, isClient, LISTENER_SPECS);
    }

    static RegistrationResult registerAll(
            IEventBus bus,
            ClassLoader classLoader,
            boolean isClient,
            List<ListenerSpec> specs) {
        if (bus == null || classLoader == null || specs == null) {
            return new RegistrationResult(0, 0, true, "invalid arguments");
        }
        MethodHandles.Lookup lookup = MethodHandles.lookup();
        int registered = 0;
        int failed = 0;
        for (ListenerSpec spec : specs) {
            if (spec.clientOnly() && !isClient) {
                continue;
            }
            try {
                if (bindAndRegister(bus, lookup, classLoader, spec)) {
                    registered++;
                } else {
                    failed++;
                }
            } catch (Throwable t) {
                failed++;
                LOG.warn("CovenantEventRestore failed to bind {}::{}({}): {}",
                        spec.ownerClass(), spec.methodName(), spec.eventClass(), t.toString());
            }
        }
        return new RegistrationResult(registered, failed, false, "completed");
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static boolean bindAndRegister(
            IEventBus bus,
            MethodHandles.Lookup lookup,
            ClassLoader classLoader,
            ListenerSpec spec) throws Throwable {
        Class<?> ownerClass = Class.forName(spec.ownerClass(), false, classLoader);
        Class<?> rawEventClass = Class.forName(spec.eventClass(), false, classLoader);
        if (!Event.class.isAssignableFrom(rawEventClass)) {
            LOG.warn("CovenantEventRestore skipped {}::{}: {} is not a Forge Event",
                    spec.ownerClass(), spec.methodName(), spec.eventClass());
            return false;
        }
        MethodHandle target = lookup.findStatic(
                ownerClass,
                spec.methodName(),
                MethodType.methodType(void.class, rawEventClass));
        Consumer consumer = createConsumer(lookup, target, rawEventClass);

        if (spec.genericEntity()) {
            if (!GenericEvent.class.isAssignableFrom(rawEventClass)) {
                LOG.warn("CovenantEventRestore skipped generic {}::{}: {} is not a GenericEvent",
                        spec.ownerClass(), spec.methodName(), spec.eventClass());
                return false;
            }
            Class<? extends GenericEvent<? extends Entity>> genericEventClass =
                    (Class<? extends GenericEvent<? extends Entity>>) rawEventClass;
            bus.addGenericListener(Entity.class, EventPriority.NORMAL, false, genericEventClass, consumer);
        } else {
            Class<? extends Event> eventClass = (Class<? extends Event>) rawEventClass;
            bus.addListener(EventPriority.NORMAL, false, eventClass, consumer);
        }
        return true;
    }

    @SuppressWarnings("unchecked")
    static Consumer<Object> createConsumer(
            MethodHandles.Lookup lookup,
            MethodHandle target,
            Class<?> eventClass) throws Throwable {
        try {
            CallSite site = LambdaMetafactory.metafactory(
                    lookup,
                    "accept",
                    MethodType.methodType(Consumer.class),
                    MethodType.methodType(void.class, Object.class),
                    target,
                    MethodType.methodType(void.class, eventClass));
            return (Consumer<Object>) site.getTarget().invokeExact();
        } catch (Throwable metafactoryError) {
            // Fallback for cross-ClassLoader tests or restricted visibility: direct MethodHandle dispatch.
            MethodHandle adapted = target.asType(MethodType.methodType(void.class, Object.class));
            return event -> {
                try {
                    adapted.invokeExact(event);
                } catch (RuntimeException | Error e) {
                    throw e;
                } catch (Throwable t) {
                    throw new RuntimeException(t);
                }
            };
        }
    }

    static void resetForTests() {
        REGISTERED.set(false);
    }

    record ListenerSpec(
            String ownerClass,
            String methodName,
            String eventClass,
            boolean genericEntity,
            boolean clientOnly) {
    }

    public record RegistrationResult(
            int registered,
            int failed,
            boolean skipped,
            String reason) {
    }
}
