package com.dangergod.dgchat.managers;

import com.dangergod.dgchat.DGChat;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.*;

public class MessageManager {
    
    private final DGChat plugin;
    private final Map<UUID, UUID> lastMessaged = new HashMap<>();
    private final Set<UUID> msgToggled = new HashSet<>();
    
    public MessageManager(DGChat plugin) {
        this.plugin = plugin;
    }
    
    public void reload() {}

    // ── Message helpers ──────────────────────────────────────────

    public String getMessage(String path) {
        return plugin.getMessages().getString(path, "Message not found: " + path);
    }

    public Component getParsedMessage(String path) {
        return plugin.parseMessage(getMessage(path));
    }

    public Component getParsedMessage(String path, Map<String, String> placeholders) {
        String message = getMessage(path);
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            message = message.replace(entry.getKey(), entry.getValue());
        }
        return plugin.parseMessage(message);
    }
    
    public boolean hasMessagesToggled(Player player) {
        return msgToggled.contains(player.getUniqueId());
    }
    
    public boolean toggleMessages(Player player) {
        UUID uuid = player.getUniqueId();
        if (msgToggled.contains(uuid)) {
            msgToggled.remove(uuid);
            player.sendMessage(plugin.parseMessage(
                "<gradient:#58FF00:#29FF06>📨 Private messages enabled!</gradient>"));
        } else {
            msgToggled.add(uuid);
            player.sendMessage(plugin.parseMessage(
                "<color:#FF4444>📨 Private messages disabled!</color>"));
        }
        return !msgToggled.contains(uuid);
    }
    
    public void sendMessage(Player sender, Player receiver, String message) {
        if (!plugin.getConfig().getBoolean("private-messages.enabled", true)) {
            sender.sendMessage(plugin.parseMessage(
                "<color:#FF4444>⚠ Private messaging is currently disabled!</color>"));
            return;
        }
        
        if (hasMessagesToggled(receiver)) {
            sender.sendMessage(plugin.parseMessage(
                "<color:#FF4444>⚠ " + receiver.getName() + " has private messages disabled!</color>"));
            return;
        }
        
        // Update last messaged
        lastMessaged.put(sender.getUniqueId(), receiver.getUniqueId());
        lastMessaged.put(receiver.getUniqueId(), sender.getUniqueId());
        
        // Get formats from config
        String senderFormat = plugin.getConfig().getString(
            "private-messages.format.sender",
            "<gradient:#00FF00:#32CD32>[me → %receiver%]</gradient> %message%");
        String receiverFormat = plugin.getConfig().getString(
            "private-messages.format.receiver",
            "<gradient:#00FFFF:#1E90FF>[%sender% → me]</gradient> %message%");
        
        // Replace placeholders
        senderFormat = senderFormat.replace("%receiver%", receiver.getName()).replace("%message%", message);
        receiverFormat = receiverFormat.replace("%sender%", sender.getName()).replace("%message%", message);
        
        // Create components
        Component senderComponent = plugin.parseMessage(senderFormat);
        Component receiverComponent = plugin.parseMessage(receiverFormat);
        
        // Add click to reply functionality
        if (plugin.getConfig().getBoolean("private-messages.click-to-reply", true)) {
            receiverComponent = receiverComponent
                .hoverEvent(HoverEvent.showText(
                    plugin.parseMessage("<yellow>Click to reply to " + sender.getName() + "</yellow>")))
                .clickEvent(ClickEvent.suggestCommand("/msg " + sender.getName() + " "));
        }
        
        // Send messages
        sender.sendMessage(senderComponent);
        receiver.sendMessage(receiverComponent);
        
        // Play sound
        if (plugin.getConfig().getBoolean("private-messages.sound-enabled", true)) {
            String soundName = plugin.getConfig().getString("sounds.private-message", "BLOCK_NOTE_BLOCK_CHIME");
            Sound sound;
            try {
                sound = Sound.valueOf(soundName);
            } catch (IllegalArgumentException e) {
                sound = Sound.BLOCK_NOTE_BLOCK_CHIME;
            }
            
            receiver.playSound(receiver.getLocation(), sound, 1.0f, 1.0f);
        }
    }
    
    public void sendMessage(Player sender, String receiverName, String message) {
        Player receiver = Bukkit.getPlayer(receiverName);
        if (receiver == null) {
            sender.sendMessage(plugin.parseMessage(
                "<color:#FF4444>⚠ Player " + receiverName + " is not online!</color>"));
            return;
        }
        
        if (receiver.equals(sender)) {
            sender.sendMessage(plugin.parseMessage(
                "<color:#FF4444>⚠ You cannot message yourself!</color>"));
            return;
        }
        
        sendMessage(sender, receiver, message);
    }
    
    public void replyToLastMessage(Player sender, String message) {
        UUID lastUUID = lastMessaged.get(sender.getUniqueId());
        if (lastUUID == null) {
            sender.sendMessage(plugin.parseMessage(
                "<color:#FF4444>⚠ You have no one to reply to!</color>"));
            return;
        }
        
        Player receiver = Bukkit.getPlayer(lastUUID);
        if (receiver == null) {
            sender.sendMessage(plugin.parseMessage(
                "<color:#FF4444>⚠ The player you're trying to reply to is no longer online!</color>"));
            return;
        }
        
        sendMessage(sender, receiver, message);
    }
    
    public Map<UUID, UUID> getLastMessaged() {
        return new HashMap<>(lastMessaged);
    }
    
    public Set<UUID> getMsgToggled() {
        return new HashSet<>(msgToggled);
    }
}