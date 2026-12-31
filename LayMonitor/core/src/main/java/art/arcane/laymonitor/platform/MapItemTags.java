package art.arcane.laymonitor.platform;

public record MapItemTags(boolean laymonitorFlag, String rendererId, String token) {
  public static final MapItemTags NONE = new MapItemTags(false, null, null);
}
