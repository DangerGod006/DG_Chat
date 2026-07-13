package com.dangergod.dgchat.glow;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class GlowBossBarManager {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    // Rolling frames — gradient titles cycling through
    private static final String[] ROLLING_FRAMES = {
        "<b><gradient:#FF121D:#FF6B00>⚡ ᴄʜᴏᴏꜱɪɴɢ...</gradient></b>",
        "<b><gradient:#FF6B00:#FFD700>⚡ ᴄʜᴏᴏꜱɪɴɢ...</gradient></b>",
        "<b><gradient:#FFD700:#FF121D>⚡ ᴄʜᴏᴏꜱɪɴɢ...</gradient></b>",
    };

    private final JavaPlugin plugin;
    private BossBar bar;
    private BukkitTask task;
    private final List<Player> viewers = new ArrayList<>();
    private final Random random = new Random();

    public GlowBossBarManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void startRolling() {
        removeAll();

        List<String> names = new ArrayList<>();
        for (Player p : Bukkit.getOnlinePlayers()) names.add(p.getName());
        if (names.isEmpty()) names.add("?");

        bar = BossBar.bossBar(
                MM.deserialize("<b><gradient:#FF121D:#FF6B00>⚡ ᴘɪᴄᴋɪɴɢ ᴡɪɴɴᴇʀꜱ...</gradient></b>"),
                0f,
                BossBar.Color.RED,
                BossBar.Overlay.PROGRESS
        );

        for (Player p : Bukkit.getOnlinePlayers()) {
            p.showBossBar(bar);
            viewers.add(p);
        }

        final int[] tick = {0};
        final int[] frame = {0};
        task = new BukkitRunnable() {
            @Override
            public void run() {
                if (bar == null) { cancel(); return; }

                float progress = Math.min(1f, tick[0] / 100f);
                bar.progress(progress);

                // Cycle gradient frame every 3 ticks
                if (tick[0] % 3 == 0) {
                    String name = names.get(random.nextInt(names.size()));
                    String frameStr = ROLLING_FRAMES[frame[0] % ROLLING_FRAMES.length];
                    bar.name(MM.deserialize(frameStr.replace("ᴄʜᴏᴏꜱɪɴɢ...", "ᴄʜᴏᴏꜱɪɴɢ... " + name)));
                    frame[0]++;
                }

                // Alternate color
                if (tick[0] % 5 == 0) {
                    bar.color(bar.color() == BossBar.Color.RED ? BossBar.Color.WHITE : BossBar.Color.RED);
                }

                tick[0]++;
            }
        }.runTaskTimer(plugin, 0L, 2L);
    }

    public void setWinners(String name1, String name2) {
        if (task != null && !task.isCancelled()) task.cancel();
        if (bar == null) return;

        Component title = MM.deserialize(
                "<b><gradient:#FF121D:#FF0000>★ ɢʟᴏᴡɪɴɢ: </gradient><red>"
                + name1 + "</red><gradient:#FF121D:#FF0000> & </gradient><red>"
                + name2 + "</red><gradient:#FF121D:#FF0000> ★</gradient></b>");

        bar.name(title);
        bar.color(BossBar.Color.RED);
        bar.overlay(BossBar.Overlay.NOTCHED_6);
        bar.progress(1f);

        // Auto-remove after 10s
        new BukkitRunnable() {
            @Override public void run() { removeAll(); }
        }.runTaskLater(plugin, 200L);
    }

    public void addPlayer(Player p) {
        if (bar != null && !viewers.contains(p)) {
            p.showBossBar(bar);
            viewers.add(p);
        }
    }

    public void removeAll() {
        if (task != null && !task.isCancelled()) task.cancel();
        if (bar != null) {
            for (Player p : new ArrayList<>(viewers)) p.hideBossBar(bar);
            viewers.clear();
            bar = null;
        }
    }
}
