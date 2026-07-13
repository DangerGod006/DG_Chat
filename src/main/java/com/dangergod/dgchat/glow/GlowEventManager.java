package com.dangergod.dgchat.glow;

import com.dangergod.dgchat.DGChat;
import fun.danger.iris.api.GlowAPI;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

public class GlowEventManager {

    private final DGChat plugin;
    private FileConfiguration msg;
    private GlowBossBarManager bossBar;

    public static boolean isRunning = false;

    private UUID winner1Id, winner2Id;
    // Names cached at launch for actionbar display (survive even after UUID nulled on death)
    private String winner1Name, winner2Name;
    private long glowEndTick;
    private final List<BukkitTask> tasks = new ArrayList<>();
    private final Random random = new Random();

    public GlowEventManager(DGChat plugin) {
        this.plugin = plugin;
        this.bossBar = new GlowBossBarManager(plugin);
        loadMessages();
    }

    public void loadMessages() {
        File f = new File(plugin.getDataFolder(), "messages_glow.yml");
        if (!f.exists()) plugin.saveResource("messages_glow.yml", false);
        msg = YamlConfiguration.loadConfiguration(f);
    }

    // ── Start ─────────────────────────────────────────────────────────────────

    public boolean start(int countdownOverride) {
        if (isRunning) return false;
        if (GlowAPI.get() == null) return false;

        List<Player> eligible = getEligible();
        if (eligible.size() < 2) return false;

        isRunning = true;
        tasks.clear();

        Collections.shuffle(eligible, random);
        Player w1 = eligible.get(0);
        Player w2 = eligible.get(1);
        winner1Id   = w1.getUniqueId();
        winner2Id   = w2.getUniqueId();
        winner1Name = w1.getName();
        winner2Name = w2.getName();

        int countdown = countdownOverride > 0 ? countdownOverride : msg.getInt("countdown-seconds", 10);

        broadcastLines("broadcast-start",
                ph("time",   msg.getString("glow-time", "10m")),
                ph("reward", msg.getString("reward", "50")));

        // Start rolling bossbar immediately
        bossBar.startRolling();

        runCountdown(w1, w2, countdown);
        return true;
    }

    private void runCountdown(Player w1, Player w2, int seconds) {
        BukkitTask t = new BukkitRunnable() {
            int remaining = seconds;
            public void run() {
                if (!isRunning) { cancel(); return; }
                if (remaining > 0) {
                    String cMsg = msg.getString("countdown", "");
                    for (Player p : Bukkit.getOnlinePlayers()) {
                        sendMM(p, cMsg, ph("remaining", String.valueOf(remaining)));
                        p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1f,
                                remaining <= 3 ? 1.5f : 1.0f);
                    }
                    remaining--;
                } else {
                    cancel();
                    launchAnimations(w1, w2);
                }
            }
        }.runTaskTimer(plugin, 0L, 20L);
        tasks.add(t);
    }

    // ── Slot Animations (per player) ──────────────────────────────────────────

    private void launchAnimations(Player w1, Player w2) {
        if (!isRunning) return;

        // AtomicInteger counts how many winner animations have finished
        AtomicInteger winnersReady = new AtomicInteger(0);

        for (Player p : Bukkit.getOnlinePlayers()) {
            boolean isWinner = p.getUniqueId().equals(winner1Id)
                    || p.getUniqueId().equals(winner2Id);

            Runnable onFinish = isWinner ? () -> {
                // Called on main thread from BukkitRunnable.run()
                if (winnersReady.incrementAndGet() == 2) {
                    // Both winner animations done — launch the real event
                    launchEvent(w1, w2);
                }
            } : null;

            GlowSlotAnimation anim = new GlowSlotAnimation(plugin, p, isWinner, onFinish);
            tasks.add(anim.runTaskTimer(plugin, 0L, 1L));
            p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 1f);
        }
    }

    // ── Launch real event after animations ───────────────────────────────────

    private void launchEvent(Player w1, Player w2) {
        if (!isRunning) return;

        long glowTicks = parseGlowTicks(msg.getString("glow-time", "10m"));
        glowEndTick = Bukkit.getCurrentTick() + glowTicks;
        String timeStr = formatTicks(glowTicks);
        String reward  = msg.getString("reward", "50");

        GlowAPI.get().activateGlow(w1);
        GlowAPI.get().activateGlow(w2);

        // Update bossbar to show winners
        bossBar.setWinners(w1.getName(), w2.getName());

        TagResolver r1 = ph("winner1", w1.getName());
        TagResolver r2 = ph("winner2", w2.getName());
        TagResolver rt = ph("time",   timeStr);
        TagResolver rr = ph("reward", reward);

        broadcastLines("broadcast-winner", r1, r2, rt, rr);

        // Title + chat to each chosen player
        sendTitle(w1, "chosen-title", "chosen-subtitle", rt, rr);
        sendTitle(w2, "chosen-title", "chosen-subtitle", rt, rr);
        for (String line : msg.getStringList("chosen-chat")) {
            sendMM(w1, line, r1, ph("winner2", w2.getName()), rt, rr);
            sendMM(w2, line, ph("winner1", w2.getName()), ph("winner2", w1.getName()), rt, rr);
        }

        w1.playSound(w1.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 1f, 1.5f);
        w2.playSound(w2.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 1f, 1.5f);

        startActionBarLoop();
        scheduleExpiry(w1, w2, glowTicks);
    }

    // ── Actionbar loop ────────────────────────────────────────────────────────

    private void startActionBarLoop() {
        String chosenBar = msg.getString("chosen-actionbar", "");
        String hunterBar = msg.getString("hunter-actionbar", "");

        BukkitTask t = new BukkitRunnable() {
            public void run() {
                if (!isRunning) { cancel(); return; }
                long remaining = glowEndTick - Bukkit.getCurrentTick();
                if (remaining <= 0) { cancel(); return; }

                TagResolver rt = ph("remaining", formatTicks(remaining));

                // Snapshot alive UUIDs and names this tick
                UUID id1 = winner1Id;
                UUID id2 = winner2Id;
                String name1 = (id1 != null) ? winner1Name : null;
                String name2 = (id2 != null) ? winner2Name : null;

                // Build alive display for hunter bar
                String aliveDisplay;
                if (name1 != null && name2 != null)  aliveDisplay = name1 + " & " + name2;
                else if (name1 != null)              aliveDisplay = name1;
                else if (name2 != null)              aliveDisplay = name2;
                else                                 aliveDisplay = "?";

                TagResolver rAlive   = ph("alive",   aliveDisplay);
                TagResolver rWinner1 = ph("winner1", name1 != null ? name1 : winner1Name != null ? winner1Name : "?");
                TagResolver rWinner2 = ph("winner2", name2 != null ? name2 : winner2Name != null ? winner2Name : "?");

                for (Player p : Bukkit.getOnlinePlayers()) {
                    UUID uid = p.getUniqueId();
                    boolean isGlow = (id1 != null && uid.equals(id1))
                                  || (id2 != null && uid.equals(id2));
                    if (isGlow) {
                        sendActionBar(p, chosenBar, rt, rWinner1, rWinner2, rAlive);
                    } else {
                        sendActionBar(p, hunterBar, rAlive, rWinner1, rWinner2, rt);
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 10L);
        tasks.add(t);
    }

    // ── Expiry (survived) ─────────────────────────────────────────────────────

    private void scheduleExpiry(Player w1, Player w2, long ticks) {
        BukkitTask t = new BukkitRunnable() {
            public void run() {
                if (!isRunning) return;
                onBothSurvived(w1, w2);
            }
        }.runTaskLater(plugin, ticks);
        tasks.add(t);
    }

    public void onBothSurvived(Player w1, Player w2) {
        if (!isRunning) return;
        String reward = msg.getString("reward", "50");
        TagResolver rr = ph("reward", reward);
        TagResolver r1 = ph("winner1", w1 != null ? w1.getName() : "?");
        TagResolver r2 = ph("winner2", w2 != null ? w2.getName() : "?");

        if (w1 != null && w1.isOnline()) {
            sendTitle(w1, "survived-title", "survived-subtitle", rr);
            sendMM(w1, msg.getString("survived-chat", ""), rr);
            giveReward(w1, reward);
            w1.playSound(w1.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
        }
        if (w2 != null && w2.isOnline()) {
            sendTitle(w2, "survived-title", "survived-subtitle", rr);
            sendMM(w2, msg.getString("survived-chat", ""), rr);
            giveReward(w2, reward);
            w2.playSound(w2.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
        }
        broadcastLines("broadcast-survived", r1, r2, rr);
        cleanup(w1, w2);
        endEvent();
    }

    // ── Death handling ────────────────────────────────────────────────────────

    public boolean onGlowPlayerDied(Player dead, Player killer) {
        if (!isRunning) return false;
        boolean isDead1 = dead.getUniqueId().equals(winner1Id);
        boolean isDead2 = dead.getUniqueId().equals(winner2Id);
        if (!isDead1 && !isDead2) return false;

        GlowAPI.get().deactivateGlow(dead);
        String reward = msg.getString("reward", "50");
        TagResolver rr = ph("reward", reward);
        TagResolver rd = ph("winner1", dead.getName());

        sendTitle(dead, "death-title", "death-subtitle");

        if (killer != null) {
            sendTitle(killer, "killer-title", "killer-subtitle", rd, rr);
            sendMM(killer, msg.getString("killer-chat", ""), rd, rr);
            killer.playSound(killer.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
            giveReward(killer, reward);
        }

        UUID otherId = isDead1 ? winner2Id : winner1Id;
        Player other = otherId != null ? Bukkit.getPlayer(otherId) : null;

        if (other != null && other.isOnline()) {
            TagResolver rSurvivor = ph("survivor", other.getName());
            TagResolver killerPh  = ph("killer", killer != null ? killer.getName() : "?");
            broadcastLines("broadcast-one-killed", rd, rSurvivor, killerPh, rr);
            // Null the dead player's UUID so actionbar stops showing them
            if (isDead1) winner1Id = null; else winner2Id = null;
        } else {
            broadcastLines("broadcast-both-killed",
                    rd, ph("winner2", other != null ? other.getName() : "?"), rr);
            cleanup(dead, other);
            endEvent();
            return true;
        }
        return false;
    }

    // ── Cancel ────────────────────────────────────────────────────────────────

    public void cancel() {
        if (!isRunning) return;
        cleanup(winner1Id != null ? Bukkit.getPlayer(winner1Id) : null,
                winner2Id != null ? Bukkit.getPlayer(winner2Id) : null);
        broadcastLines("broadcast-cancelled");
        endEvent();
    }

    // ── Disconnect ────────────────────────────────────────────────────────────

    public void handleDisconnect(Player player) {
        if (!isRunning) return;
        boolean is1 = player.getUniqueId().equals(winner1Id);
        boolean is2 = player.getUniqueId().equals(winner2Id);
        if (!is1 && !is2) return;
        broadcastLines("broadcast-player-left", ph("winner1", player.getName()));
        cancel();
    }

    // ── Internals ─────────────────────────────────────────────────────────────

    private void cleanup(Player w1, Player w2) {
        bossBar.removeAll();
        if (GlowAPI.get() == null) return;
        if (w1 != null) GlowAPI.get().deactivateGlow(w1);
        if (w2 != null) GlowAPI.get().deactivateGlow(w2);
    }

    private void endEvent() {
        isRunning   = false;
        winner1Id   = null;
        winner2Id   = null;
        winner1Name = null;
        winner2Name = null;
        tasks.forEach(t -> { if (t != null && !t.isCancelled()) t.cancel(); });
        tasks.clear();
    }

    private void giveReward(Player player, String rewardStr) {
        Economy eco = plugin.getEconomy();
        if (eco == null) return;
        try { eco.depositPlayer(player, Double.parseDouble(rewardStr)); }
        catch (NumberFormatException ignored) {}
    }

    private void broadcastLines(String key, TagResolver... resolvers) {
        List<String> lines = msg.getStringList(key);
        TagResolver prefixPh = ph("prefix", msg.getString("prefix", "GLOW"));
        List<TagResolver> all = new ArrayList<>(Arrays.asList(resolvers));
        all.add(prefixPh);
        TagResolver combined = TagResolver.resolver(all);
        for (String line : lines)
            Bukkit.broadcast(plugin.getMiniMessage().deserialize(line, combined));
    }

    private void sendMM(Player p, String text, TagResolver... resolvers) {
        if (text == null || text.isEmpty()) return;
        TagResolver prefixPh = ph("prefix", msg.getString("prefix", "GLOW"));
        List<TagResolver> all = new ArrayList<>(Arrays.asList(resolvers));
        all.add(prefixPh);
        p.sendMessage(plugin.getMiniMessage().deserialize(text, TagResolver.resolver(all)));
    }

    private void sendActionBar(Player p, String text, TagResolver... resolvers) {
        if (text == null || text.isEmpty()) return;
        p.sendActionBar(plugin.getMiniMessage().deserialize(text, TagResolver.resolver(resolvers)));
    }

    private void sendTitle(Player p, String titleKey, String subtitleKey, TagResolver... resolvers) {
        TagResolver r = TagResolver.resolver(resolvers);
        p.showTitle(Title.title(
                plugin.getMiniMessage().deserialize(msg.getString(titleKey, ""), r),
                plugin.getMiniMessage().deserialize(msg.getString(subtitleKey, ""), r),
                Title.Times.times(Duration.ofMillis(200), Duration.ofMillis(3000), Duration.ofMillis(400))));
    }

    private TagResolver ph(String key, String value) { return Placeholder.parsed(key, value); }

    private List<Player> getEligible() {
        List<Player> list = new ArrayList<>();
        for (Player p : Bukkit.getOnlinePlayers())
            if (p.getGameMode() != GameMode.SPECTATOR
                    && !p.hasMetadata("vanished")
                    && !p.isOp()) list.add(p);
        return list;
    }

    private long parseGlowTicks(String input) {
        if (input == null || input.isBlank()) return 12000L;
        input = input.trim().toLowerCase();
        try {
            long value = Long.parseLong(input.replaceAll("[^0-9]", ""));
            char unit = input.charAt(input.length() - 1);
            return switch (unit) {
                case 's' -> value * 20L;
                case 'm' -> value * 1200L;
                case 'h' -> value * 72000L;
                default  -> value * 20L;
            };
        } catch (Exception e) { return 12000L; }
    }

    private String formatTicks(long ticks) {
        long s = ticks / 20;
        if (s < 60) return s + "s";
        long m = s / 60; long rs = s % 60;
        if (m < 60) return rs == 0 ? m + "m" : m + "m " + rs + "s";
        long h = m / 60; long rm = m % 60;
        return rm == 0 ? h + "h" : h + "h " + rm + "m";
    }

    public UUID getWinner1Id() { return winner1Id; }
    public UUID getWinner2Id() { return winner2Id; }
    public boolean isGlowPlayer(UUID uuid) {
        return (winner1Id != null && uuid.equals(winner1Id))
                || (winner2Id != null && uuid.equals(winner2Id));
    }
}
