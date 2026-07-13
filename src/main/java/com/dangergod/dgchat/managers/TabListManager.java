package com.dangergod.dgchat.managers;

import com.dangergod.dgchat.DGChat;
import net.kyori.adventure.text.Component;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.cacheddata.CachedMetaData;
import net.luckperms.api.model.user.User;
import net.luckperms.api.query.QueryOptions;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.*;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Full TAB-style TabList manager:
 * - Animated header/footer with per-player placeholder resolution
 * - Condition-based designs (first match wins, like TAB)
 * - Tablist name formatting (prefix + name + suffix)
 * - Scoreboard team sorting + collision + nametag visibility
 */
public class TabListManager {

    private final DGChat plugin;
    private FileConfiguration cfg;
    private BukkitTask updateTask;
    private Scoreboard scoreboard;

    // Per-player animation frame indices (per design key)
    private final Map<UUID, Map<String, Integer>> headerFrameIndex = new ConcurrentHashMap<>();
    private final Map<UUID, Map<String, Integer>> footerFrameIndex = new ConcurrentHashMap<>();

    public TabListManager(DGChat plugin) {
        this.plugin = plugin;
        this.cfg = plugin.getTabListConfig();
        if (plugin.getNameTagManager() != null) {
            this.scoreboard = plugin.getNameTagManager().getScoreboard();
        }
    }

    public void reload() {
        this.cfg = plugin.getTabListConfig();
        if (this.scoreboard == null && plugin.getNameTagManager() != null) {
            this.scoreboard = plugin.getNameTagManager().getScoreboard();
        }
        stopTask();
        headerFrameIndex.clear();
        footerFrameIndex.clear();
        if (!isEnabled()) return;

        applyTeamOptions();
        for (Player player : Bukkit.getOnlinePlayers()) {
            updateTabListName(player);
            sendHeaderFooter(player);
        }
        startTask();
    }

    public void onJoin(Player player) {
        if (!isEnabled()) return;
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;
            updateTabListName(player);
            sendHeaderFooter(player);
        }, 2L);
    }

    public void onQuit(Player player) {
        headerFrameIndex.remove(player.getUniqueId());
        footerFrameIndex.remove(player.getUniqueId());
    }

    public void startTask() {
        if (!isEnabled()) return;
        int interval = cfg.getInt("header-footer.update-interval", 20);
        updateTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (cfg.getBoolean("header-footer.enabled", true)) {
                    sendHeaderFooter(player);
                }
                updateTabListName(player);
            }
        }, interval, interval);
    }

    public void stopTask() {
        if (updateTask != null && !updateTask.isCancelled()) {
            updateTask.cancel();
            updateTask = null;
        }
    }

    public void startHeaderFooterTask() { startTask(); }
    public void stopHeaderFooterTask()  { stopTask(); }

    public void sendHeaderFooter(Player player) {
        if (!cfg.getBoolean("header-footer.enabled", true)) return;
        ConfigurationSection designs = cfg.getConfigurationSection("header-footer.designs");
        if (designs == null) return;

        List<String> headerLines = null;
        List<String> footerLines = null;
        String matchedKey = null;

        for (String key : designs.getKeys(false)) {
            ConfigurationSection design = designs.getConfigurationSection(key);
            if (design == null) continue;
            String condition = design.getString("display-condition", "");
            if (!condition.isEmpty() && !evalCondition(player, condition)) continue;
            headerLines = design.getStringList("header");
            footerLines = design.getStringList("footer");
            matchedKey = key;
            break;
        }

        if (headerLines == null || matchedKey == null) return;
        player.sendPlayerListHeaderAndFooter(
                buildAnimatedLines(player, headerLines, headerFrameIndex, matchedKey),
                buildAnimatedLines(player, footerLines != null ? footerLines : List.of(), footerFrameIndex, matchedKey)
        );
    }

    private Component buildAnimatedLines(Player player, List<String> lines,
                                         Map<UUID, Map<String, Integer>> frameMap,
                                         String designKey) {
        if (lines.isEmpty()) return Component.empty();
        Map<String, Integer> playerFrames = frameMap.computeIfAbsent(player.getUniqueId(), k -> new HashMap<>());
        Component result = Component.empty();
        boolean first = true;
        int lineIdx = 0;
        for (String rawLine : lines) {
            // FIXED: Changed split from | to <f> to allow visual pipes in config
            String[] frames = rawLine.split("<f>", -1);
            String frameKey = designKey + ":" + lineIdx;
            int idx = playerFrames.getOrDefault(frameKey, 0);
            String frame = frames[idx % frames.length];
            playerFrames.put(frameKey, (idx + 1) % frames.length);

            Component c = plugin.parseMessage(toMiniMessage(resolve(player, frame)));
            result = first ? c : result.append(Component.newline()).append(c);
            first = false;
            lineIdx++;
        }
        return result;
    }

    public void updateTabListName(Player player) {
        if (!cfg.getBoolean("tablist-name-formatting.enabled", true)) return;
        String prefix = resolve(player, cfg.getString("tablist-name-formatting.format.prefix", "%luckperms_prefix%"));
        String name   = resolve(player, cfg.getString("tablist-name-formatting.format.name",   "%player_name%"));
        String suffix = resolve(player, cfg.getString("tablist-name-formatting.format.suffix", ""));
        player.playerListName(plugin.parseMessage(toMiniMessage(prefix + name + suffix)));
    }

    private void applyTeamOptions() {
        if (scoreboard == null || !cfg.getBoolean("scoreboard-teams.enabled", true)) return;
        boolean collision     = cfg.getBoolean("scoreboard-teams.enable-collision", true);
        boolean invisibleTags = cfg.getBoolean("scoreboard-teams.invisible-nametags", false);
        for (Team team : scoreboard.getTeams()) {
            team.setOption(Team.Option.COLLISION_RULE, collision ? Team.OptionStatus.ALWAYS : Team.OptionStatus.NEVER);
            team.setOption(Team.Option.NAME_TAG_VISIBILITY, invisibleTags ? Team.OptionStatus.NEVER : Team.OptionStatus.ALWAYS);
        }
    }

    private boolean evalCondition(Player player, String condition) {
        if (condition.startsWith("permission:")) return player.hasPermission(condition.substring(11).trim());
        if (condition.contains("!=")) {
            String[] p = condition.split("!=", 2);
            return !resolve(player, p[0].trim()).equalsIgnoreCase(p[1].trim());
        }
        if (condition.contains("=")) {
            String[] p = condition.split("=", 2);
            return resolve(player, p[0].trim()).equalsIgnoreCase(p[1].trim());
        }
        return false;
    }

    public String resolve(Player player, String input) {
        if (input == null || input.isEmpty()) return "";
        if (input.contains("%animation:")) input = plugin.getAnimationManager().resolve(input, player);
        
        // Manual replacements
        input = input.replace("%player_name%", player.getName())
                .replace("%player%", player.getName())
                .replace("%ping%", String.valueOf(player.getPing()))
                .replace("%world%", player.getWorld().getName())
                .replace("%health%", String.valueOf((int) player.getHealth()))
                .replace("%level%", String.valueOf(player.getLevel()))
                .replace("%online%", String.valueOf(Bukkit.getOnlinePlayers().size()))
                .replace("%tps%", getTps())
                .replace("%group%", getLuckPermsGroup(player))
                .replace("%luckperms_prefix%", getLPPrefix(player))
                .replace("%luckperms_suffix%", getLPSuffix(player))
                .replace("%luckperms_primary_group_name%", getLuckPermsGroup(player));

        // Then apply PlaceholderAPI if available
        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            input = me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, input);
        }
        
        return input;
    }

    private String getLPPrefix(Player player) {
        try {
            User user = getLPUser(player);
            if (user == null) return "";
            
            LuckPerms lp = Bukkit.getServicesManager().getRegistration(LuckPerms.class).getProvider();
            if (lp == null) return "";
            QueryOptions queryOptions = lp.getContextManager().getQueryOptions(player);
            
            String val = user.getCachedData().getMetaData(queryOptions).getPrefix();
            return val != null ? val : "";
        } catch (Exception e) { return ""; }
    }

    private String getLPSuffix(Player player) {
        try {
            User user = getLPUser(player);
            if (user == null) return "";
            
            LuckPerms lp = Bukkit.getServicesManager().getRegistration(LuckPerms.class).getProvider();
            if (lp == null) return "";
            QueryOptions queryOptions = lp.getContextManager().getQueryOptions(player);
            
            String val = user.getCachedData().getMetaData(queryOptions).getSuffix();
            return val != null ? val : "";
        } catch (Exception e) { return ""; }
    }

    public String getLuckPermsGroup(Player player) {
        try {
            User user = getLPUser(player);
            if (user == null) return "default";
            String g = user.getPrimaryGroup();
            return g != null ? g : "default";
        } catch (Exception e) { return "default"; }
    }

    private User getLPUser(Player player) {
        RegisteredServiceProvider<LuckPerms> p = Bukkit.getServicesManager().getRegistration(LuckPerms.class);
        if (p == null) return null;
        return p.getProvider().getUserManager().getUser(player.getUniqueId());
    }

    public String toMiniMessage(String input) {
        if (input == null || input.isEmpty()) return "";
        input = input.replaceAll("&#([0-9A-Fa-f]{6})", "<#$1>");
        input = input.replaceAll("&x&([0-9A-Fa-f])&([0-9A-Fa-f])&([0-9A-Fa-f])&([0-9A-Fa-f])&([0-9A-Fa-f])&([0-9A-Fa-f])", "<#$1$2$3$4$5$6>");
        return input.replace("&0","<black>").replace("&1","<dark_blue>").replace("&2","<dark_green>")
                .replace("&3","<dark_aqua>").replace("&4","<dark_red>").replace("&5","<dark_purple>")
                .replace("&6","<gold>").replace("&7","<gray>").replace("&8","<dark_gray>")
                .replace("&9","<blue>").replace("&a","<green>").replace("&b","<aqua>")
                .replace("&c","<red>").replace("&d","<light_purple>").replace("&e","<yellow>")
                .replace("&f","<white>").replace("&k","<obfuscated>").replace("&l","<bold>")
                .replace("&m","<strikethrough>").replace("&n","<underlined>")
                .replace("&o","<italic>").replace("&r","<reset>");
    }

    private String getTps() {
        try { return String.format("%.1f", Math.min(20.0, Bukkit.getServer().getTPS()[0])); }
        catch (Exception e) { return "20.0"; }
    }

    private boolean isEnabled() { return cfg.getBoolean("enabled", true); }
    public Scoreboard getScoreboard() { return scoreboard; }
}
