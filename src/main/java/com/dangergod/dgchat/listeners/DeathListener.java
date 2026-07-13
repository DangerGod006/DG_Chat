// ═══════════════════════════════════════════════════════════
// DeathListener.java
// ═══════════════════════════════════════════════════════════

package com.dangergod.dgchat.listeners;

import com.dangergod.dgchat.DGChat;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;

public class DeathListener implements Listener {

    private final DGChat plugin;

    public DeathListener(DGChat plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerDeath(PlayerDeathEvent event) {
        if (!plugin.getConfig().getBoolean("death-messages.enabled", true)) {
            return;
        }

        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        String victimName = victim.getName();

        // Cancel default death message
        event.deathMessage(null);

        Component deathMessage;

        if (killer != null) {
            // PvP Death
            deathMessage = buildPvPDeathMessage(victim, killer);
        } else if (victim.getLastDamageCause() != null) {
            // Environmental Death
            deathMessage = buildEnvironmentalDeathMessage(victim);
        } else {
            // Unknown death
            deathMessage = plugin.parseMessage(
                    "<gradient:#808080:#A0A0A0>" + victimName + "</gradient> <gray>died mysteriously</gray>");
        }

        // Broadcast the death message
        Bukkit.broadcast(deathMessage);
    }

    private Component buildPvPDeathMessage(Player victim, Player killer) {
        String victimName = victim.getName();
        String killerName = killer.getName();

        // Get weapon name
        ItemStack weapon = killer.getInventory().getItemInMainHand();
        String weaponName = getWeaponName(weapon);

        String victimGrad = "<gradient:#11998E:#38EF7D>" + victimName + "</gradient>";
        String killerGrad = "<gradient:#ED213A:#93291E>" + killerName + "</gradient>";

        if (weaponName != null) {
            return plugin.parseMessage(
                    "<gray>☠</gray> " + victimGrad + " <gradient:#F7971E:#FFD200>was slain by</gradient> " +
                            killerGrad + " <gray>using</gray> <gradient:#667EEA:#764BA2>" + weaponName + "</gradient>");
        } else {
            return plugin.parseMessage(
                    "<gray>☠</gray> " + victimGrad + " <gradient:#F7971E:#FFD200>was defeated by</gradient> " + killerGrad);
        }
    }

    private Component buildEnvironmentalDeathMessage(Player victim) {
        String victimName = victim.getName();
        DamageCause cause = victim.getLastDamageCause().getCause();

        switch (cause) {
            case FALL:
                return plugin.parseMessage(
                        "<gray>💀</gray> <gradient:#87CEEB:#4682B4>" + victimName + "</gradient> <gradient:#A0A0A0:#D0D0D0>fell from a high place</gradient>");

            case DROWNING:
                return plugin.parseMessage(
                        "<gray>💀</gray> <gradient:#1E90FF:#00BFFF>" + victimName + "</gradient> <gradient:#4169E1:#1E90FF>drowned</gradient>");

            case LAVA:
                return plugin.parseMessage(
                        "<gray>💀</gray> <gradient:#FF4500:#FF6347>" + victimName + "</gradient> <gradient:#FF8C00:#FFA500>tried to swim in lava</gradient>");

            case FIRE:
            case FIRE_TICK:
                return plugin.parseMessage(
                        "<gray>💀</gray> <gradient:#FF6347:#FF4500>" + victimName + "</gradient> <gradient:#FFA500:#FFD700>burned to death</gradient>");

            case VOID:
                return plugin.parseMessage(
                        "<gray>💀</gray> <gradient:#4B0082:#8A2BE2>" + victimName + "</gradient> <gradient:#9400D3:#BA55D3>fell into the void</gradient>");

            case BLOCK_EXPLOSION:
            case ENTITY_EXPLOSION:
                return plugin.parseMessage(
                        "<gray>💀</gray> <gradient:#FF4500:#DC143C>" + victimName + "</gradient> <gradient:#FFA500:#FF6347>was blown up</gradient>");

            case SUFFOCATION:
                return plugin.parseMessage(
                        "<gray>💀</gray> <gradient:#696969:#808080>" + victimName + "</gradient> <gradient:#A9A9A9:#C0C0C0>suffocated in a wall</gradient>");

            case STARVATION:
                return plugin.parseMessage(
                        "<gray>💀</gray> <gradient:#8B4513:#D2691E>" + victimName + "</gradient> <gradient:#DEB887:#F5DEB3>starved to death</gradient>");

            case WITHER:
                return plugin.parseMessage(
                        "<gray>💀</gray> <gradient:#2F4F4F:#000000>" + victimName + "</gradient> <gradient:#696969:#808080>withered away</gradient>");

            case POISON:
                return plugin.parseMessage(
                        "<gray>💀</gray> <gradient:#32CD32:#228B22>" + victimName + "</gradient> <gradient:#90EE90:#98FB98>was poisoned</gradient>");

            case MAGIC:
                return plugin.parseMessage(
                        "<gray>💀</gray> <gradient:#9400D3:#8A2BE2>" + victimName + "</gradient> <gradient:#DA70D6:#EE82EE>was killed by magic</gradient>");

            case LIGHTNING:
                return plugin.parseMessage(
                        "<gray>💀</gray> <gradient:#FFD700:#FFFF00>" + victimName + "</gradient> <gradient:#FFA500:#FF8C00>was struck by lightning</gradient>");

            case CONTACT:
                return plugin.parseMessage(
                        "<gray>💀</gray> <gradient:#228B22:#32CD32>" + victimName + "</gradient> <gradient:#90EE90:#98FB98>was pricked to death</gradient>");

            case CRAMMING:
                return plugin.parseMessage(
                        "<gray>💀</gray> <gradient:#A0522D:#8B4513>" + victimName + "</gradient> <gradient:#D2691E:#CD853F>was squished too much</gradient>");

            case FLY_INTO_WALL:
                return plugin.parseMessage(
                        "<gray>💀</gray> <gradient:#708090:#778899>" + victimName + "</gradient> <gradient:#B0C4DE:#ADD8E6>experienced kinetic energy</gradient>");

            case HOT_FLOOR:
                return plugin.parseMessage(
                        "<gray>💀</gray> <gradient:#FF4500:#DC143C>" + victimName + "</gradient> <gradient:#B22222:#8B0000>discovered the floor was lava</gradient>");

            case FREEZE:
                return plugin.parseMessage(
                        "<gray>💀</gray> <gradient:#00BFFF:#87CEEB>" + victimName + "</gradient> <gradient:#E0FFFF:#F0FFFF>froze to death</gradient>");

            case ENTITY_ATTACK:
            case ENTITY_SWEEP_ATTACK:
                return plugin.parseMessage(
                        "<gray>💀</gray> <gradient:#DC143C:#B22222>" + victimName + "</gradient> <gradient:#CD5C5C:#F08080>was slain</gradient>");

            case PROJECTILE:
                return plugin.parseMessage(
                        "<gray>💀</gray> <gradient:#808080:#A9A9A9>" + victimName + "</gradient> <gradient:#C0C0C0:#D3D3D3>was shot</gradient>");

            case FALLING_BLOCK:
                return plugin.parseMessage(
                        "<gray>💀</gray> <gradient:#A0522D:#8B4513>" + victimName + "</gradient> <gradient:#D2691E:#CD853F>was squashed by a falling block</gradient>");

            case THORNS:
                return plugin.parseMessage(
                        "<gray>💀</gray> <gradient:#9370DB:#8A2BE2>" + victimName + "</gradient> <gradient:#BA55D3:#DA70D6>was killed while attacking</gradient>");

            case DRAGON_BREATH:
                return plugin.parseMessage(
                        "<gray>💀</gray> <gradient:#9400D3:#4B0082>" + victimName + "</gradient> <gradient:#8A2BE2:#9932CC>was roasted by dragon's breath</gradient>");

            default:
                return plugin.parseMessage(
                        "<gray>💀</gray> <gradient:#808080:#A0A0A0>" + victimName + "</gradient> <gray>died</gray>");
        }
    }

    private String getWeaponName(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) {
            return null;
        }

        if (item.hasItemMeta() && item.getItemMeta().hasDisplayName()) {
            // Strip color codes from custom name
            return item.getItemMeta().getDisplayName()
                    .replaceAll("§[0-9a-fk-or]", "")
                    .replaceAll("&[0-9a-fk-or]", "");
        }

        // Format material name
        String materialName = item.getType().name().toLowerCase().replace("_", " ");
        String[] words = materialName.split(" ");
        StringBuilder formatted = new StringBuilder();

        for (String word : words) {
            if (!word.isEmpty()) {
                formatted.append(Character.toUpperCase(word.charAt(0)))
                        .append(word.substring(1))
                        .append(" ");
            }
        }

        return formatted.toString().trim();
    }
}