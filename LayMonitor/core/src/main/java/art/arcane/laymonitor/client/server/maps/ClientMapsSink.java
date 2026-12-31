package art.arcane.laymonitor.client.server.maps;

import art.arcane.laymonitor.client.protocol.ServerFrame;

/** Sends one frame to the session's player: encoded, fragmented and in call order. False when the link refused it. */
@FunctionalInterface
public interface ClientMapsSink {
  boolean send(ServerFrame frame);
}
