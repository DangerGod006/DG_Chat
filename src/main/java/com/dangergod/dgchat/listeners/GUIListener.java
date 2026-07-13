package com.dangergod.dgchat.listeners;

import com.dangergod.dgchat.DGChat;
import com.dangergod.dgchat.managers.WhitelistGUI;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

public class GUIListener implements Listener {

    private final DGChat plugin;

    public GUIListener(DGChat plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }

        Player player = (Player) event.getWhoClicked();
        String title = PlainTextComponentSerializer.plainText().serialize(event.getView().title());

        if (!title.contains("ᴡʜɪᴛᴇʟɪꜱᴛ ᴍᴀɴᴀɢᴇʀ")) {
            return;
        }
        event.setCancelled(true);

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) {
            return;
        }

        int slot        = event.getRawSlot();
        int currentPage = WhitelistGUI.getPageFromTitle(title);
        int totalPages  = getTotalPagesFromTitle(title);

        // ── Previous page (slot 45) ──────────────────────────────
        if (slot == 45) {
            if (clicked.getType() == Material.GRAY_STAINED_GLASS_PANE) {
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.5f, 0.5f);
                return;
            }
            if (clicked.getType() == Material.SPECTRAL_ARROW) {
                if (currentPage > 0) {
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.0f);
                    plugin.getWhitelistGUI().open(player, currentPage - 1);
                } else {
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.5f, 0.5f);
                }
            }
            return;
        }

        // ── Refresh (slot 49) ────────────────────────────────────
        if (slot == 49 && clicked.getType() == Material.LIME_DYE) {
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.5f, 1.5f);
            plugin.getWhitelistGUI().open(player, currentPage);
            return;
        }

        // ── Sort mode (slot 50) ──────────────────────────────────
        if (slot == 50 && clicked.getType() == Material.HOPPER) {
            player.playSound(player.getLocation(), Sound.ITEM_ARMOR_EQUIP_CHAIN, 0.8f, 1.2f);
            plugin.getWhitelistGUI().cycleSortMode(player);
            plugin.getWhitelistGUI().open(player, 0);
            return;
        }

        // ── Next page (slot 53) ──────────────────────────────────
        if (slot == 53) {
            if (clicked.getType() == Material.GRAY_STAINED_GLASS_PANE) {
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.5f, 0.5f);
                return;
            }
            if (clicked.getType() == Material.SPECTRAL_ARROW) {
                if (currentPage < totalPages - 1) {
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.0f);
                    plugin.getWhitelistGUI().open(player, currentPage + 1);
                } else {
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.5f, 0.5f);
                }
            }
            return;
        }

        // ── Player head — shift-click to remove (slots 0–35) ────
        if (slot >= 0 && slot < 36 && clicked.getType() == Material.PLAYER_HEAD) {
            if (!event.isShiftClick()) {
                return;
            }

            SkullMeta meta = (SkullMeta) clicked.getItemMeta();
            if (meta == null) {
                return;
            }

            OfflinePlayer target = meta.getOwningPlayer();
            if (target == null) {
                return;
            }

            if (!player.hasPermission("dgchat.whitelist")) {
                player.sendMessage(plugin.parseMessage("<gradient:#ED213A:#93291E>❌ ɴᴏ ᴘᴇʀᴍɪꜱꜱɪᴏɴ!</gradient>"));
                player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_LAND, 0.5f, 1.0f);
                return;
            }

            target.setWhitelisted(false);
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.7f, 1.0f);
            player.sendMessage(plugin.parseMessage(
                    "<gradient:#ED213A:#93291E>✖ ʀᴇᴍᴏᴠᴇᴅ</gradient> <yellow>"
                    + target.getName() + "</yellow> <gray>ꜰʀᴏᴍ ᴡʜɪᴛᴇʟɪꜱᴛ</gray>"));

            Bukkit.getScheduler().runTaskLater(plugin,
                    () -> plugin.getWhitelistGUI().open(player, currentPage), 1L);
        }
    }

    // ── Helpers ──────────────────────────────────────────────────

    private int getTotalPagesFromTitle(String title) {
        try {
            // Title format: "ᴡʜɪᴛᴇʟɪꜱᴛ ᴍᴀɴᴀɢᴇʀ » X/Y"
            int slash = title.lastIndexOf('/');
            if (slash == -1) {
                return 1;
            }
            int end = slash + 1;
            while (end < title.length() && Character.isDigit(title.charAt(end))) {
                end++;
            }
            return Integer.parseInt(title.substring(slash + 1, end).trim());
        } catch (Exception e) {
            return 1;
        }
    }
}
