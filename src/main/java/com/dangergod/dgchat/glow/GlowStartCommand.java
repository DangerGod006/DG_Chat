package com.dangergod.dgchat.glow;

import com.dangergod.dgchat.DGChat;
import fun.danger.iris.api.GlowAPI;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public class GlowStartCommand implements CommandExecutor {

    private final DGChat plugin;
    private final boolean isStop;

    public GlowStartCommand(DGChat plugin, boolean isStop) {
        this.plugin = plugin;
        this.isStop = isStop;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        GlowEventManager gm = plugin.getGlowEventManager();

        if (GlowAPI.get() == null) {
            sender.sendMessage(plugin.getMiniMessage().deserialize(
                    plugin.getGlowMsg("glow-api-missing", "<red>DG_GLOW not installed!</red>")));
            return true;
        }

        if (isStop) {
            if (!GlowEventManager.isRunning) {
                sender.sendMessage(plugin.getMiniMessage().deserialize(
                        plugin.getGlowMsg("not-running", "<red>No event running.</red>")));
                return true;
            }
            gm.cancel();
            sender.sendMessage(plugin.getMiniMessage().deserialize(
                    plugin.getGlowMsg("stopped", "<green>Stopped.</green>")));
            return true;
        }

        // /glowstart [seconds]
        if (GlowEventManager.isRunning) {
            sender.sendMessage(plugin.getMiniMessage().deserialize(
                    plugin.getGlowMsg("already-running", "<red>Already running!</red>")));
            return true;
        }

        int countdown = 0;
        if (args.length >= 1) {
            try { countdown = Integer.parseInt(args[0]); } catch (NumberFormatException ignored) {}
        }

        boolean ok = gm.start(countdown);
        if (!ok) {
            sender.sendMessage(plugin.getMiniMessage().deserialize(
                    plugin.getGlowMsg("not-enough-players", "<red>Not enough players!</red>")));
        }
        return true;
    }
}
