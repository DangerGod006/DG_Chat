package com.dangergod.dgchat.managers;

import com.dangergod.dgchat.DGChat;
import com.dangergod.dgchat.utils.ColorUtil;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.user.User;
import net.luckperms.api.model.user.UserManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Nametag manager for handling player display names, prefixes, and suffixes
 * using scoreboard teams
 *
 * @author DANGERxDEV
 */
public class NameTagManager {
    private final DGChat plugin;
    private LuckPerms luckPerms;
    private Scoreboard scoreboard;
    private Map<UUID, Team> playerTeams = new ConcurrentHashMap<>();
    
    public NameTagManager(DGChat plugin) {
        this.plugin = plugin;
        this.scoreboard = Bukkit.getScoreboardManager().getNewScoreboard();
        
        if (Bukkit.getPluginManager().getPlugin("LuckPerms") != null) {
            this.luckPerms = net.luckperms.api.LuckPermsProvider.get();
        }
    }
    
    public void onJoin(Player player) {
        if (!isEnabled()) return;
        applyNameTag(player);
        player.setScoreboard(scoreboard);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;
            for (Player other : Bukkit.getOnlinePlayers()) {
                if (other != player) applyNameTag(other);
            }
        }, 2L);
    }
    
    public void applyNameTag(Player player) {
        if (!isEnabled()) return;
        if (luckPerms == null) return;
        
        UserManager userManager = luckPerms.getUserManager();
        User user = userManager.getUser(player.getUniqueId());
        if (user == null) return;
        
        String groupName = user.getPrimaryGroup();
        Group group = luckPerms.getGroupManager().getGroup(groupName);

        String teamName = getTeamName(player);
        Team team = scoreboard.getTeam(teamName);
        if (team == null) {
            team = scoreboard.registerNewTeam(teamName);
        }
        
        String prefix = plugin.getConfig().getString("nametags.groups." + groupName + ".prefix", "");
        String suffix = plugin.getConfig().getString("nametags.groups." + groupName + ".suffix", "");
        
        List<String> groupList = plugin.getConfig().getStringList("nametags.groups-list");
        if (groupList.contains(groupName)) {
            prefix = plugin.getConfig().getString("nametags.groups." + groupName + ".prefix", "");
            suffix = plugin.getConfig().getString("nametags.groups." + groupName + ".suffix", "");
        }
        
        team.prefix(plugin.parseMessage(ColorUtil.translate(prefix)));
        team.suffix(plugin.parseMessage(ColorUtil.translate(suffix)));
        
        if (team.getOption(Team.Option.NAME_TAG_VISIBILITY) != Team.OptionStatus.ALWAYS) {
            team.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.ALWAYS);
        }
        
        if (team.getOption(Team.Option.COLLISION_RULE) != Team.OptionStatus.ALWAYS) {
            team.setOption(Team.Option.COLLISION_RULE, Team.OptionStatus.ALWAYS);
        }
        
        if (!team.hasEntry(player.getName())) team.addEntry(player.getName());
        player.setScoreboard(scoreboard);
        
        playerTeams.put(player.getUniqueId(), team);
    }
    
    private String getTeamName(Player player) {
        String groupName = "default";
        if (luckPerms != null) {
            User user = luckPerms.getUserManager().getUser(player.getUniqueId());
            if (user != null) groupName = user.getPrimaryGroup();
        }
        
        int weight = 999;
        if (luckPerms != null) {
            Group group = luckPerms.getGroupManager().getGroup(groupName);
            if (group != null && group.getWeight().isPresent()) {
                weight = 999 - group.getWeight().getAsInt();
            }
        }
        
        String name = String.format("%03d", weight) + "_" + player.getName();
        if (name.length() > 16) name = name.substring(0, 16);
        return name;
    }
    
    public void onQuit(Player player) {
        playerTeams.remove(player.getUniqueId());
    }
    
    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("nametags.enabled", true);
    }
    
    public Scoreboard getScoreboard() {
        return this.scoreboard;
    }

    public void reload() {
    }
}
