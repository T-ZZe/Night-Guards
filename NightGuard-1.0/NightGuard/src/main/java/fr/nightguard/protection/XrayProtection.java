package fr.nightguard.protection;

import fr.nightguard.NightGuard;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Vérifie que l'Anti-Xray natif de Paper est actif et correctement configuré, et prévient le staff
 * dans le cas contraire. Ne modifie jamais les fichiers de Paper.
 *
 * <p>Limite : un plugin ne peut pas empêcher un Xray de fonctionner ; seule l'obfuscation côté
 * serveur (Paper) empêche le client de recevoir les positions réelles des minerais.
 */
public final class XrayProtection {

    private final NightGuard plugin;
    private volatile List<AntiXrayInspector.WorldReport> lastReports = List.of();

    public XrayProtection(NightGuard plugin) {
        this.plugin = plugin;
    }

    public boolean isEnabled() {
        return plugin.settings().xrayEnabled;
    }

    public List<AntiXrayInspector.WorldReport> reports() {
        return lastReports;
    }

    /** Inspecte tous les mondes chargés. Lecture de quelques petits fichiers YAML : à appeler hors tick critique. */
    public List<AntiXrayInspector.WorldReport> inspectAll() {
        File root = Bukkit.getWorldContainer().getAbsoluteFile();
        List<AntiXrayInspector.WorldReport> out = new ArrayList<>();
        for (World world : Bukkit.getWorlds()) {
            out.add(AntiXrayInspector.inspect(root, world.getName(), world.getWorldFolder(),
                    plugin.settings().xrayExpectedBlocks));
        }
        lastReports = List.copyOf(out);
        return lastReports;
    }

    /** Inspecte et journalise un résumé en console ; prévient le staff connecté. */
    public void checkAndReport() {
        if (!isEnabled()) {
            return;
        }
        List<AntiXrayInspector.WorldReport> reports = inspectAll();
        for (AntiXrayInspector.WorldReport r : reports) {
            if (!r.fullyProtected()) {
                Map<String, String> ph = placeholders(r);
                plugin.getLogger().warning(plugin.messages().plain(r.enabled() ? "xray.incomplete" : "xray.disabled", ph));
                plugin.alerts().sendNotification(r.enabled() ? "xray.incomplete" : "xray.disabled", ph);
            }
        }
    }

    /** Rappel envoyé à un membre du staff qui se connecte (si des mondes ne sont pas protégés). */
    public void remindStaff(Player staff) {
        if (!isEnabled() || !plugin.settings().xrayNotifyOnJoin) {
            return;
        }
        for (AntiXrayInspector.WorldReport r : lastReports) {
            if (!r.fullyProtected()) {
                plugin.alerts().sendNotificationTo(staff, r.enabled() ? "xray.incomplete" : "xray.disabled", placeholders(r));
            }
        }
    }

    public static Map<String, String> placeholders(AntiXrayInspector.WorldReport r) {
        Map<String, String> ph = new LinkedHashMap<>();
        ph.put("world", r.world());
        ph.put("mode", String.valueOf(r.engineMode()));
        ph.put("missing", String.join(", ", r.missingBlocks()));
        return ph;
    }
}
