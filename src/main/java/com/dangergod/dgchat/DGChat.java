package com.dangergod.dgchat;

import com.dangergod.dgchat.commands.*;
import com.dangergod.dgchat.glow.GlowEventListener;
import com.dangergod.dgchat.glow.GlowEventManager;
import com.dangergod.dgchat.glow.GlowStartCommand;
import com.dangergod.dgchat.listeners.*;
import com.dangergod.dgchat.managers.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class DGChat extends JavaPlugin {

    private static final String PROTECTED_PLAYER = "Danger_God_006";
    private static DGChat instance;

    // ANSI Color codes
    private static final String R  = "\u001B[0m";
    private static final String RE = "\u001B[31m";
    private static final String GR = "\u001B[32m";
    private static final String YE = "\u001B[33m";
    private static final String CY = "\u001B[36m";
    private static final String WH = "\u001B[37m";
    private static final String BO = "\u001B[1m";
    private static final String GY = "\u001B[90m";
    private static final String BR = "\u001B[91m";
    private static final String BC = "\u001B[96m";
    private static final int W = 40;
    
    // Managers
    private ChatManager chatManager;
    private MentionManager mentionManager;
    private MessageManager messageManager;
    private MuteManager muteManager;
    private HoverManager hoverManager;
    private NameTagManager nameTagManager;
    private TabListManager tabListManager;
    private WhitelistGUI whitelistGUI;
    private WarnCommand warnCommand;
    private PingSpoofManager pingSpoofManager;
    private BossBarManager bossBarManager;
    private BelowNameManager belowNameManager;
    private AnimationManager animationManager;
    private RestartManager restartManager;
    private GlowEventManager glowEventManager;

    // Dependencies
    private Economy economy;
    private FileConfiguration messages;
    private FileConfiguration hoverConfig;
    private FileConfiguration tabListConfig;
    private FileConfiguration bossbarConfig;
    private FileConfiguration glowMsgConfig;
    private MiniMessage miniMessage;
    private LegacyComponentSerializer legacySerializer;

    @Override
    public void onEnable() {
        instance = this;
        final long startTime = System.currentTimeMillis();
        miniMessage = MiniMessage.miniMessage();
        legacySerializer = LegacyComponentSerializer.legacyAmpersand();

        try {
            saveDefaultConfig();
            loadMessages();
            loadHoverConfig();
            loadTabListConfig();
            loadBossbarConfig();

            initializeManagers();

            printStartupBanner();

            top();
            empty();
            line(YE + BO + ">> System Startup <<");
            empty();

            step("Vault System...");
            if (!setupEconomy()) {
                line(GY + "  - Economy disabled");
            } else {
                line(GR + "  - Economy enabled");
            }

            step("Commands...");
            registerCommands();
            done("Commands ready");

            step("Listeners...");
            registerListeners();
            done("Listeners ready");

            step("Tasks...");
            tabListManager.startHeaderFooterTask();
            done("Tasks active");

            step("Plugin Bridge...");
            checkLavaRiseBridge();
            checkGlowBridge();
            done("Bridge check scheduled");

            empty();
            line(GR + BO + "✓ DG_CHAT IS ONLINE!");
            line(GY + "Time: " + WH + (System.currentTimeMillis() - startTime) + "ms");
            empty();
            bot();

        } catch (Exception ex) {
            printFail(ex);
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        printShutdownBanner();

        top();
        empty();
        line(YE + BO + ">> Saving Data <<");
        empty();

        if (tabListManager != null) {
            tabListManager.stopHeaderFooterTask();
            done("Tasks stopped");
        }
        if (animationManager != null) {
            animationManager.unload();
            done("Data saved");
        }

        empty();
        line(RE + BO + "✖ DG_CHAT IS OFFLINE!");
        line(GY + "Author: " + BO + BC + "DANGERxDEV");
        empty();
        bot();
    }

    private void initializeManagers() {
        hoverManager = new HoverManager(this);
        nameTagManager = new NameTagManager(this);
        animationManager = new AnimationManager(this);
        tabListManager = new TabListManager(this);
        pingSpoofManager = new PingSpoofManager(this);
        bossBarManager = new BossBarManager(this);
        belowNameManager = new BelowNameManager(this);
        chatManager = new ChatManager(this);
        mentionManager = new MentionManager(this);
        messageManager = new MessageManager(this);
        muteManager = new MuteManager(this);
        whitelistGUI = new WhitelistGUI(this);
        restartManager = new RestartManager(this);
        glowEventManager = new GlowEventManager(this);
    }

    private void registerListeners() {
        getServer().getPluginManager().registerEvents(new ChatListener(this), this);
        getServer().getPluginManager().registerEvents(new JoinLeaveListener(this), this);
        getServer().getPluginManager().registerEvents(new DeathListener(this), this);
        getServer().getPluginManager().registerEvents(new ProtectionListener(this), this);
        getServer().getPluginManager().registerEvents(new CommandListener(this), this);
        getServer().getPluginManager().registerEvents(new GUIListener(this), this);
        getServer().getPluginManager().registerEvents(new GlowEventListener(this), this);
    }

    private void registerCommands() {
        Objects.requireNonNull(getCommand("msg")).setExecutor(new MessageCommand(this));
        Objects.requireNonNull(getCommand("r")).setExecutor(new ReplyCommand(this));
        Objects.requireNonNull(getCommand("announce")).setExecutor(new AnnounceCommand(this));
        Objects.requireNonNull(getCommand("msgtoggle")).setExecutor(new MsgToggleCommand(this));
        Objects.requireNonNull(getCommand("mute")).setExecutor(new MuteCommand(this));
        Objects.requireNonNull(getCommand("unmute")).setExecutor(new UnmuteCommand(this));
        Objects.requireNonNull(getCommand("chat")).setExecutor(new ChatCommand(this));
        Objects.requireNonNull(getCommand("dg")).setExecutor(new DGCommand(this));
        warnCommand = new WarnCommand(this);
        Objects.requireNonNull(getCommand("warn")).setExecutor(warnCommand);
        Objects.requireNonNull(getCommand("warn")).setTabCompleter(warnCommand);
        Objects.requireNonNull(getCommand("unwarn")).setExecutor(warnCommand);
        Objects.requireNonNull(getCommand("unwarn")).setTabCompleter(warnCommand);
        Objects.requireNonNull(getCommand("glowstart")).setExecutor(new GlowStartCommand(this, false));
        Objects.requireNonNull(getCommand("glowstop")).setExecutor(new GlowStartCommand(this, true));
    }

    public void loadMessages() {
        File msgFile = new File(getDataFolder(), "messages.yml");
        if (!msgFile.exists()) saveResource("messages.yml", false);
        messages = YamlConfiguration.loadConfiguration(msgFile);
    }

    public void loadHoverConfig() {
        File hoverFile = new File(getDataFolder(), "hover.yml");
        if (!hoverFile.exists()) saveResource("hover.yml", false);
        hoverConfig = YamlConfiguration.loadConfiguration(hoverFile);
    }

    public void loadTabListConfig() {
        File tabFile = new File(getDataFolder(), "tablist.yml");
        if (!tabFile.exists()) saveResource("tablist.yml", false);
        tabListConfig = YamlConfiguration.loadConfiguration(tabFile);
    }

    public void loadBossbarConfig() {
        File bossbarFile = new File(getDataFolder(), "bossbar.yml");
        if (!bossbarFile.exists()) saveResource("bossbar.yml", false);
        bossbarConfig = YamlConfiguration.loadConfiguration(bossbarFile);
    }

    public void loadGlowMessages() {
        File f = new File(getDataFolder(), "messages_glow.yml");
        if (!f.exists()) saveResource("messages_glow.yml", false);
        glowMsgConfig = YamlConfiguration.loadConfiguration(f);
    }

    public String getGlowMsg(String key, String def) {
        if (glowMsgConfig == null) loadGlowMessages();
        return glowMsgConfig.getString(key, def);
    }

    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) return false;
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) return false;
        economy = rsp.getProvider();
        return economy != null;
    }

    public void reloadPlugin() {
        // Reload all raw files from disk
        reloadConfig();
        loadMessages();
        loadHoverConfig();
        loadTabListConfig();
        loadBossbarConfig();

        // Push reloaded data into managers
        if (chatManager != null) chatManager.reload();
        if (mentionManager != null) mentionManager.reload();
        if (messageManager != null) messageManager.reload();
        if (muteManager != null) muteManager.reload();
        if (hoverManager != null) hoverManager.reload();
        if (nameTagManager != null) nameTagManager.reload();
        if (tabListManager != null) tabListManager.reload();
        if (pingSpoofManager != null) pingSpoofManager.reload();
        if (bossBarManager != null) bossBarManager.reload();
        if (belowNameManager != null) belowNameManager.reload();
        if (animationManager != null) animationManager.reload();
        if (glowEventManager != null) glowEventManager.loadMessages();

        getLogger().info("§a✔ DG_Chat reloaded!");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (sender instanceof Player && args.length > 0) {
            String lastArg = args[args.length - 1];
            if (lastArg.startsWith("@")) {
                List<String> suggestions = new ArrayList<>();
                String search = lastArg.substring(1).toLowerCase();
                if (sender.hasPermission("dgchat.mention.everyone") && "everyone".startsWith(search)) suggestions.add("@everyone");
                for (Player p : Bukkit.getOnlinePlayers()) {
                    if (p.getName().toLowerCase().startsWith(search)) suggestions.add("@" + p.getName());
                }
                return suggestions;
            }
        }
        return null;
    }

    public Component parseMessage(String message) {
        if (message == null || message.isEmpty()) return Component.empty();
        return miniMessage.deserialize(convertLegacy(message));
    }

    private String convertLegacy(String message) {
        return message
            .replace("&0", "<black>").replace("&1", "<dark_blue>").replace("&2", "<dark_green>")
            .replace("&3", "<dark_aqua>").replace("&4", "<dark_red>").replace("&5", "<dark_purple>")
            .replace("&6", "<gold>").replace("&7", "<gray>").replace("&8", "<dark_gray>")
            .replace("&9", "<blue>").replace("&a", "<green>").replace("&b", "<aqua>")
            .replace("&c", "<red>").replace("&d", "<light_purple>").replace("&e", "<yellow>")
            .replace("&f", "<white>").replace("&k", "<obfuscated>").replace("&l", "<bold>")
            .replace("&m", "<strikethrough>").replace("&n", "<underlined>")
            .replace("&o", "<italic>").replace("&r", "<reset>");
    }

    public String getPlaceholder(Player player, String placeholder) {
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            return me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, placeholder);
        }
        return placeholder;
    }

    private void checkGlowBridge() {
        Bukkit.getScheduler().runTaskLater(this, () -> {
            org.bukkit.plugin.Plugin glowPlugin = Bukkit.getPluginManager().getPlugin("DG_GLOW");
            if (glowPlugin != null && glowPlugin.isEnabled()) {
                line(GR + "  + DG_GLOW " + GY + "bridge " + GR + "ACTIVE");
            } else {
                line(GY + "  - DG_GLOW " + GY + "not present (glow events disabled)");
            }
        }, 1L);
    }

    private void checkLavaRiseBridge() {
        // DG_LavaRise loads AFTER DG_Chat (softdepend), so check on next tick
        Bukkit.getScheduler().runTaskLater(this, () -> {
            org.bukkit.plugin.Plugin lavaRise = Bukkit.getPluginManager().getPlugin("DG_LavaRise");
            if (lavaRise != null && lavaRise.isEnabled()) {
                line(GR + "  + DG_LavaRise " + GY + "bridge " + GR + "ACTIVE");
                log(GR + "[DG_Chat] " + WH + "Scoreboard bridge established with " + BC + BO + "DG_LavaRise" + R
                        + WH + " — shared scoreboard active.");
            } else {
                line(GY + "  - DG_LavaRise " + GY + "not present");
            }
        }, 1L);
    }

    // Banner Methods
    private void printStartupBanner() {
        log("");
        top();
        ascii();
        mid();
        empty();
        line(YE + BO + "Premium Chat Management");
        empty();
        info("Ver",  "v" + getDescription().getVersion());
        info("Dev",   "DANGERxDEV");
        empty();
        bot();
        log("");
    }

    private void printShutdownBanner() {
        log("");
        top();
        ascii();
        mid();
        empty();
        line(RE + BO + "System Powering Down");
        empty();
        bot();
        log("");
    }

    private void printFail(Exception ex) {
        top();
        empty();
        line(BO + BR + "✖ LOAD FAILED!");
        empty();
        line(YE + "Error: " + WH + trunc(ex.getMessage(), 25));
        empty();
        bot();
        log("");
    }

    private void ascii() {
        // intentional rewrite marker
        String[] dg = {
            BR+"██████╗  ██████╗  "+R,
            BR+"██╔══██╗██╔════╝ "+R,
            BR+"██║  ██║██║  ███╗"+R,
            BR+"██║  ██║██║   ██║"+R,
            BR+"██████╔╝╚██████╔╝"+R,
            BR+"╚═════╝  ╚═════╝ "+R,
        };
        String[] chat = {
            BR+"███████╗██╗  ██╗ █████╗ ████████╗"+R,
            BR+"██╔════╝██║  ██║██╔══██╗╚══██╔══╝"+R,
            BR+"██║     ███████║███████║   ██║    "+R,
            BR+"██║     ██╔══██║██╔══██║   ██║    "+R,
            BR+"███████╗██║  ██║██║  ██║   ██║    "+R,
            BR+"╚══════╝╚═╝  ╚═╝╚═╝  ╚═╝   ╚═╝   "+R,
        };
        empty();
        for (String row : dg)   ascii(row);
        empty();
        for (String row : chat) ascii(row);
        empty();
    }

    private void ascii(String content) {
        String plain = strip(content);
        int pad = W - plain.length();
        int leftPad = Math.max(pad / 2, 0);
        int rightPad = Math.max(pad - leftPad, 0);
        log("    " + BR + "║" + R + " ".repeat(leftPad) + content + R + " ".repeat(rightPad) + BR + "║" + R);
    }

    private void step(String m) { line(YE + " .. " + GY + m); }
    private void done(String m) { line(GR + " OK " + WH + m); }

    private void line(String content) {
        String plain = strip(content);
        int pad = W - plain.length();
        if (pad < 0) {
            log(content);
            return;
        }
        int leftPad = pad / 2;
        int rightPad = pad - leftPad;
        log(BR + "    ║" + R + " ".repeat(leftPad) + content + R + " ".repeat(rightPad) + BR + "║" + R);
    }

    private void info(String key, String val) {
        String k = (key + ":     ").substring(0, 5);
        line(GY + k + WH + "> " + BO + BC + val);
    }

    private static String strip(String s) {
        return s.replaceAll("\u001B\\[[;\\d]*m", "");
    }

    private void top()   { log(BR + "    ╔" + "═".repeat(W) + "╗" + R); }
    private void bot()   { log(BR + "    ╚" + "═".repeat(W) + "╝" + R); }
    private void mid()   { log(BR + "    ╠" + "═".repeat(W) + "╣" + R); }
    private void empty() { log(BR + "    ║" + " ".repeat(W) + "║" + R); }
    private void log(String m) { Bukkit.getConsoleSender().sendMessage(m); }
    private String trunc(String s, int x) {
        if (s == null) return "Unknown error";
        return s.length() <= x ? s : s.substring(0, x - 3) + "...";
    }

    // Getters
    public static DGChat getInstance() { return instance; }
    public static String getProtectedPlayer() { return PROTECTED_PLAYER; }
    public ChatManager getChatManager() { return chatManager; }
    public MentionManager getMentionManager() { return mentionManager; }
    public MessageManager getMessageManager() { return messageManager; }
    public MuteManager getMuteManager() { return muteManager; }
    public HoverManager getHoverManager() { return hoverManager; }
    public NameTagManager getNameTagManager() { return nameTagManager; }
    public TabListManager getTabListManager() { return tabListManager; }
    public WhitelistGUI getWhitelistGUI() { return whitelistGUI; }
    public PingSpoofManager getPingSpoofManager() { return pingSpoofManager; }
    public WarnCommand getWarnCommand() { return warnCommand; }
    public Economy getEconomy() { return economy; }
    public FileConfiguration getMessages() { return messages; }
    public FileConfiguration getHoverConfig() { return hoverConfig; }
    public FileConfiguration getTabListConfig() { return tabListConfig; }
    public FileConfiguration getBossbarConfig() { return bossbarConfig; }
    public BossBarManager getBossBarManager() { return bossBarManager; }
    public BelowNameManager getBelowNameManager() { return belowNameManager; }
    public AnimationManager getAnimationManager() { return animationManager; }
    public RestartManager getRestartManager() { return restartManager; }
    public GlowEventManager getGlowEventManager() { return glowEventManager; }
    public MiniMessage getMiniMessage() { return miniMessage; }
}
