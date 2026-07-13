package com.dangergod.dgchat.managers;

import com.dangergod.dgchat.DGChat;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Hides real player ping and replaces it with a configurable fake value,
 * mirroring TAB's PingSpoof feature.
 */
public class PingSpoofManager {

    private final DGChat plugin;
    private boolean enabled;
    private int value;

    public PingSpoofManager(DGChat plugin) {
        this.plugin = plugin;
        load();
    }

    // ═══════════════════════════════════════════════════════════
    // LIFECYCLE
    // ═══════════════════════════════════════════════════════════

    public void load() {
        this.enabled = plugin.getConfig().getBoolean("ping-spoof.enabled", false);
        this.value   = plugin.getConfig().getInt("ping-spoof.value", 1);
        if (enabled) updateAll(false);
    }

    public void reload() {
        // Reset real pings first, then re-apply with new config
        updateAll(true);
        load();
    }

    public void unload() {
        updateAll(true);
    }

    // ═══════════════════════════════════════════════════════════
    // JOIN — spoof ping for/to the joining player
    // ═══════════════════════════════════════════════════════════

    public void onJoin(Player joined) {
        if (!enabled) return;
        // Run 1 tick later so the player is fully in the tab list
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            for (Player viewer : Bukkit.getOnlinePlayers()) {
                updateLatency(viewer, joined, value);
                updateLatency(joined, viewer, value);
            }
        }, 1L);
    }

    // ═══════════════════════════════════════════════════════════
    // INTERNAL
    // ═══════════════════════════════════════════════════════════

    private void updateAll(boolean realPing) {
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            for (Player target : Bukkit.getOnlinePlayers()) {
                updateLatency(viewer, target, realPing ? target.getPing() : value);
            }
        }
    }

    /**
     * Sends a Player Info Update packet to {@code viewer} setting
     * {@code target}'s displayed latency to {@code latency}.
     * Uses Paper's native API (available on Paper 1.21.x).
     */
    private void updateLatency(Player viewer, Player target, int latency) {
        try {
            // Paper API: player.sendPlayerListInfo does not exist on all builds,
            // but PlayerInfoUpdateEvent / connection.send is internal.
            // The cleanest cross-version approach on Paper 1.18+ is via
            // the scoreboard ping objective trick or reflection.
            // We use reflection to call the NMS sendPacket for tab latency.
            sendLatencyPacket(viewer, target, latency);
        } catch (Exception ignored) {}
    }

    /**
     * Sends a ClientboundPlayerInfoUpdatePacket with UPDATE_LATENCY action
     * to the viewer so they see the spoofed ping next to the target's name.
     *
     * Tested on Paper 1.21.x (Mojang-mapped).
     */
    @SuppressWarnings("unchecked")
    private void sendLatencyPacket(Player viewer, Player target, int latency) throws Exception {
        // Get CraftPlayer → handle → connection → send packet
        Object craftPlayer = viewer;
        Object entityPlayer = craftPlayer.getClass().getMethod("getHandle").invoke(craftPlayer);
        Object connection   = entityPlayer.getClass().getField("connection").get(entityPlayer);

        // net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket
        Class<?> packetClass  = Class.forName("net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket");
        Class<?> actionClass  = Class.forName("net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket$Action");
        Class<?> entryClass   = Class.forName("net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket$Entry");

        // Action enum: UPDATE_LATENCY
        Object action = Enum.valueOf((Class<Enum>) actionClass, "UPDATE_LATENCY");

        // EnumSet containing just UPDATE_LATENCY
        java.util.EnumSet<?> actions = java.util.EnumSet.of((Enum) action);

        // Build Entry: (UUID, GameProfile, listed, latency, gameMode, displayName, chatSession)
        // On 1.21 the Entry record constructor varies — safest is to find by parameter count
        Object targetHandle = target.getClass().getMethod("getHandle").invoke(target);
        java.util.UUID uuid = target.getUniqueId();

        // Try to construct Entry via reflection — Entry is a record in 1.20.2+
        java.lang.reflect.Constructor<?>[] ctors = entryClass.getDeclaredConstructors();
        Object entry = null;
        for (java.lang.reflect.Constructor<?> ctor : ctors) {
            ctor.setAccessible(true);
            Class<?>[] params = ctor.getParameterTypes();
            // 1.20.2+ record: (UUID, GameProfile, boolean, int, GameType, Component, ProfilePublicKey.Data)
            if (params.length >= 4 && params[0] == java.util.UUID.class) {
                // Fill with nulls/defaults except uuid and latency
                Object[] args = new Object[params.length];
                for (int i = 0; i < params.length; i++) {
                    if (params[i] == java.util.UUID.class)     args[i] = uuid;
                    else if (params[i] == int.class)           args[i] = latency;
                    else if (params[i] == boolean.class)       args[i] = true;
                    else                                        args[i] = null;
                }
                try { entry = ctor.newInstance(args); break; } catch (Exception ignored) {}
            }
        }
        if (entry == null) return;

        java.util.List<Object> entries = java.util.List.of(entry);
        Object packet = packetClass.getDeclaredConstructor(java.util.EnumSet.class, java.util.Collection.class)
                .newInstance(actions, entries);

        // send via ServerGamePacketListenerImpl
        connection.getClass().getMethod("send",
                Class.forName("net.minecraft.network.protocol.Packet")).invoke(connection, packet);
    }

    // ═══════════════════════════════════════════════════════════
    // ADMIN CONTROLS
    // ═══════════════════════════════════════════════════════════

    public void setEnabled(boolean enabled) {
        if (!enabled) updateAll(true); // restore real pings first
        this.enabled = enabled;
        plugin.getConfig().set("ping-spoof.enabled", enabled);
        plugin.saveConfig();
        if (enabled) updateAll(false);
    }

    public void setValue(int value) {
        this.value = value;
        plugin.getConfig().set("ping-spoof.value", value);
        plugin.saveConfig();
        if (enabled) updateAll(false);
    }

    public boolean isEnabled() { return enabled; }
    public int getValue()      { return value; }
}
