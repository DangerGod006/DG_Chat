package com.dangergod.dgchat.managers;

import com.dangergod.dgchat.DGChat;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;

public class RestartManager {

    private final DGChat plugin;
    private BukkitTask countdownTask;
    private BukkitTask actionBarTask;
    private BossBar bossBar;

    private int remainingSeconds;
    private int totalSeconds;
    private String reason;
    private boolean active = false;

    // Broadcast intervals (seconds remaining → broadcast)
    private static final int[] BROADCAST_AT = {3600, 1800, 900, 600, 300, 240, 180, 120, 60, 30, 15, 10, 9, 8, 7, 6, 5, 4, 3, 2, 1};

    public RestartManager(DGChat plugin) {
        this.plugin = plugin;
    }

    // ═══════════════════════════════════════════════════════════
    // START / CANCEL
    // ═══════════════════════════════════════════════════════════

    public void startRestart(int seconds, String reason, String initiator) {
        if (active) cancelRestart();

        this.remainingSeconds = seconds;
        this.totalSeconds = seconds;
        this.reason = reason;
        this.active = true;

        // BossBar setup
        bossBar = BossBar.bossBar(
                buildBossBarTitle(),
                1.0f,
                BossBar.Color.RED,
                BossBar.Overlay.NOTCHED_10
        );
        for (Player p : Bukkit.getOnlinePlayers()) p.showBossBar(bossBar);

        // Initial broadcast — title + chat
        broadcastInitial(initiator);

        // Countdown tick every second
        countdownTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (remainingSeconds <= 0) {
                executeRestart();
                return;
            }
            updateBossBar();
            if (shouldBroadcast(remainingSeconds)) broadcastCountdown();
            remainingSeconds--;
        }, 20L, 20L);

            // ActionBar — update every second independently
        actionBarTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!active) return;
            String abMsg = plugin.getMessages().getString("restart.status.actionbar",
                            "<gradient:#FF416C:#FF4B2B>\u26a0 Restarting in <bold><time></bold></gradient>")
                    .replace("<time>", formatTime(remainingSeconds))
                    .replace("<reason>", reason);
            Component bar = plugin.parseMessage(abMsg);
            for (Player p : Bukkit.getOnlinePlayers()) p.sendActionBar(bar);
        }, 0L, 20L);
    }

    public void cancelRestart() {
        if (!active) return;
        active = false;
        stopTasks();
        removeBossBar();
        String cancelMsg = plugin.getMessages().getString("restart.cancelled",
                "<gradient:#58FF00:#29FF06><bold>\u2714</bold></gradient> <gray>Server restart has been <white>cancelled</white> by an administrator.</gray>");
        Bukkit.broadcast(plugin.parseMessage(cancelMsg));
    }

    public boolean isActive() { return active; }
    public int getRemainingSeconds() { return remainingSeconds; }
    public String getReason() { return reason; }

    // ═══════════════════════════════════════════════════════════
    // BROADCAST HELPERS
    // ═══════════════════════════════════════════════════════════

    private void broadcastInitial(String initiator) {
        String chatMsg = plugin.getMessages().getString("restart.initial.chat",
                        "<gradient:#FF416C:#FF4B2B><bold>\u26a0 RESTART SCHEDULED</bold></gradient> <gray>\u2014 <yellow><time></yellow> \u2014 Reason: <white><reason></white> \u2014 By: <yellow><initiator></yellow></gray>")
                .replace("<time>", formatTime(remainingSeconds))
                .replace("<reason>", reason)
                .replace("<initiator>", initiator);
        Bukkit.broadcast(plugin.parseMessage(chatMsg));

        String titleText = plugin.getMessages().getString("restart.initial.title",
                "<gradient:#FF416C:#FF4B2B><bold>\u26a0 SERVER RESTARTING</bold></gradient>");
        String subtitleText = plugin.getMessages().getString("restart.initial.subtitle",
                        "<gray>In <yellow><time></yellow> \u2014 <white><reason></white></gray>")
                .replace("<time>", formatTime(remainingSeconds))
                .replace("<reason>", reason);

        Title title = Title.title(
                plugin.parseMessage(titleText),
                plugin.parseMessage(subtitleText),
                Title.Times.times(Duration.ofMillis(500), Duration.ofMillis(3500), Duration.ofMillis(1000))
        );
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.showTitle(title);
            playSound(p);
        }
    }

    private void broadcastCountdown() {
        String timeStr = formatTime(remainingSeconds);
        String chatMsg = plugin.getMessages().getString("restart.status.chat",
                        "<gradient:#FF416C:#FF4B2B><bold>\u26a0</bold></gradient> <gray>Server restarting in <gradient:#F7971E:#FFD200><bold><time></bold></gradient> \u2014 <white><reason></white></gray>")
                .replace("<time>", timeStr)
                .replace("<reason>", reason);
        Bukkit.broadcast(plugin.parseMessage(chatMsg));

        if (remainingSeconds <= 10 || remainingSeconds == 30 || remainingSeconds == 60) {
            String titleText = plugin.getMessages().getString("restart.countdown.title",
                            "<gradient:#FF416C:#FF4B2B><bold>\u26a0 <time></bold></gradient>")
                    .replace("<time>", timeStr);
            String subtitleText = plugin.getMessages().getString("restart.countdown.subtitle",
                            "<gray><reason></gray>")
                    .replace("<reason>", reason);
            Title title = Title.title(
                    plugin.parseMessage(titleText),
                    plugin.parseMessage(subtitleText),
                    Title.Times.times(Duration.ofMillis(200), Duration.ofMillis(800), Duration.ofMillis(200))
            );
            for (Player p : Bukkit.getOnlinePlayers()) {
                p.showTitle(title);
                if (remainingSeconds <= 5) playSound(p);
            }
        }
    }

    // ═══════════════════════════════════════════════════════════
    // BOSSBAR
    // ═══════════════════════════════════════════════════════════

    private void updateBossBar() {
        if (bossBar == null) return;
        bossBar.name(buildBossBarTitle());
        // Progress = remaining / total (approximate — we don't store total, use max 3600)
        float progress = Math.min(1.0f, Math.max(0.0f, (float) remainingSeconds / Math.max(totalSeconds, 1)));
        bossBar.progress(progress);

        // Color shifts: green → yellow → red
        if (remainingSeconds > 60)       bossBar.color(BossBar.Color.GREEN);
        else if (remainingSeconds > 15)  bossBar.color(BossBar.Color.YELLOW);
        else                              bossBar.color(BossBar.Color.RED);

        // Notify new players who joined after start
        for (Player p : Bukkit.getOnlinePlayers()) p.showBossBar(bossBar);
    }

    private Component buildBossBarTitle() {
        String bbMsg = plugin.getMessages().getString("restart.bossbar",
                        "<gradient:#FF416C:#FF4B2B>\u26a0 Restarting in <bold><time></bold></gradient> <gray>\u2014 <white><reason></white></gray>")
                .replace("<time>", formatTime(remainingSeconds))
                .replace("<reason>", reason != null ? reason : "");
        return plugin.parseMessage(bbMsg);
    }

    private void removeBossBar() {
        if (bossBar == null) return;
        for (Player p : Bukkit.getOnlinePlayers()) p.hideBossBar(bossBar);
        bossBar = null;
    }

    public void onPlayerJoin(Player player) {
        if (!active) return;
        if (bossBar != null) player.showBossBar(bossBar);
        String joinMsg = plugin.getMessages().getString("restart.status.chat",
                        "<gradient:#FF416C:#FF4B2B><bold>\u26a0</bold></gradient> <gray>Server restarting in <gradient:#F7971E:#FFD200><bold><time></bold></gradient> \u2014 <white><reason></white></gray>")
                .replace("<time>", formatTime(remainingSeconds))
                .replace("<reason>", reason);
        player.sendMessage(plugin.parseMessage(joinMsg));
    }

    // ═══════════════════════════════════════════════════════════
    // EXECUTE
    // ═══════════════════════════════════════════════════════════

    private void executeRestart() {
        active = false;
        stopTasks();
        removeBossBar();

        String kickMsg = plugin.getMessages().getString("restart.kick-reason",
                "<gradient:#FF416C:#FF4B2B><bold>SERVER RESTARTING</bold></gradient>\n\n<gray>The server is restarting for:</gray>\n<white><reason></white>\n\n<gray>Please reconnect in a few minutes!</gray>")
                .replace("<reason>", reason);
        Component kickComponent = plugin.parseMessage(kickMsg);
        for (Player p : Bukkit.getOnlinePlayers()) p.kick(kickComponent);

        Bukkit.spigot().restart();
    }

    // ═══════════════════════════════════════════════════════════
    // UTILITIES
    // ═══════════════════════════════════════════════════════════

    private boolean shouldBroadcast(int sec) {
        for (int t : BROADCAST_AT) if (t == sec) return true;
        return false;
    }

    private void stopTasks() {
        if (countdownTask != null) { countdownTask.cancel(); countdownTask = null; }
        if (actionBarTask != null) { actionBarTask.cancel(); actionBarTask = null; }
    }

    private void playSound(Player player) {
        try {
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 1f);
        } catch (Exception ignored) {}
    }

    public static String formatTime(int seconds) {
        if (seconds < 60)  return seconds + "s";
        int m = seconds / 60, s = seconds % 60;
        if (m < 60)        return s == 0 ? m + "m" : m + "m " + s + "s";
        int h = m / 60;    m = m % 60;
        return m == 0 ? h + "h" : h + "h " + m + "m";
    }
}
