package dev.vex.showcase.util;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ShowcaseEntityTag {
    private static final Set<UUID> ENTITIES = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> PENDING_REMOVALS = ConcurrentHashMap.newKeySet();
    private static final ConcurrentHashMap<UUID, Entity> REFERENCES = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<UUID, UUID> OWNERS = new ConcurrentHashMap<>();

    private static NamespacedKey showcaseKey;
    private static NamespacedKey ownerKey;

    private ShowcaseEntityTag() {
    }

    public static void initialize(Plugin plugin) {
        showcaseKey = new NamespacedKey(plugin, "showcase_entity");
        ownerKey = new NamespacedKey(plugin, "owner_uuid");
    }

    public static <T extends Entity> T tag(T entity, UUID owner) {
        entity.getPersistentDataContainer().set(showcaseKey, PersistentDataType.BYTE, (byte) 1);
        entity.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, owner.toString());
        UUID entityId = entity.getUniqueId();
        ENTITIES.add(entityId);
        REFERENCES.put(entityId, entity);
        OWNERS.put(entityId, owner);
        return entity;
    }

    public static void remove(Entity entity) {
        if (entity == null) return;
        UUID entityId = entity.getUniqueId();
        if (!ENTITIES.contains(entityId) || !PENDING_REMOVALS.add(entityId)) return;

        // Entity removal must run on its owning region under Folia.
        var task = entity.getScheduler().run(JavaPlugin.getProvidingPlugin(ShowcaseEntityTag.class), scheduled -> {
            if (REFERENCES.containsKey(entityId)) entity.remove();
            forget(entityId);
        }, () -> forget(entityId));
        if (task == null) forget(entityId);
    }

    public static void clearPlayerEntities(UUID owner) {
        for (var entry : OWNERS.entrySet()) {
            if (!owner.equals(entry.getValue())) continue;
            Entity entity = REFERENCES.get(entry.getKey());
            if (entity != null) remove(entity);
        }
    }

    public static void clearAllImmediate() {
        for (Entity entity : List.copyOf(REFERENCES.values())) entity.remove();
        ENTITIES.clear();
        REFERENCES.clear();
        OWNERS.clear();
        PENDING_REMOVALS.clear();
    }

    private static void forget(UUID entityId) {
        ENTITIES.remove(entityId);
        REFERENCES.remove(entityId);
        OWNERS.remove(entityId);
        PENDING_REMOVALS.remove(entityId);
    }
}
