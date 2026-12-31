package art.arcane.laymonitor.util.project.config;

import art.arcane.laymonitor.api.action.LayMonitorAction;
import art.arcane.laymonitor.api.feature.LayMonitorFeature;
import art.arcane.laymonitor.api.tweak.LayMonitorTweak;
import art.arcane.laymonitor.api.monitor.MonitoringSettings;
import art.arcane.laymonitor.api.rendering.MapSettings;
import art.arcane.laymonitor.api.web.WebConfiguration;
import art.arcane.laymonitor.content.action.ActionCaptureProfile;
import art.arcane.laymonitor.content.action.ActionCollectGarbage;
import art.arcane.laymonitor.content.action.ActionHopperNetworkNormalize;
import art.arcane.laymonitor.content.action.ActionIncidentPlaybook;
import art.arcane.laymonitor.content.action.ActionPrewarmCriticalChunks;
import art.arcane.laymonitor.content.action.ActionPurgeChunks;
import art.arcane.laymonitor.content.action.ActionPurgeEntities;
import art.arcane.laymonitor.content.action.ActionQuarantineHotChunks;
import art.arcane.laymonitor.content.action.ActionTrimEntitiesByAgePriority;
import art.arcane.laymonitor.content.action.ActionUnknown;
import art.arcane.laymonitor.content.feature.FeatureActivationRangeGovernor;
import art.arcane.laymonitor.content.feature.FeatureAdaptAbilityImpactListMap;
import art.arcane.laymonitor.content.feature.FeatureAdaptRuntimePressureOverlay;
import art.arcane.laymonitor.content.feature.FeatureAdaptRuntimeSurgeGuard;
import art.arcane.laymonitor.content.feature.FeatureAdaptiveEntitySleep;
import art.arcane.laymonitor.content.feature.FeatureAfkViewShedding;
import art.arcane.laymonitor.content.feature.FeatureAnimusCostSharePieMap;
import art.arcane.laymonitor.content.feature.FeatureAnimusNetworkListMap;
import art.arcane.laymonitor.content.feature.FeatureAnimusRuntimePressureOverlay;
import art.arcane.laymonitor.content.feature.FeatureChunkLoadGenCostMap;
import art.arcane.laymonitor.content.feature.FeatureChunkQuarantine;
import art.arcane.laymonitor.content.feature.FeatureChunkSamplerMap;
import art.arcane.laymonitor.content.feature.FeatureCircuitManager;
import art.arcane.laymonitor.content.feature.FeatureConfigLocalizationTypes;
import art.arcane.laymonitor.content.feature.FeatureCropFastForward;
import art.arcane.laymonitor.content.feature.FeatureDynamicActivationRange;
import art.arcane.laymonitor.content.feature.FeatureDynamicViewDistance;
import art.arcane.laymonitor.content.feature.FeatureEntityPressureHeatmap;
import art.arcane.laymonitor.content.feature.FeatureEntityTrimmer;
import art.arcane.laymonitor.content.feature.FeatureExplosionPacketBatching;
import art.arcane.laymonitor.content.feature.FeatureFarmBurstSmoother;
import art.arcane.laymonitor.content.feature.FeatureFastExplosions;
import art.arcane.laymonitor.content.feature.FeatureFastLeafDecay;
import art.arcane.laymonitor.content.feature.FeatureFurnaceBrewBatching;
import art.arcane.laymonitor.content.feature.FeatureHopperChainCoalescing;
import art.arcane.laymonitor.content.feature.FeatureHopperContainerThroughputMap;
import art.arcane.laymonitor.content.feature.FeatureHopperItemIndex;
import art.arcane.laymonitor.content.feature.FeatureHopperTokenBucket;
import art.arcane.laymonitor.content.feature.FeatureIncidentMode;
import art.arcane.laymonitor.content.feature.FeatureIrisBiomeChunkSharePieMap;
import art.arcane.laymonitor.content.feature.FeatureIrisGenerationPressureOverlay;
import art.arcane.laymonitor.content.feature.FeatureIrisTerrainSurgeGuard;
import art.arcane.laymonitor.content.feature.FeatureIrisWorldChunkSharePieMap;
import art.arcane.laymonitor.content.feature.FeatureItemBackpressure;
import art.arcane.laymonitor.content.feature.FeatureItemSuperStacker;
import art.arcane.laymonitor.content.feature.FeatureLazyGravity;
import art.arcane.laymonitor.content.feature.FeatureMinecartTether;
import art.arcane.laymonitor.content.feature.FeatureMobStacking;
import art.arcane.laymonitor.content.feature.FeaturePathfinderBudget;
import art.arcane.laymonitor.content.feature.FeaturePerWorldTickBudget;
import art.arcane.laymonitor.content.feature.FeaturePlayerImpactOverlay;
import art.arcane.laymonitor.content.feature.FeaturePluginEventImpactListMap;
import art.arcane.laymonitor.content.feature.FeaturePluginEventImpactPieMap;
import art.arcane.laymonitor.content.feature.FeaturePortalTrafficSmoother;
import art.arcane.laymonitor.content.feature.FeatureRandomTickGovernor;
import art.arcane.laymonitor.content.feature.FeatureRedstoneActivityHeatmap;
import art.arcane.laymonitor.content.feature.FeatureRedstoneClockGovernor;
import art.arcane.laymonitor.content.feature.FeatureSpawnBurstLimiter;
import art.arcane.laymonitor.content.feature.FeatureSpawnerLightCache;
import art.arcane.laymonitor.content.feature.FeatureTickSpikeOriginReplayMap;
import art.arcane.laymonitor.content.feature.FeatureTrackerRangeGovernor;
import art.arcane.laymonitor.content.feature.FeatureTrinityIncidentMode;
import art.arcane.laymonitor.content.feature.FeatureUnknown;
import art.arcane.laymonitor.content.feature.perworld.WorldBudgetOverride;
import art.arcane.laymonitor.content.tweak.TweakEntityBubbler;
import art.arcane.laymonitor.content.tweak.TweakEntityCrowdPrevention;
import art.arcane.laymonitor.content.tweak.TweakEntityHardstop;
import art.arcane.laymonitor.content.tweak.TweakExperienceOrbMerge;
import art.arcane.laymonitor.content.tweak.TweakFastColumns;
import art.arcane.laymonitor.content.tweak.TweakFastDrops;
import art.arcane.laymonitor.content.tweak.TweakFastEntityIncineration;
import art.arcane.laymonitor.content.tweak.TweakFastFallingBlocks;
import art.arcane.laymonitor.content.tweak.TweakFastFire;
import art.arcane.laymonitor.content.tweak.TweakFastFluids;
import art.arcane.laymonitor.content.tweak.TweakFastSnow;
import art.arcane.laymonitor.content.tweak.TweakHopperIndex;
import art.arcane.laymonitor.content.tweak.TweakHopperLimit;
import art.arcane.laymonitor.content.tweak.TweakItemDespawnAccelerator;
import art.arcane.laymonitor.content.tweak.TweakProjectileLimiter;
import art.arcane.laymonitor.content.tweak.TweakServerHibernator;
import art.arcane.laymonitor.content.tweak.TweakShorthands;
import art.arcane.laymonitor.content.tweak.TweakSpawnerPlayerRadius;
import art.arcane.laymonitor.content.tweak.TweakUnknown;
import art.arcane.laymonitor.content.tweak.TweakVehicleIdleBrake;
import art.arcane.laymonitor.core.controller.ConfigInputController;
import art.arcane.laymonitor.core.controller.EventController;
import art.arcane.laymonitor.core.controller.HistoryController;
import art.arcane.laymonitor.core.controller.HotloadController;
import art.arcane.laymonitor.core.controller.IncidentController;
import art.arcane.laymonitor.core.controller.MapController;
import art.arcane.laymonitor.core.controller.RuntimeTelemetryController;
import art.arcane.laymonitor.core.telemetry.runtime.JfrTelemetryController;
import art.arcane.laymonitor.model.LayMonitorConfiguration;

import java.util.ArrayList;
import java.util.List;

/** The Bukkit config types whose annotated docs LayMonitor adds to the language catalog. */
public final class ConfigLocalizationTypes {
  private static final List<Class<?>> TYPES = createTypes();

  private ConfigLocalizationTypes() {
  }

  public static List<Class<?>> types() {
    return TYPES;
  }

  private static List<Class<?>> createTypes() {
    List<Class<?>> types = new ArrayList<>(List.of(
        LayMonitorAction.class,
        LayMonitorFeature.class,
        LayMonitorTweak.class,
        WebConfiguration.class,
        RuntimeTelemetryController.class,
        JfrTelemetryController.class,
        ActionCaptureProfile.class,
        ActionCollectGarbage.class,
        ActionHopperNetworkNormalize.class,
        ActionIncidentPlaybook.class,
        ActionPrewarmCriticalChunks.class,
        ActionPurgeChunks.class,
        ActionPurgeEntities.class,
        ActionQuarantineHotChunks.class,
        ActionTrimEntitiesByAgePriority.class,
        ActionUnknown.class,
        FeatureActivationRangeGovernor.class,
        FeatureAdaptAbilityImpactListMap.class,
        FeatureAdaptRuntimePressureOverlay.class,
        FeatureAdaptRuntimeSurgeGuard.class,
        FeatureAdaptiveEntitySleep.class,
        FeatureAfkViewShedding.class,
        FeatureAnimusCostSharePieMap.class,
        FeatureAnimusNetworkListMap.class,
        FeatureAnimusRuntimePressureOverlay.class,
        FeatureChunkLoadGenCostMap.class,
        FeatureChunkQuarantine.class,
        FeatureChunkSamplerMap.class,
        FeatureCircuitManager.class,
        FeatureCropFastForward.class,
        FeatureDynamicActivationRange.class,
        FeatureDynamicViewDistance.class,
        FeatureEntityPressureHeatmap.class,
        FeatureEntityTrimmer.class,
        FeatureExplosionPacketBatching.class,
        FeatureFarmBurstSmoother.class,
        FeatureFastExplosions.class,
        FeatureFastLeafDecay.class,
        FeatureFurnaceBrewBatching.class,
        FeatureHopperChainCoalescing.class,
        FeatureHopperContainerThroughputMap.class,
        FeatureHopperItemIndex.class,
        FeatureHopperTokenBucket.class,
        FeatureIncidentMode.class,
        FeatureIrisBiomeChunkSharePieMap.class,
        FeatureIrisGenerationPressureOverlay.class,
        FeatureIrisTerrainSurgeGuard.class,
        FeatureIrisWorldChunkSharePieMap.class,
        FeatureItemBackpressure.class,
        FeatureItemSuperStacker.class,
        FeatureLazyGravity.class,
        FeatureMinecartTether.class,
        FeatureMobStacking.class,
        FeaturePathfinderBudget.class,
        FeaturePerWorldTickBudget.class,
        FeaturePlayerImpactOverlay.class,
        FeaturePluginEventImpactListMap.class,
        FeaturePluginEventImpactPieMap.class,
        FeaturePortalTrafficSmoother.class,
        FeatureRandomTickGovernor.class,
        FeatureRedstoneActivityHeatmap.class,
        FeatureRedstoneClockGovernor.class,
        FeatureSpawnBurstLimiter.class,
        FeatureSpawnerLightCache.class,
        FeatureTickSpikeOriginReplayMap.class,
        FeatureTrackerRangeGovernor.class,
        FeatureTrinityIncidentMode.class,
        FeatureUnknown.class,
        WorldBudgetOverride.class,
        TweakEntityBubbler.class,
        TweakEntityCrowdPrevention.class,
        TweakEntityHardstop.class,
        TweakExperienceOrbMerge.class,
        TweakFastColumns.class,
        TweakFastDrops.class,
        TweakFastEntityIncineration.class,
        TweakFastFallingBlocks.class,
        TweakFastFire.class,
        TweakFastFluids.class,
        TweakFastSnow.class,
        TweakHopperIndex.class,
        TweakHopperLimit.class,
        TweakItemDespawnAccelerator.class,
        TweakProjectileLimiter.class,
        TweakServerHibernator.class,
        TweakShorthands.class,
        TweakSpawnerPlayerRadius.class,
        TweakUnknown.class,
        TweakVehicleIdleBrake.class,
        ConfigInputController.class,
        EventController.class,
        HistoryController.class,
        HotloadController.class,
        IncidentController.class,
        MapController.class,
        MapSettings.class,
        MonitoringSettings.class,
        LayMonitorConfiguration.class
    ));
    types.addAll(FeatureConfigLocalizationTypes.types());
    return List.copyOf(types);
  }
}
