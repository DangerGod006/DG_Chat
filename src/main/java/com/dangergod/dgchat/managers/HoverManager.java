package com.dangergod.dgchat.managers;

import com.dangergod.dgchat.DGChat;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Statistic;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class HoverManager {

    private final DGChat plugin;
    private final Map<UUID, CachedHover> hoverCache = new ConcurrentHashMap<>();

    public HoverManager(DGChat plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        hoverCache.clear();
    }

    // Shorthand to get hover.yml config
    private FileConfiguration cfg() {
        return plugin.getHoverConfig();
    }

    public Component buildPlayerHover(Player player) {
        if (!cfg().getBoolean("enabled", true)) {
            return plugin.parseMessage(getPlayerDisplayName(player));
        }

        UUID uuid = player.getUniqueId();
        CachedHover cached = hoverCache.get(uuid);
        long cacheDuration = cfg().getLong("cache-duration", 5000);
        if (cached != null && !cached.isExpired(cacheDuration)) {
            return cached.getComponent();
        }

        // Build synchronously on main thread — stats/economy are not async-safe
        // If called async (chat event), serve from cache; schedule a refresh for next message
        if (!plugin.getServer().isPrimaryThread()) {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                Component built = buildHoverComponent(player);
                hoverCache.put(player.getUniqueId(), new CachedHover(built));
            });
            // Return stale cache if available, otherwise plain name only on very first message
            if (cached != null) {
                return cached.getComponent();
            }
            return plugin.parseMessage(getPlayerDisplayName(player));
        }

        Component component = buildHoverComponent(player);
        hoverCache.put(uuid, new CachedHover(component));
        return component;
    }

    private Component buildHoverComponent(Player player) {
        String name = player.getName();

        String prefix = getCleanPlaceholder(player, "%luckperms_prefix%");
        String suffix = getCleanPlaceholder(player, "%luckperms_suffix%");
        String group = getCleanPlaceholder(player, "%luckperms_primary_group_name%");
        String deluxeTag = getCleanPlaceholder(player, "%deluxetags_tag%");
        String balance = getBalance(player);
        String balanceFormatted = getBalanceFormatted(player);
        String playtime = getPlaytime(player);
        String playtimeFormatted = getPlaytimeFormatted(player);
        int killsInt = player.getStatistic(Statistic.PLAYER_KILLS);
        int deathsInt = player.getStatistic(Statistic.DEATHS);
        String kills = String.valueOf(killsInt);
        String deaths = String.valueOf(deathsInt);
        String mobKills = String.valueOf(player.getStatistic(Statistic.MOB_KILLS));
        String kdRatio = deathsInt == 0 ? String.valueOf(killsInt) :
                String.format("%.2f", (double) killsInt / deathsInt);
        String world = player.getWorld().getName();
        String worldFormatted = formatWorldName(world);
        String health = String.valueOf((int) player.getHealth());
        String maxHealth = String.valueOf((int) player.getMaxHealth());
        String food = String.valueOf(player.getFoodLevel());
        String level = String.valueOf(player.getLevel());
        String ping = String.valueOf(player.getPing());
        String gamemode = player.getGameMode().name();
        gamemode = gamemode.charAt(0) + gamemode.substring(1).toLowerCase();

        boolean tournamentActive = cfg().getBoolean("tournament-mode.enabled", false);
        String tournamentStatus = tournamentActive
                ? cfg().getString("tournament-mode.active-tag", "<gold>🏆 TOURNAMENT</gold>")
                : cfg().getString("tournament-mode.inactive-tag", "<gray>No active tournament</gray>");

        List<String> lines = cfg().getStringList(tournamentActive ? "tournament-mode.lines" : "lines");
        Component hoverComponent = Component.empty();

        boolean first = true;
        for (String rawLine : lines) {
            if (rawLine.startsWith("disabled:")) {
                continue;
            }
            // Resolve %animation:Name% tokens
            if (rawLine.contains("%animation:")) {
                rawLine = plugin.getAnimationManager().resolve(rawLine, player);
            }
            String line = replacePlaceholders(
                    rawLine, name, prefix, suffix, group, deluxeTag,
                    balance, balanceFormatted, playtime, playtimeFormatted,
                    kills, deaths, mobKills, kdRatio, world, worldFormatted,
                    health, maxHealth, food, level, ping, gamemode, tournamentStatus);
            Component lineComponent = plugin.parseMessage(line);
            if (first) { hoverComponent = lineComponent; first = false; }
            else {
                hoverComponent = hoverComponent.append(Component.newline()).append(lineComponent);
            }
        }

        Component nameComponent = plugin.parseMessage(getPlayerDisplayName(player));

        String clickAction = cfg().getString("click-action", "SUGGEST");
        String command = cfg().getString("suggest-command", "/msg %player% ")
                .replace("%player%", name);

        ClickEvent clickEvent;
        switch (clickAction.toUpperCase()) {
            case "RUN":
            case "RUN_COMMAND":
                clickEvent = ClickEvent.runCommand(command);
                break;
            case "OPEN_URL":
                clickEvent = ClickEvent.openUrl(cfg().getString("url", "https://example.com"));
                break;
            case "COPY":
            case "COPY_TO_CLIPBOARD":
                clickEvent = ClickEvent.copyToClipboard(name);
                break;
            default: // SUGGEST
                clickEvent = ClickEvent.suggestCommand(command);
                break;
        }

        return nameComponent
                .hoverEvent(HoverEvent.showText(hoverComponent))
                .clickEvent(clickEvent);
    }

    private String replacePlaceholders(String line, String name, String prefix,
                                       String suffix, String group, String deluxeTag,
                                       String balance, String balanceFormatted,
                                       String playtime, String playtimeFormatted,
                                       String kills, String deaths, String mobKills, String kdRatio,
                                       String world, String worldFormatted,
                                       String health, String maxHealth,
                                       String food, String level, String ping, String gamemode,
                                       String tournamentStatus) {
        return line
                .replace("%player_name%", name).replace("%player%", name).replace("%name%", name)
                .replace("%luckperms_prefix%", prefix).replace("%prefix%", prefix)
                .replace("%luckperms_suffix%", suffix).replace("%suffix%", suffix)
                .replace("%luckperms_primary_group_name%", group).replace("%group%", group).replace("%rank%", group)
                .replace("%deluxetags_tag%", deluxeTag).replace("%tag%", deluxeTag)
                .replace("%balance%", balance).replace("%money%", balance)
                .replace("%vault_eco_balance%", balance)
                .replace("%vault_eco_balance_formatted%", balanceFormatted)
                .replace("%balance_formatted%", balanceFormatted)
                .replace("%playtime%", playtime).replace("%statistic_hours_played%", playtime)
                .replace("%playtime_formatted%", playtimeFormatted)
                .replace("%kills%", kills).replace("%statistic_player_kills%", kills)
                .replace("%deaths%", deaths).replace("%statistic_deaths%", deaths)
                .replace("%mob_kills%", mobKills)
                .replace("%kd_ratio%", kdRatio)
                .replace("%world%", world).replace("%player_world%", world)
                .replace("%world_formatted%", worldFormatted)
                .replace("%health%", health).replace("%max_health%", maxHealth)
                .replace("%food%", food).replace("%level%", level)
                .replace("%ping%", ping).replace("%player_ping%", ping)
                .replace("%gamemode%", gamemode).replace("%player_gamemode%", gamemode)
                .replace("%tournament_status%", tournamentStatus);
    }

    private String getPlayerDisplayName(Player player) {
        String displayNameFormat = cfg().getString("display-name", "%prefix%%player_name%%suffix%");
        boolean showTag = cfg().getBoolean("show-tag", true);

        String prefix = getCleanPlaceholder(player, "%luckperms_prefix%");
        String suffix = getCleanPlaceholder(player, "%luckperms_suffix%");
        String deluxeTag = showTag ? getCleanPlaceholder(player, "%deluxetags_tag%") : "";

        String result = displayNameFormat
                .replace("%prefix%", prefix)
                .replace("%player_name%", player.getName())
                .replace("%suffix%", suffix);

        if (showTag && !deluxeTag.isEmpty()) {
            result += " " + deluxeTag;
        }

        return result;
    }

    private String getCleanPlaceholder(Player player, String placeholder) {
        String value = plugin.getPlaceholder(player, placeholder);
        return (value.equals(placeholder) || value.isEmpty()) ? "" : value;
    }

    private String getBalance(Player player) {
        if (plugin.getEconomy() != null) {
            return String.format("%,.2f", plugin.getEconomy().getBalance(player));
        }
        return "N/A";
    }

    private String getBalanceFormatted(Player player) {
        if (plugin.getEconomy() != null) {
            return formatNumber(plugin.getEconomy().getBalance(player));
        }
        return "N/A";
    }

    private String formatNumber(double number) {
        if (number >= 1_000_000_000) {
            return String.format("%.1fB", number / 1_000_000_000);
        }
        if (number >= 1_000_000) {
            return String.format("%.1fM", number / 1_000_000);
        }
        if (number >= 1_000) {
            return String.format("%.1fK", number / 1_000);
        }
        return String.format("%.2f", number);
    }

    private String getPlaytime(Player player) {
        String playtime = plugin.getPlaceholder(player, "%statistic_hours_played%");
        if (playtime.equals("%statistic_hours_played%")) {
            int hours = player.getStatistic(Statistic.PLAY_ONE_MINUTE) / 20 / 60 / 60;
            return String.valueOf(hours);
        }
        return playtime;
    }

    private String getPlaytimeFormatted(Player player) {
        int totalSeconds = player.getStatistic(Statistic.PLAY_ONE_MINUTE) / 20;
        int days = totalSeconds / 86400;
        int hours = (totalSeconds % 86400) / 3600;
        int minutes = (totalSeconds % 3600) / 60;
        if (days > 0) {
            return String.format("%dd %dh %dm", days, hours, minutes);
        }
        if (hours > 0) {
            return String.format("%dh %dm", hours, minutes);
        }
        return String.format("%dm", minutes);
    }

    private String formatWorldName(String world) {
        switch (world.toLowerCase()) {
            case "world": return "Overworld";
            case "world_nether": return "Nether";
            case "world_the_end": return "The End";
            default:
                StringBuilder sb = new StringBuilder();
                for (String w : world.replace("_", " ").split(" ")) {
                    if (!w.isEmpty()) {
                        sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1).toLowerCase()).append(" ");
                    }
                }
                return sb.toString().trim();
        }
    }

    public void invalidateCache(Player player) {
        hoverCache.remove(player.getUniqueId());
    }

    public void clearCache() {
        hoverCache.clear();
    }

    private static class CachedHover {
        private final Component component;
        private final long timestamp;

        CachedHover(Component component) {
            this.component = component;
            this.timestamp = System.currentTimeMillis();
        }

        Component getComponent() { return component; }

        boolean isExpired(long duration) {
            return System.currentTimeMillis() - timestamp > duration;
        }
    }
}
