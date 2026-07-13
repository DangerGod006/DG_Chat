package com.dangergod.dgchat.managers;

import com.dangergod.dgchat.DGChat;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

public class ChatManager {

    private final DGChat plugin;
    private boolean globalChatEnabled;
    private boolean slowModeEnabled;
    private int slowModeDelay;

    // Anti-spam data
    private final Map<UUID, Long> lastChatTime = new ConcurrentHashMap<>();
    private final Map<UUID, String> lastMessage = new ConcurrentHashMap<>();
    private final Map<UUID, Long> sameMessageTime = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> spamWarnings = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> adWarnings = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> warnWarnings = new ConcurrentHashMap<>(); // /warn system
    private final Map<UUID, Integer> repeatCount = new ConcurrentHashMap<>();  // same-message repeat counter

    // Advertisement patterns
    private final List<Pattern> adPatterns = new ArrayList<>();
    private final List<String> whitelistedDomains = new ArrayList<>();
    private final List<String> blockedWords = new ArrayList<>();

    public ChatManager(DGChat plugin) {
        this.plugin = plugin;
        this.globalChatEnabled = plugin.getConfig().getBoolean("global-chat-enabled", true);
        this.slowModeEnabled = false;
        this.slowModeDelay = 5;
        loadAdPatterns();
        loadWhitelist();
        loadBlockedWords();
    }

    public void reload() {
        this.globalChatEnabled = plugin.getConfig().getBoolean("global-chat-enabled", true);
        loadAdPatterns();
        loadWhitelist();
        loadBlockedWords();
        clearWarnings();
    }

    private void loadWhitelist() {
        whitelistedDomains.clear();
        List<String> whitelist = plugin.getConfig().getStringList("advertisement-filter.whitelist");
        if (whitelist != null && !whitelist.isEmpty()) {
            whitelistedDomains.addAll(whitelist);
        }
    }

    private void loadBlockedWords() {
        blockedWords.clear();
        List<String> words = plugin.getConfig().getStringList("chat-filter.blocked-words");
        if (words != null && !words.isEmpty()) {
            blockedWords.addAll(words);
        }
    }

    private void clearWarnings() {
        spamWarnings.clear();
        adWarnings.clear();
        warnWarnings.clear();
        repeatCount.clear();
    }

    private void loadAdPatterns() {
        adPatterns.clear();
        String[] domainExtensions = {"net", "com", "org", "gg", "fun", "xyz", "club", "tk", "ml", "ga", "cf", "us", "eu", "de", "uk", "fr", "ru", "br", "ca", "au", "in", "cn", "jp", "kr", "me", "co", "io", "cc", "tv", "info", "biz", "online", "site", "website", "space", "tech", "store", "shop", "pro", "vip", "top", "win", "bid", "trade", "party", "science", "review", "stream", "download", "link", "click", "host", "server", "play", "game", "games", "mc", "craft", "mine"};
        for (String ext : domainExtensions) {
            adPatterns.add(Pattern.compile("(?i)\\b[a-zA-Z0-9-]+[.,\\s]*\\." + ext + "\\b"));
            adPatterns.add(Pattern.compile("(?i)\\b[a-zA-Z0-9-]+[,\\s]+" + ext + "\\b"));
            adPatterns.add(Pattern.compile("(?i)\\b[a-zA-Z0-9-]+[\\s]*[\\(\\[\\{<\\-_\\*=\\+]*[\\s]*dot[\\s]*[\\)\\]\\}>\\-_\\*=\\+]*[\\s]*" + ext + "\\b"));
        }
        String[] serverPrefixes = {"play", "mc", "join", "connect", "server", "hub", "lobby", "pvp", "survival", "creative"};
        for (String prefix : serverPrefixes) {
            adPatterns.add(Pattern.compile("(?i)\\b" + prefix + "[.,\\s]+[a-zA-Z0-9-]+[.,\\s]+[a-zA-Z]{2,}\\b"));
            adPatterns.add(Pattern.compile("(?i)\\b" + prefix + "[\\s,]+[a-zA-Z0-9-]+[\\s,]+[a-zA-Z]{2,}\\b"));
        }
        adPatterns.add(Pattern.compile("\\b\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\b"));
        adPatterns.add(Pattern.compile("(?i)https?://[^\\s]+"));
        adPatterns.add(Pattern.compile("(?i)\\bwww[.,\\s]+[a-zA-Z0-9-]+[.,\\s]+[a-zA-Z]{2,}\\b"));
    }

    public boolean isGlobalChatEnabled() { return globalChatEnabled; }

    public void setGlobalChatEnabled(boolean enabled) {
        this.globalChatEnabled = enabled;
        plugin.getConfig().set("global-chat-enabled", enabled);
        plugin.saveConfig();
        String messageKey = enabled ? "chat-management.global-chat-messages.enabled" : "chat-management.global-chat-messages.disabled";
        String message = plugin.getConfig().getString(messageKey, enabled ? "Global Chat Enabled" : "Global Chat Disabled");
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendMessage(plugin.parseMessage(message));
            playSound(player, "BLOCK_NOTE_BLOCK_PLING");
        }
    }

    public boolean isSlowModeEnabled() { return slowModeEnabled; }
    public int getSlowModeDelay() { return slowModeDelay; }

    public void setSlowMode(boolean enabled, int delay) {
        this.slowModeEnabled = enabled;
        this.slowModeDelay = delay;
        String message = enabled ? "Slow Mode Enabled" : "Slow Mode Disabled";
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendMessage(plugin.parseMessage(message));
            playSound(player, "BLOCK_NOTE_BLOCK_PLING");
        }
    }

    public void clearChat(Player clearedBy) {
        // Aggressive Clear logic
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!player.hasPermission("dgchat.bypass.clearchat")) {
                for (int i = 0; i < 100; i++) {
                    player.sendMessage("");
                }
            }
        }
        
        // Ensure we are pulling the right path from messages.yml
        String messageTemplate = plugin.getMessages().getString("chat-management.global-chat-messages.cleared", 
                "<gradient:#F7971E:#FFD200><bold>⚠ Chat Cleared</bold></gradient> <gray>— By %player%</gray>");
        
        String name = (clearedBy != null) ? clearedBy.getName() : "Console";
        String message = messageTemplate.replace("%player%", name);
        
        Bukkit.broadcast(plugin.parseMessage(message));
        
        for (Player player : Bukkit.getOnlinePlayers()) {
            playSound(player, "ENTITY_EXPERIENCE_ORB_PICKUP");
        }
    }

    public boolean checkAntiSpam(Player player, String message) {
        if (player.hasPermission("dgchat.bypass.spam")) {
            return true;
        }
        long now = System.currentTimeMillis();
        UUID uuid = player.getUniqueId();
        if (slowModeEnabled && !player.hasPermission("dgchat.bypass.slowmode")) {
            long delay = slowModeDelay * 1000L;
            if (lastChatTime.containsKey(uuid)) {
                long diff = now - lastChatTime.get(uuid);
                if (diff < delay) {
                    player.sendMessage(plugin.parseMessage("Wait before chatting again."));
                    return false;
                }
            }
        }
        lastChatTime.put(uuid, now);
        return true;
    }

    public boolean checkAdvertisement(Player player, String message) { return true; }
    public String checkProfanity(Player player, String message) { return message; }

    private void playSound(Player player, String soundName) {
        try {
            Sound sound = Sound.valueOf(soundName);
            player.playSound(player.getLocation(), sound, 0.8f, 1.0f);
        } catch (Exception ignored) {}
    }

    public void resetWarnings(Player player) {
        warnWarnings.remove(player.getUniqueId());
    }

    public void resetAllWarnings() {
        warnWarnings.clear();
    }

    public int addWarning(Player player) {
        int current = warnWarnings.getOrDefault(player.getUniqueId(), 0) + 1;
        warnWarnings.put(player.getUniqueId(), current);
        return current;
    }

    public void removeWarning(Player player) {
        int current = warnWarnings.getOrDefault(player.getUniqueId(), 0);
        if (current > 0) warnWarnings.put(player.getUniqueId(), current - 1);
    }

    public int getWarnCount(Player player) {
        return warnWarnings.getOrDefault(player.getUniqueId(), 0);
    }

    private void notifyStaff(Player violator, String type, String content) { }

    public ProcessResult processMessage(Player player, String message) {
        if (!globalChatEnabled && !player.hasPermission("dgchat.bypass.globalchat")) {
            return new ProcessResult(false, null);
        }
        if (!checkAntiSpam(player, message)) {
            return new ProcessResult(false, null);
        }
        return new ProcessResult(true, message);
    }

    public static class ProcessResult {
        private final boolean allowed;
        private final String message;
        public ProcessResult(boolean allowed, String message) { this.allowed = allowed; this.message = message; }
        public boolean isAllowed() { return allowed; }
        public String getMessage() { return message; }
    }
}
