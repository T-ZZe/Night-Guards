package fr.nightguard.utils;

import org.bukkit.entity.Player;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Exemptions administratives : permission {@code nightguard.bypass} ou bypass temporaire via /ng bypass. */
public final class Exemptions {

    private final Set<UUID> runtimeBypass = ConcurrentHashMap.newKeySet();

    public boolean isExempt(Player player) {
        return runtimeBypass.contains(player.getUniqueId()) || player.hasPermission("nightguard.bypass");
    }

    /** Bascule le bypass temporaire. Retourne le nouvel état (true = exempté). */
    public boolean toggle(UUID uuid) {
        if (runtimeBypass.remove(uuid)) {
            return false;
        }
        runtimeBypass.add(uuid);
        return true;
    }

    public boolean hasRuntimeBypass(UUID uuid) {
        return runtimeBypass.contains(uuid);
    }

    public void forget(UUID uuid) {
        runtimeBypass.remove(uuid);
    }
}
