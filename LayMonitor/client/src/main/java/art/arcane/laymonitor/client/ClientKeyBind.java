package art.arcane.laymonitor.client;

import art.arcane.laymonitor.client.ui.UiKeys;

/** LayMonitor's key mappings, registered under {@link #CATEGORY}. Keys are GLFW codes; {@link UiKeys#UNBOUND} for none. */
public enum ClientKeyBind {
  CONSOLE("key.laymonitor.console", UiKeys.R, UiKeys.RIGHT_ALT),
  HUD_EDIT("key.laymonitor.hud_edit", UiKeys.H, UiKeys.RIGHT_ALT),
  HUD_TOGGLE("key.laymonitor.hud_toggle", UiKeys.UNBOUND, UiKeys.UNBOUND),
  THEME("key.laymonitor.theme", UiKeys.UNBOUND, UiKeys.UNBOUND),
  PALETTE("key.laymonitor.palette", UiKeys.UNBOUND, UiKeys.UNBOUND);

  public static final String CATEGORY = "key.categories.laymonitor";
  /** Category id for versions that register categories by resource location; its lang key is key.category.laymonitor.main. */
  public static final String CATEGORY_ID = "laymonitor:main";

  private final String translationKey;
  private final int defaultKey;
  private final int modifierKey;

  ClientKeyBind(String translationKey, int defaultKey, int modifierKey) {
    this.translationKey = translationKey;
    this.defaultKey = defaultKey;
    this.modifierKey = modifierKey;
  }

  public String translationKey() {
    return translationKey;
  }

  public int defaultKey() {
    return defaultKey;
  }

  /** The key that must be held with {@link #defaultKey()}, or {@link UiKeys#UNBOUND}. */
  public int modifierKey() {
    return modifierKey;
  }
}
