package art.arcane.laymonitor.client.screen.load.call;

import art.arcane.laymonitor.client.protocol.ClientRole;
import art.arcane.laymonitor.client.testing.Scene;
import art.arcane.laymonitor.client.testing.SceneSet;
import art.arcane.laymonitor.client.ui.kit.Component;

import java.util.List;

/** The CALL dimension for the layout parity check: wide, with the strip fallback, regular and compact. */
public final class CallScenes implements SceneSet {
  @Override
  public List<Scene> scenes() {
    return List.of(
        new Scene("call-wide", 640, 360, () -> components(new TraceRig(TraceApi.server(), ClientRole.ADMIN, 640, 360,
            400))),
        new Scene("call-strip", 640, 360, () -> components(new TraceRig(TraceApi.server(), ClientRole.OPERATOR, 640,
            360, 52))),
        new Scene("call-regular", 480, 300, () -> components(new TraceRig(TraceApi.server(), ClientRole.OPERATOR, 480,
            300, 300))),
        new Scene("call-compact", 320, 180, () -> components(new TraceRig(TraceApi.server(), ClientRole.VIEWER, 320,
            180, 160))));
  }

  private static List<Component> components(TraceRig rig) {
    CallDimension dimension = rig.dimension;
    CaptureControls controls = dimension.controls();
    return List.of(controls, controls.slower(), controls.faster(), controls.run(), controls.reset(),
        dimension.captures(), dimension.saveButton(), dimension.exportButton(), dimension.deleteButton(),
        dimension.segments(), dimension.threadsToggle(), dimension.list(), dimension.flame(), dimension.inspector(),
        dimension.facts());
  }
}
