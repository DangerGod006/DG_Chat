package com.dangergod.dgchat.managers;

import com.dangergod.dgchat.DGChat;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MentionManager {

    private final DGChat plugin;
    private final Map<UUID, Long> mentionCooldowns;
    private final Map<UUID, Long> everyoneCooldowns;
    private final Pattern mentionPattern;

    public MentionManager(DGChat plugin) {
        this.plugin = plugin;
        this.mentionCooldowns = new ConcurrentHashMap<>();
        this.everyoneCooldowns = new ConcurrentHashMap<>();
        this.mentionPattern = Pattern.compile("@(\\w+)", Pattern.CASE_INSENSITIVE);
    }

    public void reload() {
        mentionCooldowns.clear();
        everyoneCooldowns.clear();
    }

    public Component processMentions(Player sender, String message) {
        if (!plugin.getConfig().getBoolean("mentions.enabled", true)) {
            return plugin.parseMessage(message);
        }

        TextComponent.Builder builder = Component.text();
        Set<Player> mentionedPlayers = new HashSet<>();
        boolean mentionedEveryone = false;
        boolean mentionedHere = false;

        String[] words = message.split("(?=@)|(?<=\\s)");
        StringBuilder currentText = new StringBuilder();

        for (String word : words) {
            String trimmedWord = word.trim();

            // Check for @everyone
            if (trimmedWord.equalsIgnoreCase("@everyone")) {
                if (canMentionEveryone(sender)) {
                    appendCurrentText(builder, currentText);
                    builder.append(createEveryoneMention(sender));
                    mentionedEveryone = true;
                    everyoneCooldowns.put(sender.getUniqueId(), System.currentTimeMillis());
                } else {
                    currentText.append(word);
                }
                continue;
            }

            // Check for @here (requires permission)
            if (trimmedWord.equalsIgnoreCase("@here")) {
                if (canMentionHere(sender)) {
                    appendCurrentText(builder, currentText);
                    builder.append(createHereMention(sender));
                    mentionedHere = true;
                } else {
                    currentText.append(word);
                }
                continue;
            }

            // Check for player mentions
            Matcher matcher = mentionPattern.matcher(trimmedWord);
            if (matcher.find()) {
                String playerName = matcher.group(1);
                Player target = Bukkit.getPlayerExact(playerName);

                if (target == null) {
                    target = findPlayerIgnoreCase(playerName);
                }

                if (target != null && !target.equals(sender) && canMention(sender)) {
                    appendCurrentText(builder, currentText);
                    builder.append(createPlayerMention(sender, target));
                    mentionedPlayers.add(target);

                    String remaining = trimmedWord.substring(matcher.end());
                    if (!remaining.isEmpty()) {
                        currentText.append(remaining);
                    }

                    mentionCooldowns.put(sender.getUniqueId(), System.currentTimeMillis());
                } else {
                    currentText.append(word);
                }
            } else {
                currentText.append(word);
            }
        }

        appendCurrentText(builder, currentText);

        // Send notifications
        if (mentionedEveryone) {
            notifyEveryone(sender);
        } else if (mentionedHere) {
            notifyHere(sender);
        }

        for (Player player : mentionedPlayers) {
            notifyPlayer(player, sender);
        }

        return builder.build();
    }

    private void appendCurrentText(TextComponent.Builder builder, StringBuilder currentText) {
        if (currentText.length() > 0) {
            builder.append(plugin.parseMessage(currentText.toString()));
            currentText.setLength(0);
        }
    }

    private Player findPlayerIgnoreCase(String name) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getName().equalsIgnoreCase(name)) {
                return player;
            }
        }
        return null;
    }

    private boolean canMention(Player sender) {
        if (sender.hasPermission("dgchat.mention.bypass")) {
            return true;
        }
        if (!plugin.getConfig().getBoolean("mentions.cooldown.enabled", true)) {
            return true;
        }

        int cooldown = plugin.getConfig().getInt("mentions.cooldown.duration", 30) * 1000;
        Long lastMention = mentionCooldowns.get(sender.getUniqueId());

        if (lastMention != null && System.currentTimeMillis() - lastMention < cooldown) {
            long remaining = (cooldown - (System.currentTimeMillis() - lastMention)) / 1000;
            sender.sendMessage(plugin.parseMessage(
                    "<gradient:#ED213A:#93291E>⏳ Mention cooldown!</gradient> <gray>Wait <yellow>" + remaining + "s</yellow></gray>"));
            return false;
        }
        return true;
    }

    private boolean canMentionEveryone(Player sender) {
        if (!sender.hasPermission("dgchat.mention.everyone")) {
            sender.sendMessage(plugin.parseMessage(
                    "<gradient:#ED213A:#93291E>❌ No permission</gradient> <gray>to mention</gray> <red>@everyone</red><gray>!</gray>"));
            return false;
        }

        int cooldown = plugin.getConfig().getInt("mentions.cooldown.everyone-cooldown", 300) * 1000;
        Long lastMention = everyoneCooldowns.get(sender.getUniqueId());

        if (lastMention != null && System.currentTimeMillis() - lastMention < cooldown) {
            long remaining = (cooldown - (System.currentTimeMillis() - lastMention)) / 1000;
            sender.sendMessage(plugin.parseMessage(
                    "<gradient:#ED213A:#93291E>⏳ @everyone cooldown!</gradient> <gray>Wait <yellow>" + remaining + "s</yellow></gray>"));
            return false;
        }
        return true;
    }

    private boolean canMentionHere(Player sender) {
        if (!sender.hasPermission("dgchat.mention.here")) {
            sender.sendMessage(plugin.parseMessage(
                    "<gradient:#ED213A:#93291E>❌ No permission</gradient> <gray>to mention</gray> <red>@here</red><gray>!</gray>"));
            return false;
        }
        return true;
    }

    private Component createPlayerMention(Player sender, Player target) {
        String format;
        String hoverText;

        if (sender.hasPermission("dgchat.mention.operator")) {
            // Operator mention with &n underline
            format = plugin.getConfig().getString(
                    "mentions.formats.operator",
                    "<gradient:#FF416C:#FF4B2B><bold>&n@%playername%&r</bold></gradient>");
            hoverText = "<gradient:#FF416C:#FF4B2B>⚡ Operator Mention</gradient>\n<gray>Click to reply!</gray>";
        } else if (sender.hasPermission("dgchat.mention.vip")) {
            // VIP mention with &n underline
            format = "<gradient:#FFD700:#FF8C00><bold>&n@%playername%&r</bold></gradient>";
            hoverText = "<gradient:#FFD700:#FF8C00>⭐ VIP Mention</gradient>\n<gray>Click to reply!</gray>";
        } else {
            // Default mention with &n underline
            format = plugin.getConfig().getString(
                    "mentions.formats.default",
                    "<gradient:#F7971E:#FFD200>&n@%playername%&r</gradient>");
            hoverText = "<gradient:#F7971E:#FFD200>Mentioned Player</gradient>\n<gray>Click to reply!</gray>";
        }

        format = format.replace("%playername%", target.getName());

        return plugin.parseMessage(format)
                .hoverEvent(HoverEvent.showText(plugin.parseMessage(hoverText)));
    }

    private Component createEveryoneMention(Player sender) {
        // @everyone with &n underline
        String format = plugin.getConfig().getString(
                "mentions.formats.everyone",
                "<gradient:#FF0000:#FF6B6B><bold>&n@EVERYONE&r</bold></gradient>");

        String hoverText = "<gradient:#FF0000:#FF6B6B>🔔 Everyone Mentioned!</gradient>\n" +
                "<gray>by <yellow>" + sender.getName() + "</yellow></gray>";

        return plugin.parseMessage(format)
                .hoverEvent(HoverEvent.showText(plugin.parseMessage(hoverText)));
    }

    private Component createHereMention(Player sender) {
        // @here with &n underline
        String format = plugin.getConfig().getString(
                "mentions.formats.here",
                "<gradient:#00C9FF:#92FE9D><bold>&n@HERE&r</bold></gradient>");

        String hoverText = "<gradient:#00C9FF:#92FE9D>📢 Active Players Mentioned!</gradient>\n" +
                "<gray>by <yellow>" + sender.getName() + "</yellow></gray>";

        return plugin.parseMessage(format)
                .hoverEvent(HoverEvent.showText(plugin.parseMessage(hoverText)));
    }

    private void notifyPlayer(Player target, Player sender) {
        // Play sound
        playMentionSound(target, sender);

        // Particles ONLY for operator mentions
        if (sender.hasPermission("dgchat.mention.operator")) {
            if (plugin.getConfig().getBoolean("mentions.particles-enabled", true)) {
                spawnOperatorParticles(target);
            }
        }

        // Show title
        if (plugin.getConfig().getBoolean("mentions.title-enabled", true)) {
            showMentionTitle(target, sender);
        }

        // Show actionbar
        if (plugin.getConfig().getBoolean("mentions.actionbar-enabled", true)) {
            showMentionActionbar(target, sender);
        }
    }

    private void playMentionSound(Player target, Player sender) {
        if (!plugin.getConfig().getBoolean("mentions.sound-enabled", true)) {
            return;
        }

        String soundName = plugin.getConfig().getString("sounds.mention-receive", "ENTITY_EXPERIENCE_ORB_PICKUP");
        Sound sound;
        try {
            sound = Sound.valueOf(soundName);
        } catch (IllegalArgumentException e) {
            sound = Sound.ENTITY_EXPERIENCE_ORB_PICKUP;
        }

        if (sender.hasPermission("dgchat.mention.operator")) {
            // Dramatic sound for operator
            final Sound finalSound = sound;
            new BukkitRunnable() {
                int count = 0;
                float pitch = 0.8f;

                @Override
                public void run() {
                    if (count >= 3 || !target.isOnline()) {
                        cancel();
                        return;
                    }
                    target.playSound(target.getLocation(), finalSound, 0.8f, pitch);
                    pitch += 0.2f;
                    count++;
                }
            }.runTaskTimer(plugin, 0L, 2L);
        } else {
            // Simple sound for default
            target.playSound(target.getLocation(), sound, 0.8f, 1.0f);
        }

        // Notify sender
        String sendSoundName = plugin.getConfig().getString("sounds.mention-send", "ENTITY_EXPERIENCE_ORB_PICKUP");
        try {
            Sound sendSound = Sound.valueOf(sendSoundName);
            sender.playSound(sender.getLocation(), sendSound, 0.5f, 1.2f);
        } catch (IllegalArgumentException ignored) {}
    }

    private void spawnOperatorParticles(Player target) {
        Location loc = target.getLocation().add(0, 2.2, 0);

        new BukkitRunnable() {
            int ticks = 0;
            double angle = 0;

            @Override
            public void run() {
                if (ticks >= 30 || !target.isOnline()) {
                    cancel();
                    return;
                }

                for (int i = 0; i < 3; i++) {
                    double x = Math.cos(angle + (i * Math.PI * 2 / 3)) * 0.5;
                    double z = Math.sin(angle + (i * Math.PI * 2 / 3)) * 0.5;

                    Location particleLoc = loc.clone().add(x, (ticks * 0.03), z);
                    target.getWorld().spawnParticle(Particle.FLAME, particleLoc, 1, 0, 0, 0, 0);
                    target.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, particleLoc, 1, 0, 0, 0, 0);
                }

                angle += 0.3;
                ticks++;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    private void showMentionTitle(Player target, Player sender) {
        Component title;
        Component subtitle;
        Title.Times times;

        if (sender.hasPermission("dgchat.mention.operator")) {
            title = plugin.parseMessage(
                    "<gradient:#FF416C:#FF4B2B><bold>⚡ OPERATOR MENTION ⚡</bold></gradient>");
            subtitle = plugin.parseMessage(
                    "<gradient:#FA709A:#FEE140>" + sender.getName() + " needs your attention!</gradient>");
            times = Title.Times.times(
                    Duration.ofMillis(200),
                    Duration.ofMillis(3000),
                    Duration.ofMillis(500)
            );
        } else if (sender.hasPermission("dgchat.mention.vip")) {
            title = plugin.parseMessage(
                    "<gradient:#FFD700:#FF8C00><bold>⭐ VIP MENTION ⭐</bold></gradient>");
            subtitle = plugin.parseMessage(
                    "<gradient:#F7971E:#FFD200>" + sender.getName() + " mentioned you!</gradient>");
            times = Title.Times.times(
                    Duration.ofMillis(200),
                    Duration.ofMillis(2500),
                    Duration.ofMillis(400)
            );
        } else {
            title = plugin.parseMessage(
                    "<gradient:#667EEA:#764BA2><bold>Mentioned!</bold></gradient>");
            subtitle = plugin.parseMessage(
                    "<gradient:#43E97B:#38F9D7>" + sender.getName() + " mentioned you</gradient>");
            times = Title.Times.times(
                    Duration.ofMillis(150),
                    Duration.ofMillis(2000),
                    Duration.ofMillis(300)
            );
        }

        target.showTitle(Title.title(title, subtitle, times));
    }

    private void showMentionActionbar(Player target, Player sender) {
        int duration = plugin.getConfig().getInt("mentions.actionbar-duration", 10);

        if (sender.hasPermission("dgchat.mention.operator")) {
            // Operator animated actionbar
            String[] frames = {
                    "<gradient:#FF416C:#FF4B2B>»</gradient> <yellow>%sender%</yellow> <gray>mentioned you</gray> <gradient:#FF416C:#FF4B2B>«</gradient>",
                    "<gradient:#FA709A:#FEE140>»</gradient> <yellow>%sender%</yellow> <gray>mentioned you</gray> <gradient:#FA709A:#FEE140>«</gradient>",
                    "<gradient:#FC466B:#3F5EFB>»</gradient> <yellow>%sender%</yellow> <gray>mentioned you</gray> <gradient:#FC466B:#3F5EFB>«</gradient>",
            };

            new BukkitRunnable() {
                int ticks = 0;
                int frameIndex = 0;
                final int maxTicks = duration * 20;

                @Override
                public void run() {
                    if (ticks >= maxTicks || !target.isOnline()) {
                        cancel();
                        return;
                    }

                    String frame = frames[frameIndex % frames.length].replace("%sender%", sender.getName());
                    target.sendActionBar(plugin.parseMessage(frame));

                    frameIndex++;
                    ticks += 10;
                }
            }.runTaskTimer(plugin, 0L, 10L);

        } else if (sender.hasPermission("dgchat.mention.vip")) {
            // VIP actionbar
            String[] frames = {
                    "<gradient:#FFD700:#FF8C00>»</gradient> <gold>%sender%</gold> <gray>mentioned you</gray> <gradient:#FFD700:#FF8C00>«</gradient>",
                    "<gradient:#F7971E:#FFD200>»</gradient> <gold>%sender%</gold> <gray>mentioned you</gray> <gradient:#F7971E:#FFD200>«</gradient>",
            };

            new BukkitRunnable() {
                int ticks = 0;
                int frameIndex = 0;
                final int maxTicks = duration * 20;

                @Override
                public void run() {
                    if (ticks >= maxTicks || !target.isOnline()) {
                        cancel();
                        return;
                    }

                    String frame = frames[frameIndex % frames.length].replace("%sender%", sender.getName());
                    target.sendActionBar(plugin.parseMessage(frame));

                    frameIndex++;
                    ticks += 12;
                }
            }.runTaskTimer(plugin, 0L, 12L);

        } else {
            // Default clean actionbar (no animation, simple and clean)
            Component actionbar = plugin.parseMessage(
                    "<gray>»</gray> <white>" + sender.getName() + "</white> <gray>mentioned you</gray> <gray>«</gray>");

            new BukkitRunnable() {
                int ticks = 0;
                final int maxTicks = duration * 20;

                @Override
                public void run() {
                    if (ticks >= maxTicks || !target.isOnline()) {
                        cancel();
                        return;
                    }

                    target.sendActionBar(actionbar);
                    ticks += 20;
                }
            }.runTaskTimer(plugin, 0L, 20L);
        }
    }

    private void notifyEveryone(Player sender) {
        Sound sound;
        try {
            sound = Sound.valueOf(plugin.getConfig().getString("sounds.mention-receive", "ENTITY_EXPERIENCE_ORB_PICKUP"));
        } catch (IllegalArgumentException e) {
            sound = Sound.ENTITY_EXPERIENCE_ORB_PICKUP;
        }

        Component title = plugin.parseMessage(
                "<gradient:#FF0000:#FF6B6B><bold>@EVERYONE</bold></gradient>");
        Component subtitle = plugin.parseMessage(
                "<gradient:#FA709A:#FEE140>" + sender.getName() + " mentioned everyone!</gradient>");

        Title.Times times = Title.Times.times(
                Duration.ofMillis(200),
                Duration.ofMillis(3500),
                Duration.ofMillis(500)
        );

        for (Player player : Bukkit.getOnlinePlayers()) {
            final Sound finalSound = sound;
            new BukkitRunnable() {
                int count = 0;

                @Override
                public void run() {
                    if (count >= 3 || !player.isOnline()) {
                        cancel();
                        return;
                    }
                    player.playSound(player.getLocation(), finalSound, 1.0f, 1.0f + (count * 0.15f));
                    count++;
                }
            }.runTaskTimer(plugin, 0L, 3L);

            player.showTitle(Title.title(title, subtitle, times));

            // Actionbar for everyone
            showEveryoneActionbar(player, sender);

            // Particles only if sender is operator
            if (sender.hasPermission("dgchat.mention.operator")) {
                if (plugin.getConfig().getBoolean("mentions.particles-enabled", true)) {
                    spawnEveryoneParticles(player);
                }
            }
        }
    }

    private void notifyHere(Player sender) {
        Sound sound;
        try {
            sound = Sound.valueOf(plugin.getConfig().getString("sounds.mention-receive", "ENTITY_EXPERIENCE_ORB_PICKUP"));
        } catch (IllegalArgumentException e) {
            sound = Sound.ENTITY_EXPERIENCE_ORB_PICKUP;
        }

        Component title = plugin.parseMessage(
                "<gradient:#00C9FF:#92FE9D><bold>@HERE</bold></gradient>");
        Component subtitle = plugin.parseMessage(
                "<gradient:#11998E:#38EF7D>" + sender.getName() + " needs attention!</gradient>");

        Title.Times times = Title.Times.times(
                Duration.ofMillis(200),
                Duration.ofMillis(2500),
                Duration.ofMillis(400)
        );

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.playSound(player.getLocation(), sound, 0.9f, 1.1f);
            player.showTitle(Title.title(title, subtitle, times));

            player.sendActionBar(plugin.parseMessage(
                    "<gray>»</gray> <white>" + sender.getName() + "</white> <gray>mentioned active players</gray> <gray>«</gray>"));
        }
    }

    private void showEveryoneActionbar(Player player, Player sender) {
        String[] frames = {
                "<gradient:#FF0000:#FF6B6B>»</gradient> <red>@EVERYONE</red> <gray>by</gray> <white>%sender%</white> <gradient:#FF0000:#FF6B6B>«</gradient>",
                "<gradient:#FF6B6B:#FF0000>»</gradient> <red>@EVERYONE</red> <gray>by</gray> <white>%sender%</white> <gradient:#FF6B6B:#FF0000>«</gradient>",
        };

        new BukkitRunnable() {
            int ticks = 0;
            int frameIndex = 0;
            final int maxTicks = 100;

            @Override
            public void run() {
                if (ticks >= maxTicks || !player.isOnline()) {
                    cancel();
                    return;
                }

                String frame = frames[frameIndex % frames.length].replace("%sender%", sender.getName());
                player.sendActionBar(plugin.parseMessage(frame));

                frameIndex++;
                ticks += 10;
            }
        }.runTaskTimer(plugin, 0L, 10L);
    }

    private void spawnEveryoneParticles(Player player) {
        Location loc = player.getLocation();

        new BukkitRunnable() {
            int ticks = 0;
            double radius = 0;

            @Override
            public void run() {
                if (ticks >= 20 || !player.isOnline()) {
                    cancel();
                    return;
                }

                for (int i = 0; i < 12; i++) {
                    double angle = (2 * Math.PI / 12) * i;
                    double x = Math.cos(angle) * radius;
                    double z = Math.sin(angle) * radius;

                    Location particleLoc = loc.clone().add(x, 0.5, z);
                    player.getWorld().spawnParticle(Particle.FLAME, particleLoc, 1, 0, 0, 0, 0);
                    player.getWorld().spawnParticle(Particle.ENCHANTED_HIT, particleLoc, 1, 0, 0, 0, 0);
                }

                radius += 0.3;
                ticks++;
            }
        }.runTaskTimer(plugin, 0L, 2L);
    }

    public boolean toggleMentions(Player player) {
        return true;
    }
}