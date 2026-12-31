package art.arcane.laymonitor.api.protect;

import java.util.EnumSet;
import java.util.Set;

public final class LayMonitorOperations {
  public static final int NONE = 0;

  private static final LayMonitorOperation[] VALUES = LayMonitorOperation.values();
  private static final int ALL = (1 << VALUES.length) - 1;

  private LayMonitorOperations() {
  }

  public static int of(LayMonitorOperation... operations) {
    if (operations == null) {
      return NONE;
    }

    int mask = NONE;

    for (LayMonitorOperation operation : operations) {
      if (operation != null) {
        mask |= 1 << operation.ordinal();
      }
    }

    return mask;
  }

  public static int of(Set<LayMonitorOperation> operations) {
    if (operations == null) {
      return NONE;
    }

    int mask = NONE;

    for (LayMonitorOperation operation : operations) {
      if (operation != null) {
        mask |= 1 << operation.ordinal();
      }
    }

    return mask;
  }

  public static int all() {
    return ALL;
  }

  public static int sanitize(int operations) {
    return operations & ALL;
  }

  public static boolean covers(int operations, LayMonitorOperation operation) {
    return operation != null && (operations & (1 << operation.ordinal())) != 0;
  }

  public static Set<LayMonitorOperation> expand(int operations) {
    int mask = operations & ALL;

    if (mask == NONE) {
      return Set.of();
    }

    EnumSet<LayMonitorOperation> out = EnumSet.noneOf(LayMonitorOperation.class);

    for (LayMonitorOperation operation : VALUES) {
      if ((mask & (1 << operation.ordinal())) != 0) {
        out.add(operation);
      }
    }

    return Set.copyOf(out);
  }
}
