-keep class art.arcane.laymonitor.api.** { *; }
-keep class art.arcane.laymonitor.util.arcane.volmlib.integration.** { *; }
-keepclassmembers class * extends org.bukkit.event.Event {
    public static org.bukkit.event.HandlerList getHandlerList();
    public org.bukkit.event.HandlerList getHandlers();
}
-keep class art.arcane.laymonitor.util.arcane.volmlib.nativelib.** { *; }

-keep class art.arcane.volmlib.nativelib.**.scoreboard.NativeScoreboardPackets { public <init>(); }
-keepclassmembers class * implements art.arcane.laymonitor.util.project.registry.Registered { !static <fields>; }
-keep class art.arcane.laymonitor.proxy.velocity.LayMonitorVelocityPlugin { *; }
-keep class art.arcane.laymonitor.proxy.bungee.LayMonitorBungeePlugin { *; }
