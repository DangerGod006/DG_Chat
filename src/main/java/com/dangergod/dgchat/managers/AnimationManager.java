package com.dangergod.dgchat.managers;

import com.dangergod.dgchat.DGChat;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * TAB-exact animation system.
 *
 * animations.yml format (identical to TAB):
 *   AnimationName:
 *     change-interval: 400        # milliseconds per frame
 *     texts:
 *       - "frame 1"
 *       - "frame 2"
 *
 * Usage in any config (tablist, bossbar, hover, etc.):
 *   %animation:AnimationName%
 *
 * All animations share a global loop timer that starts at plugin load,
 * so animations with equal (frames × interval) stay synchronized — exactly
 * how TAB does it.
 */
public class AnimationManager {

    private final DGChat plugin;

    /** Global start time — all animations reference this for sync */
    private long startTime;

    /** Loaded animation definitions: name → AnimEntry */
    private final Map<String, AnimEntry> animations = new LinkedHashMap<>();

    /** Periodic task that ticks the animation loop for placeholder resolution */
    private BukkitTask tickTask;

    public AnimationManager(DGChat plugin) {
        this.plugin = plugin;
        load();
    }

    // ═══════════════════════════════════════════════════════════
    // LIFECYCLE
    // ═══════════════════════════════════════════════════════════

    public void load() {
        animations.clear();
        stopTickTask();
        startTime = System.currentTimeMillis();

        File file = new File(plugin.getDataFolder(), "animations.yml");
        if (!file.exists()) {
            plugin.saveResource("animations.yml", false);
        }
        FileConfiguration cfg = YamlConfiguration.loadConfiguration(file);

        for (String name : cfg.getKeys(false)) {
            ConfigurationSection sec = cfg.getConfigurationSection(name);
            if (sec == null) {
                continue;
            }
            int interval = sec.getInt("change-interval", 1000);
            if (interval <= 0) {
                interval = 1000;
            }
            List<String> texts = sec.getStringList("texts");
            if (texts.isEmpty()) {
                texts = Collections.singletonList("&c<empty animation: " + name + ">");
            }
            animations.put(name, new AnimEntry(name, interval, texts));
        }

        if (!animations.isEmpty()) {
            startTickTask();
        }

        plugin.getLogger().info("[DGChat] Loaded " + animations.size() + " animation(s) from animations.yml");
    }

    public void reload() {
        load();
    }

    public void unload() {
        stopTickTask();
        animations.clear();
    }

    // ═══════════════════════════════════════════════════════════
    // PLACEHOLDER RESOLUTION
    // Called by any manager to replace %animation:Name% tokens
    // ═══════════════════════════════════════════════════════════

    /**
     * Replaces all %animation:Name% tokens in the input string with
     * the current frame for that animation, based on global loop time.
     * Supports PlaceholderAPI placeholders inside frame texts.
     */
    public String resolve(String input, Player player) {
        if (input == null || !input.contains("%animation:")) {
            return input;
        }

        long loopTime = System.currentTimeMillis() - startTime;

        for (Map.Entry<String, AnimEntry> entry : animations.entrySet()) {
            String placeholder = "%animation:" + entry.getKey() + "%";
            if (!input.contains(placeholder)) {
                continue;
            }
            String frame = entry.getValue().getCurrentFrame(loopTime);
            // Resolve PAPI placeholders inside the frame
            if (player != null && org.bukkit.Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
                frame = me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, frame);
            }
            input = input.replace(placeholder, frame);
        }
        return input;
    }

    /** Resolve without a player (for server-wide animations with no per-player placeholders) */
    public String resolve(String input) {
        return resolve(input, null);
    }

    // ═══════════════════════════════════════════════════════════
    // TICK TASK — drives tablist/bossbar/nametag refreshes
    // Fires every 50ms (1 tick) so sub-second animations stay smooth
    // ═══════════════════════════════════════════════════════════

    private void startTickTask() {
        stopTickTask();
        // Refresh tablist/bossbar at fastest animation interval — minimum 1 tick
        int fastestInterval = animations.values().stream()
                .mapToInt(a -> a.intervalMs)
                .min().orElse(1000);
        // Convert ms → ticks (20 ticks = 1000ms), minimum 1
        long ticks = Math.max(1L, fastestInterval / 50L);

        tickTask = org.bukkit.Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            // Trigger tablist header/footer refresh for all players
            for (Player p : org.bukkit.Bukkit.getOnlinePlayers()) {
                plugin.getTabListManager().sendHeaderFooter(p);
            }
        }, ticks, ticks);
    }

    private void stopTickTask() {
        if (tickTask != null && !tickTask.isCancelled()) {
            tickTask.cancel();
            tickTask = null;
        }
    }

    // ═══════════════════════════════════════════════════════════
    // GETTERS
    // ═══════════════════════════════════════════════════════════

    public Map<String, AnimEntry> getAnimations() { return Collections.unmodifiableMap(animations); }
    public boolean hasAnimation(String name) { return animations.containsKey(name); }
    public long getLoopTime() { return System.currentTimeMillis() - startTime; }

    // ═══════════════════════════════════════════════════════════
    // INNER: AnimEntry — one animation definition
    // Matches TAB's Animation class logic exactly:
    //   frame = loopTime % (frameCount * interval) / interval
    // ═══════════════════════════════════════════════════════════

    public static class AnimEntry {

        public final String name;
        public final int intervalMs;
        public final String[] frames;

        AnimEntry(String name, int intervalMs, List<String> texts) {
            this.name = name;
            this.intervalMs = intervalMs;
            this.frames = texts.toArray(new String[0]);
        }

        /**
         * Returns the current frame based on global loop time.
         * Identical formula to TAB's Animation.getMessage():
         *   index = (loopTime % (frameCount * interval)) / interval
         */
        public String getCurrentFrame(long loopTime) {
            int index = (int) ((loopTime % ((long) frames.length * intervalMs)) / intervalMs);
            return frames[index];
        }

        public int getFrameCount() { return frames.length; }
        public long getTotalDurationMs() { return (long) frames.length * intervalMs; }
    }
}
