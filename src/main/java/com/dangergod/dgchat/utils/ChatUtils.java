package com.dangergod.dgchat.utils;

import org.bukkit.entity.Player;

import java.util.regex.Pattern;

public class ChatUtils {

    private static final Pattern URL_PATTERN = Pattern.compile(
            "(?i)\\b((?:https?://|www\\d{0,3}[.]|[a-z0-9.\\-]+[.][a-z]{2,4}/)(?:[^\\s()<>]+|\\(([^\\s()<>]+|(\\([^\\s()<>]+\\)))*\\))+(?:\\(([^\\s()<>]+|(\\([^\\s()<>]+\\)))*\\)|[^\\s`!()\\[\\]{};:'\".,<>?«»]))"
            );

    private static final Pattern IP_PATTERN = Pattern.compile(
            "\\b(?:\\d{1,3}\\.){3}\\d{1,3}\\b"
    );

    public static boolean containsAdvertisement(String message) {
        if (message == null || message.isEmpty()) {
            return false;
        }

        String cleaned = message.toLowerCase()
                .replace(" ", "")
                .replace(",", ".")
                .replace("(dot)", ".")
                .replace("[dot]", ".")
                .replace("{dot}", ".")
                .replace("<dot>", ".")
                .replace("-dot-", ".")
                .replace("_dot_", ".")
                .replace("*dot*", ".")
                .replace("=dot=", ".")
                .replace("+dot+", ".");

        if (URL_PATTERN.matcher(cleaned).find()) {
            return true;
        }

        if (IP_PATTERN.matcher(cleaned).find()) {
            return true;
        }

        String[] domains = {".com", ".net", ".org", ".gg", ".fun", ".xyz", ".me", ".io", ".co", ".us", ".uk", ".ca"};
        for (String domain : domains) {
            if (cleaned.contains(domain)) {
                return true;
            }
        }

        return false;
    }

    public static String formatTime(long seconds) {
        if (seconds < 60) {
            return seconds + "s";
        }

        long minutes = seconds / 60;
        if (minutes < 60) {
            return minutes + "m";
        }

        long hours = minutes / 60;
        if (hours < 24) {
            return hours + "h";
        }

        long days = hours / 24;
        return days + "d";
    }

    public static String formatBalance(double balance) {
        if (balance >= 1_000_000_000) {
            return String.format("%.1fB", balance / 1_000_000_000);
        }
        if (balance >= 1_000_000) {
            return String.format("%.1fM", balance / 1_000_000);
        }
        if (balance >= 1_000) {
            return String.format("%.1fK", balance / 1_000);
        }
        return String.format("%.2f", balance);
    }

    public static String formatWorld(String worldName) {
        if (worldName == null) {
            return "Unknown";
        }

        switch (worldName.toLowerCase()) {
            case "world":
                return "Overworld";
            case "world_nether":
                return "Nether";
            case "world_the_end":
                return "The End";
            default:
                return worldName;
        }
    }

    public static double calculateKD(int kills, int deaths) {
        if (deaths == 0) {
            return kills;
        }
        return Math.round((double) kills / deaths * 100.0) / 100.0;
    }

    public static boolean hasPermission(Player player, String permission) {
        if (player == null) {
            return false;
        }
        return player.hasPermission(permission);
    }

    public static boolean canBypass(Player player, String bypassType) {
        if (player == null) {
            return false;
        }
        return player.hasPermission("dgchat.bypass." + bypassType);
    }

    public static String stripColors(String message) {
        if (message == null) {
            return "";
        }
        return message.replaceAll("§[0-9a-fk-or]", "")
                .replaceAll("&[0-9a-fk-or]", "");
    }

    public static boolean isValidPlayer(Player player) {
        if (player == null) {
            return false;
        }
        if (!player.isOnline()) {
            return false;
        }
        return true;
    }

    public static String getPingColor(int ping) {
        if (ping < 50) {
            return "<green>";
        }
        if (ping < 100) {
            return "<yellow>";
        }
        if (ping < 200) {
            return "<gold>";
        }
        return "<red>";
    }

    public static void playSound(Player target, String soundName, float v, float v1) {
    }
}
