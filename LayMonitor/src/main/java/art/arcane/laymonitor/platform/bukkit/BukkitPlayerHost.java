package art.arcane.laymonitor.platform.bukkit;

import art.arcane.laymonitor.LayMonitor;
import art.arcane.laymonitor.core.controller.EntityController;
import art.arcane.laymonitor.platform.GameLocation;
import art.arcane.laymonitor.platform.ListenerPriority;
import art.arcane.laymonitor.platform.PlayerHost;
import art.arcane.laymonitor.platform.LayMonitorPlayer;
import art.arcane.laymonitor.platform.Subscription;
import art.arcane.volmlib.util.event.ProtectionProbe;
import art.arcane.volmlib.util.scheduling.EntityTeleports;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.projectiles.ProjectileSource;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;

public final class BukkitPlayerHost implements PlayerHost, Listener {
  private static final Method GET_SEND_VIEW_DISTANCE = method("getSendViewDistance");
  private static final Method SET_SEND_VIEW_DISTANCE = method("setSendViewDistance", int.class);
  private final List<Listener<Move>> moves = new CopyOnWriteArrayList<>();
  private final List<Listener<Teleport>> teleports = new CopyOnWriteArrayList<>();
  private final List<Listener<LayMonitorPlayer>> joins = new CopyOnWriteArrayList<>();
  private final List<Listener<LayMonitorPlayer>> quits = new CopyOnWriteArrayList<>();
  private final List<Listener<PlayerHost.Cancellable>> interactions = new CopyOnWriteArrayList<>();
  private final List<Listener<PlayerHost.Cancellable>> attacks = new CopyOnWriteArrayList<>();
  private final List<Listener<PlayerHost.Cancellable>> consumes = new CopyOnWriteArrayList<>();
  private int subscribers;
  private boolean registered;

  @Override
  public List<LayMonitorPlayer> players() {
    EntityController controller = LayMonitor.controller(EntityController.class);
    Player[] players = controller == null ? null : controller.getFoliaPlayers();
    if (players == null) {
      return List.of();
    }
    List<LayMonitorPlayer> result = new ArrayList<>(players.length);
    for (Player player : players) {
      if (player != null) {
        result.add(new BukkitLayMonitorPlayer(player));
      }
    }
    return result;
  }

  @Override
  public boolean isOnline(LayMonitorPlayer player) {
    return player != null && player.handle() instanceof Player bukkit && bukkit.isOnline();
  }

  @Override
  public Subscription onMove(Listener<Move> listener) {
    return subscribe(moves, listener);
  }

  @Override
  public Subscription onTeleport(Listener<Teleport> listener) {
    return subscribe(teleports, listener);
  }

  @Override
  public Subscription onPortal(ListenerPriority priority, boolean ignoreCancelled, Listener<Portal> listener) {
    Subscription players = BukkitEvents.subscribe(PlayerPortalEvent.class, priority, ignoreCancelled, event -> listener.on(portal(event)));
    Subscription entities = BukkitEvents.subscribe(EntityPortalEvent.class, priority, ignoreCancelled, event -> listener.on(portal(event)));
    return () -> {
      players.cancel();
      entities.cancel();
    };
  }

  public static Portal portal(PlayerPortalEvent event) {
    return new BukkitPortal(event, event.getPlayer(), event.getFrom(), event.getTo(), true);
  }

  public static Portal portal(EntityPortalEvent event) {
    return new BukkitPortal(event, event.getEntity(), event.getFrom(), event.getTo(), event.getEntity() instanceof Player);
  }

  @Override
  public Subscription onJoin(Listener<LayMonitorPlayer> listener) {
    return subscribe(joins, listener);
  }

  @Override
  public Subscription onQuit(Listener<LayMonitorPlayer> listener) {
    return subscribe(quits, listener);
  }

  @Override
  public Subscription onInteract(Listener<PlayerHost.Cancellable> listener) {
    return subscribe(interactions, listener);
  }

  @Override
  public Subscription onAttack(Listener<PlayerHost.Cancellable> listener) {
    return subscribe(attacks, listener);
  }

  @Override
  public Subscription onConsume(Listener<PlayerHost.Cancellable> listener) {
    return subscribe(consumes, listener);
  }

  @Override
  public boolean supportsSendViewDistance() {
    return GET_SEND_VIEW_DISTANCE != null && SET_SEND_VIEW_DISTANCE != null;
  }

  @Override
  public int sendViewDistance(LayMonitorPlayer player) {
    if (GET_SEND_VIEW_DISTANCE == null) {
      throw new IllegalStateException("Per-player send view distance is not available");
    }
    return (int) invoke(GET_SEND_VIEW_DISTANCE, player);
  }

  @Override
  public void setSendViewDistance(LayMonitorPlayer player, int distance) {
    if (SET_SEND_VIEW_DISTANCE == null) {
      throw new IllegalStateException("Per-player send view distance is not available");
    }
    invoke(SET_SEND_VIEW_DISTANCE, player, distance);
  }

  @Override
  public boolean isChunkGenerated(GameLocation location) {
    World world = location == null || location.worldId() == null ? null : org.bukkit.Bukkit.getWorld(location.worldId());
    return world == null || world.isChunkGenerated(location.chunkX(), location.chunkZ());
  }

  @EventHandler(priority = EventPriority.LOWEST)
  public void on(PlayerMoveEvent event) {
    if (moves.isEmpty()) {
      return;
    }
    BukkitMove move = new BukkitMove(event);
    for (Listener<Move> listener : moves) {
      listener.on(move);
    }
  }

  @EventHandler(priority = EventPriority.LOWEST)
  public void on(PlayerTeleportEvent event) {
    if (teleports.isEmpty()) {
      return;
    }
    BukkitTeleport teleport = new BukkitTeleport(event);
    for (Listener<Teleport> listener : teleports) {
      listener.on(teleport);
    }
  }

  @EventHandler
  public void on(PlayerJoinEvent event) {
    LayMonitorPlayer player = new BukkitLayMonitorPlayer(event.getPlayer());
    for (Listener<LayMonitorPlayer> listener : joins) {
      listener.on(player);
    }
  }

  @EventHandler
  public void on(PlayerQuitEvent event) {
    LayMonitorPlayer player = new BukkitLayMonitorPlayer(event.getPlayer());
    for (Listener<LayMonitorPlayer> listener : quits) {
      listener.on(player);
    }
  }

  @EventHandler(priority = EventPriority.LOWEST)
  public void on(PlayerInteractEvent event) {
    if (interactions.isEmpty() || ProtectionProbe.isProbe(event)) {
      return;
    }
    dispatch(interactions, new BukkitCancellable(event.getPlayer(), event));
  }

  @EventHandler(priority = EventPriority.LOWEST)
  public void on(EntityDamageByEntityEvent event) {
    if (attacks.isEmpty()) {
      return;
    }
    Player player = playerDamager(event.getDamager());
    if (player != null) {
      dispatch(attacks, new BukkitCancellable(player, event));
    }
  }

  @EventHandler(priority = EventPriority.LOWEST)
  public void on(PlayerItemConsumeEvent event) {
    if (!consumes.isEmpty()) {
      dispatch(consumes, new BukkitCancellable(event.getPlayer(), event));
    }
  }

  private static void dispatch(List<Listener<PlayerHost.Cancellable>> listeners, BukkitCancellable event) {
    for (Listener<PlayerHost.Cancellable> listener : listeners) {
      listener.on(event);
    }
  }

  private static Player playerDamager(Entity damager) {
    if (damager instanceof Player player) {
      return player;
    }
    if (damager instanceof Projectile projectile) {
      ProjectileSource shooter = projectile.getShooter();
      if (shooter instanceof Player player) {
        return player;
      }
    }
    return null;
  }

  private synchronized <T> Subscription subscribe(List<Listener<T>> listeners, Listener<T> listener) {
    listeners.add(listener);
    subscribers++;
    if (!registered && LayMonitor.instance != null) {
      LayMonitor.instance.registerListener(this);
      registered = true;
    }
    return () -> unsubscribe(listeners, listener);
  }

  private synchronized <T> void unsubscribe(List<Listener<T>> listeners, Listener<T> listener) {
    if (!listeners.remove(listener)) {
      return;
    }
    subscribers--;
    if (subscribers <= 0 && registered) {
      registered = false;
      if (LayMonitor.instance != null) {
        LayMonitor.instance.unregisterListener(this);
      }
    }
  }

  private static Method method(String name, Class<?>... parameters) {
    try {
      return Player.class.getMethod(name, parameters);
    } catch (NoSuchMethodException unavailable) {
      return null;
    }
  }

  private static Object invoke(Method method, LayMonitorPlayer player, Object... arguments) {
    try {
      return method.invoke(player.handle(), arguments);
    } catch (IllegalAccessException failure) {
      throw new IllegalStateException(failure);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) {
        throw runtime;
      }
      if (cause instanceof Error error) {
        throw error;
      }
      throw new IllegalStateException(cause);
    }
  }

  private static final class BukkitMove implements Move {
    private final PlayerMoveEvent event;
    private final LayMonitorPlayer player;

    private BukkitMove(PlayerMoveEvent event) {
      this.event = event;
      this.player = new BukkitLayMonitorPlayer(event.getPlayer());
    }

    @Override
    public LayMonitorPlayer player() {
      return player;
    }

    @Override
    public GameLocation from() {
      return BukkitGameEntity.location(event.getFrom());
    }

    @Override
    public GameLocation to() {
      return BukkitGameEntity.location(event.getTo());
    }

    @Override
    public boolean isCancelled() {
      return event.isCancelled();
    }

    @Override
    public void cancel() {
      event.setTo(event.getFrom());
    }
  }

  private static final class BukkitTeleport implements Teleport {
    private final PlayerTeleportEvent event;
    private final LayMonitorPlayer player;

    private BukkitTeleport(PlayerTeleportEvent event) {
      this.event = event;
      this.player = new BukkitLayMonitorPlayer(event.getPlayer());
    }

    @Override
    public LayMonitorPlayer player() {
      return player;
    }

    @Override
    public GameLocation to() {
      return BukkitGameEntity.location(event.getTo());
    }

    @Override
    public boolean isCancelled() {
      return event.isCancelled();
    }

    @Override
    public void cancel() {
      event.setCancelled(true);
    }
  }

  private static final class BukkitCancellable implements PlayerHost.Cancellable {
    private final LayMonitorPlayer player;
    private final org.bukkit.event.Cancellable event;

    private BukkitCancellable(Player player, org.bukkit.event.Cancellable event) {
      this.player = new BukkitLayMonitorPlayer(player);
      this.event = event;
    }

    @Override
    public LayMonitorPlayer player() {
      return player;
    }

    @Override
    public boolean isCancelled() {
      return event.isCancelled();
    }

    @Override
    public void cancel() {
      event.setCancelled(true);
    }
  }

  private static final class BukkitPortal implements Portal {
    private final org.bukkit.event.Cancellable event;
    private final Entity entity;
    private final Location origin;
    private final Location destination;
    private final boolean player;

    private BukkitPortal(org.bukkit.event.Cancellable event, Entity entity, Location origin, Location destination, boolean player) {
      this.event = event;
      this.entity = entity;
      this.origin = origin == null ? entity.getLocation() : origin.clone();
      this.destination = destination == null ? null : destination.clone();
      this.player = player;
    }

    @Override
    public UUID entityId() {
      return entity.getUniqueId();
    }

    @Override
    public boolean isPlayer() {
      return player;
    }

    @Override
    public Object handle() {
      return entity;
    }

    @Override
    public GameLocation origin() {
      return BukkitGameEntity.location(origin);
    }

    @Override
    public GameLocation destination() {
      return BukkitGameEntity.location(destination);
    }

    @Override
    public boolean isCancelled() {
      return event.isCancelled();
    }

    @Override
    public void cancel() {
      event.setCancelled(true);
    }

    @Override
    public boolean canTravel() {
      if (entity instanceof Player traveller) {
        return traveller.isOnline() && !traveller.isDead();
      }
      return entity.isValid() && !entity.isDead();
    }

    @Override
    public CompletableFuture<Boolean> travel() {
      return EntityTeleports.teleport(LayMonitor.instance, entity, destination, PlayerTeleportEvent.TeleportCause.PLUGIN);
    }
  }
}
