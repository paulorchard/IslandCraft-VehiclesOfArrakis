import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.util.ChunkUtil;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.asset.type.model.config.ModelAsset;
import com.hypixel.hytale.server.core.entity.entities.player.movement.MovementConfig;
import com.hypixel.hytale.server.core.modules.entity.component.BoundingBox;
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.NPCPlugin;
import org.joml.Vector3d;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/** Test harness only: spawns every vehicle in the default world, lets it stand, and reports what the server made of it. */
public class VehiclesProbe extends JavaPlugin {
    static final String[] IDS = {"Arrakis_Trike", "Arrakis_Quadcar", "Arrakis_Tank", "Arrakis_Ornithopter"};
    public VehiclesProbe(JavaPluginInit init) { super(init); }
    @Override protected void start() { Thread t = new Thread(this::run, "VehiclesProbe"); t.setDaemon(true); t.start(); }
    static <T> T on(World w, Callable<T> c) throws Exception { CompletableFuture<T> f = new CompletableFuture<>(); w.execute(() -> { try { f.complete(c.call()); } catch (Throwable e) { f.completeExceptionally(e); } }); return f.get(60, TimeUnit.SECONDS); }
    static String line(boolean ok, String s) { return (ok ? "PASS " : "FAIL ") + s + "\n"; }
    /** Keeps the ground round the spawn awake: with no player near, the server puts it to sleep, and its entities with it. */
    static Void wake(World w, Vector3d p) {
        var chunks = w.getChunkStore();
        var asleep = com.hypixel.hytale.server.core.universe.world.storage.ChunkStore.REGISTRY.getNonTickingComponentType();
        for (int dy = -32; dy <= 32; dy += 32) {
            var section = chunks.getChunkSectionReferenceAtBlock((int) Math.floor(p.x), (int) p.y + dy, (int) Math.floor(p.z));
            if (section != null && section.isValid()) chunks.getStore().tryRemoveComponent(section, asleep);
        }
        var chunk = chunks.getChunkReference(ChunkUtil.indexChunkFromBlock((int) Math.floor(p.x), (int) Math.floor(p.z)));
        if (chunk != null && chunk.isValid()) chunks.getStore().tryRemoveComponent(chunk, asleep);
        return null;
    }
    /** Stands a player beside the vehicle and checks that it offers itself to be used, as it must before a client can mount it. */
    static String offered(World w, Ref<EntityStore> vehicle, Vector3d p, String id, com.hypixel.hytale.protocol.GameMode mode) throws Exception {
        Ref<EntityStore> player = on(w, () -> {
            var h = EntityStore.REGISTRY.newHolder();
            var body = new com.hypixel.hytale.server.core.entity.entities.Player();
            var f = com.hypixel.hytale.server.core.entity.entities.Player.class.getDeclaredField("gameMode"); f.setAccessible(true); f.set(body, mode);
            h.addComponent(TransformComponent.getComponentType(), new TransformComponent(new Vector3d(p.x + 4, p.y + 1, p.z), new Rotation3f()));
            var r = w.getEntityStore().getStore().addEntity(h, com.hypixel.hytale.component.AddReason.SPAWN);
            // Added afterwards, so the systems that greet a joining player, and need a connection, leave it alone.
            w.getEntityStore().getStore().putComponent(r, com.hypixel.hytale.server.core.entity.entities.Player.getComponentType(), body);
            return r;
        });
        for (int i = 0; i < 20; i++) { Thread.sleep(50); on(w, () -> wake(w, p)); }
        return on(w, () -> {
            Store<EntityStore> s = w.getEntityStore().getStore();
            if (!vehicle.isValid() || !player.isValid()) return line(false, id + " or the stand-in player vanished (" + mode + ")");
            boolean use = com.hypixel.hytale.server.npc.role.support.StateSupport.get(vehicle, s).willInteractWith(player);
            s.removeEntity(player, com.hypixel.hytale.component.RemoveReason.REMOVE);
            return line(use, id + " can be used by a player in " + mode);
        });
    }
    private void run() {
        StringBuilder out = new StringBuilder();
        try {
            World world = null;
            for (int i = 0; i < 600 && world == null; i++) { world = Universe.get() == null ? null : Universe.get().getDefaultWorld(); if (world == null) Thread.sleep(200); }
            final World w = Objects.requireNonNull(world);
            for (int i = 0; i < 100 && w.getWorldConfig().getSpawnProvider() == null; i++) Thread.sleep(200);
            Thread.sleep(2000);
            w.getWorldConfig().setCanUnloadChunks(false); // no player is near to keep them
            Vector3d p = new Vector3d(w.getWorldConfig().getSpawnProvider().getSpawnPointAsync(w, UUID.randomUUID()).get().getPosition());
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) w.getChunkStore().getChunkReferenceAsync(ChunkUtil.indexChunk(Math.floorDiv((int) p.x, 32) + dx, Math.floorDiv((int) p.z, 32) + dz), 32 | 4).get(90, TimeUnit.SECONDS);
            for (int y = -32; y <= 32; y += 32) w.getChunkStore().getChunkSectionReferenceAtBlockAsync((int) Math.floor(p.x), (int) p.y + y, (int) Math.floor(p.z)).get(90, TimeUnit.SECONDS);
            for (String id : IDS) {
                ModelAsset m = ModelAsset.getAssetMap().getAsset(id);
                out.append(line(m != null, id + " model asset" + (m == null ? "" : ": " + m.getModel() + ", attachments " + m.getDefaultAttachments().length + ", animations " + m.getAnimationSetMap().size())));
                MovementConfig c = MovementConfig.getAssetMap().getAsset(id);
                out.append(line(c != null, id + " movement config" + (c == null ? "" : ": speed " + c.getBaseSpeed() + ", sprint x" + c.getForwardSprintSpeedMultiplier() + ", fly " + c.getFly() + " " + c.getHorizontalFlySpeed())));
                out.append(line(Item.getAssetMap().getAsset(id) != null, id + " item"));
                int role = NPCPlugin.get().getIndex(id);
                boolean valid = role >= 0 && NPCPlugin.get().tryGetCachedValidRole(role) != null;
                out.append(line(valid, id + " role is valid"));
                if (!valid) continue;
                Ref<EntityStore> ref = on(w, () -> { wake(w, p); return NPCPlugin.get().spawnEntity(w.getEntityStore().getStore(), role, new Vector3d(p.x, p.y + 0.5, p.z), new Rotation3f(), null, null).first(); });
                for (int i = 0; i < 40; i++) { Thread.sleep(50); on(w, () -> wake(w, p)); }
                // Off unless -Dprobe.player=true: the stand-in player cannot be saved, which stops the world thread (seen 2026-12-22).
                if (Boolean.getBoolean("probe.player")) for (var mode : new com.hypixel.hytale.protocol.GameMode[] {com.hypixel.hytale.protocol.GameMode.Adventure, com.hypixel.hytale.protocol.GameMode.Creative}) out.append(offered(w, ref, p, id, mode));
                out.append(on(w, () -> {
                    if (!ref.isValid()) return line(false, id + " vanished after spawning");
                    Store<EntityStore> s = w.getEntityStore().getStore();
                    var b = s.getComponent(ref, BoundingBox.getComponentType()).getBoundingBox();
                    var at = s.getComponent(ref, TransformComponent.getComponentType()).getPosition();
                    var model = s.getComponent(ref, ModelComponent.getComponentType()).getModel();
                    boolean still = Math.hypot(at.x() - p.x, at.z() - p.z) < 1.5 && Math.abs(at.y() - p.y) < 3;
                    String name = s.getComponent(ref, com.hypixel.hytale.server.npc.components.NPCComponent.getComponentType()).getRole().getRoleName();
                    String r = line(id.equals(name), id + " has the role name the camera looks for: " + name) + line(still, String.format("%s stands at %.2f %.2f %.2f, spawned at %.2f %.2f %.2f", id, at.x(), at.y(), at.z(), p.x, p.y, p.z))
                            + line(id.equals(model.getModelAssetId()) && Math.abs(model.getScale() - 2) < 1e-3, id + " wears " + model.getModelAssetId() + " at scale " + model.getScale()
                            + String.format(", hitbox %.2f x %.2f x %.2f blocks", b.width(), b.height(), b.depth()));
                    s.removeEntity(ref, com.hypixel.hytale.component.RemoveReason.REMOVE);
                    return r;
                }));
            }
        } catch (Throwable e) { java.io.StringWriter sw = new java.io.StringWriter(); e.printStackTrace(new java.io.PrintWriter(sw)); out.append("FAIL ").append(sw); }
        try { Files.writeString(Paths.get(System.getProperty("probe.out", "probe.txt")), out.toString()); } catch (Exception ignored) {}
    }
}
