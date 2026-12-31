package art.arcane.laymonitor.api.rendering;

import java.util.List;

/**
 * Renderers the registry may resolve on demand when an item names one that is not registered yet.
 */
public interface MapRendererCatalog {
  MapRendererCatalog NONE = (requested, requestedAlias) -> List.of();

  /**
   * Candidates in priority order: integration dashboards, samplers, then feature maps.
   */
  List<LayMonitorRenderer> dynamicCandidates(String requested, String requestedAlias);
}
