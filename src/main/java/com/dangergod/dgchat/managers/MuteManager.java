package com.dangergod.dgchat.managers;

import com.dangergod.dgchat.DGChat;
import com.dangergod.dgchat.utils.ChatUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

public class MuteManager {

    private final DGChat plugin;
    // UUID -> mute info
    private final Map<UUID, MuteInfo> mutedPlayers = new HashMap<>();

    public MuteManager(DGChat plugin) {
        this.plugin = plugin;
    }

    public void reload() {}

    // ═══════════════════════════════════════════════════════════
    // MUTE CHECKS
    // ═══════════════════════════════════════════════════════════

    public boolean isMuted(Player player) {
        return isMuted(player.getUniqueId());
    }

    public boolean isMutedByName(String name) {
        for (Map.Entry<UUID, MuteInfo> entry : mutedPlayers.entrySet()) {
            if (entry.getValue().targetName.equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }

    private boolean isMuted(UUID uuid) {
        MuteInfo info = mutedPlayers.get(uuid);
        if (info == null) return false;
        // Check expiry for timed mutes
        if (info.expiry > 0 && System.currentTimeMillis() > info.expiry) {
            mutedPlayers.remove(uuid);
            return false;
        }
        return true;
    }

    // ═══════════════════════════════════════════════════════════
    // MUTE / UNMUTE
    // ═══════════════════════════════════════════════════════════

    public void mutePlayer(Player target, Player muter) {
        mutePlayer(target, muter.getName(), -1, "No reason specified");
    }

    public void mutePlayer(Player target, String muterName, long durationMs, String reason) {
        if (target.hasPermission("dgchat.bypass.mute")) {
            Player muter = Bukkit.getPlayerExact(muterName);
            if (muter != null) muter.sendMessage(plugin.parseMessage(
                    "<gradient:#ED213A:#93291E>❌ Cannot mute this player!</gradient>"));
            return;
        }

        if (target.getName().equals(DGChat.getProtectedPlayer())) {
            Player muter = Bukkit.getPlayerExact(muterName);
            if (muter != null) muter.sendMessage(plugin.parseMessage(
                    "<gradient:#ED213A:#93291E>❌ Cannot mute the protected player!</gradient>"));
            return;
        }

        if (isMuted(target.getUniqueId())) {
            Player muter = Bukkit.getPlayerExact(muterName);
            if (muter != null) muter.sendMessage(plugin.parseMessage(
                    "<gradient:#F7971E:#FFD200>⚠ " + target.getName() + " is already muted!</gradient>"));
            return;
        }

        long expiry = durationMs > 0 ? System.currentTimeMillis() + durationMs : -1;
        mutedPlayers.put(target.getUniqueId(), new MuteInfo(target.getName(), muterName, reason, expiry));

        // Notify target
        target.sendMessage(plugin.parseMessage(
                "<gradient:#FF0000:#FF6B6B>🔇 You have been muted by " + muterName + "</gradient>"));
        if (!reason.equals("No reason specified")) {
            target.sendMessage(plugin.parseMessage(
                    "  <gray>»</gray> <white>Reason:</white> <yellow>" + reason + "</yellow>"));
        }

        // Sound for muter only
        Player muter = Bukkit.getPlayerExact(muterName);
        if (muter != null) {
            String soundName = plugin.getConfig().getString("sounds.mute-action", "BLOCK_ANVIL_LAND");
            ChatUtils.playSound(muter, soundName, 1.0f, 1.0f);
        }
    }

    public void unmutePlayer(Player target, Player unmuter) {
        if (!isMuted(target.getUniqueId())) {
            unmuter.sendMessage(plugin.parseMessage(
                    "<gradient:#F7971E:#FFD200>⚠ " + target.getName() + " is not muted!</gradient>"));
            return;
        }

        mutedPlayers.remove(target.getUniqueId());

        unmuter.sendMessage(plugin.parseMessage(
                "<gradient:#11998E:#38EF7D>🔊 Successfully unmuted " + target.getName() + "</gradient>"));
        target.sendMessage(plugin.parseMessage(
                "<gradient:#11998E:#38EF7D>🔊 You have been unmuted by " + unmuter.getName() + "</gradient>"));

        String soundName = plugin.getConfig().getString("sounds.mute-action", "BLOCK_ANVIL_LAND");
        ChatUtils.playSound(unmuter, soundName, 1.0f, 1.2f);
    }

    public void unmutePlayer(String targetName, Player unmuter) {
        UUID uuid = getUUIDByName(targetName);
        if (uuid == null) {
            if (unmuter != null) unmuter.sendMessage(plugin.parseMessage(
                    "<gradient:#F7971E:#FFD200>⚠ " + targetName + " is not muted!</gradient>"));
            return;
        }

        MuteInfo info = mutedPlayers.remove(uuid);
        Player target = Bukkit.getPlayerExact(targetName);

        if (unmuter != null) {
            unmuter.sendMessage(plugin.parseMessage(
                    "<gradient:#11998E:#38EF7D>🔊 Successfully unmuted " + targetName + "</gradient>"));
            String soundName = plugin.getConfig().getString("sounds.mute-action", "BLOCK_ANVIL_LAND");
            ChatUtils.playSound(unmuter, soundName, 1.0f, 1.2f);
        }

        if (target != null) {
            String unmuterName = unmuter != null ? unmuter.getName() : "Console";
            target.sendMessage(plugin.parseMessage(
                    "<gradient:#11998E:#38EF7D>🔊 You have been unmuted by " + unmuterName + "</gradient>"));
        }
    }

    // ═══════════════════════════════════════════════════════════
    // HELPERS
    // ═══════════════════════════════════════════════════════════

    private UUID getUUIDByName(String name) {
        for (Map.Entry<UUID, MuteInfo> entry : mutedPlayers.entrySet()) {
            if (entry.getValue().targetName.equalsIgnoreCase(name)) {
                return entry.getKey();
            }
        }
        return null;
    }

    public String getMuteReason(Player player) {
        MuteInfo info = mutedPlayers.get(player.getUniqueId());
        return info != null ? info.reason : "";
    }

    public String getMuteExpiry(Player player) {
        MuteInfo info = mutedPlayers.get(player.getUniqueId());
        if (info == null) return "";
        if (info.expiry < 0) return "Permanent";
        long remaining = info.expiry - System.currentTimeMillis();
        if (remaining <= 0) return "Expired";
        long seconds = remaining / 1000;
        if (seconds < 60) return seconds + "s";
        if (seconds < 3600) return (seconds / 60) + "m";
        if (seconds < 86400) return (seconds / 3600) + "h";
        return (seconds / 86400) + "d";
    }

    public List<String> getMutedPlayerNames() {
        return mutedPlayers.values().stream()
                .map(info -> info.targetName)
                .collect(Collectors.toList());
    }

    public Set<UUID> getMutedPlayers() {
        return new HashSet<>(mutedPlayers.keySet());
    }

    // ═══════════════════════════════════════════════════════════
    // MUTE INFO
    // ═══════════════════════════════════════════════════════════

    private static class MuteInfo {
        final String targetName;
        final String muterName;
        final String reason;
        final long expiry; // -1 = permanent

        MuteInfo(String targetName, String muterName, String reason, long expiry) {
            this.targetName = targetName;
            this.muterName = muterName;
            this.reason = reason;
            this.expiry = expiry;
        }
    }
}
