package com.dangergod.dgchat.managers;

import com.dangergod.dgchat.DGChat;
import com.destroystokyo.paper.profile.PlayerProfile;
import net.kyori.adventure.text.Component;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.model.user.User;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class WhitelistGUI {

    private final DGChat plugin;
    private static final int PAGE_SIZE = 36;
    private static final int INV_SIZE  = 54;

    public enum SortMode {
        NAME_ASC  ("A → Z",        "Alphabetical ascending"),
        NAME_DESC ("Z → A",        "Alphabetical descending"),
        ONLINE    ("Online First",  "Online players at top"),
        RECENT    ("Recent",        "Last seen on server"),
        PRIORITY  ("Rank Priority", "Highest rank first");

        final String display, description;
        SortMode(String d, String desc) { display = d; description = desc; }
        public String getDisplay() { return display; }
        public String getDescription() { return description; }
        public SortMode next() { return values()[(ordinal() + 1) % values().length]; }
    }

    private final Map<UUID, SortMode> playerSortMode = new ConcurrentHashMap<>();

    public WhitelistGUI(DGChat plugin) { this.plugin = plugin; }

    // ═══════════════════════════════════════════════════════════
    // OPEN
    // ═══════════════════════════════════════════════════════════

    public void open(Player viewer, int page) {
        SortMode mode = playerSortMode.getOrDefault(viewer.getUniqueId(), SortMode.NAME_ASC);
        List<OfflinePlayer> whitelisted = new ArrayList<>(Bukkit.getWhitelistedPlayers());
        sortPlayers(whitelisted, mode);

        int totalPages = Math.max(1, (int) Math.ceil(whitelisted.size() / (double) PAGE_SIZE));
        page = Math.max(0, Math.min(page, totalPages - 1));

        final int fp = page, tp = totalPages;
        final List<OfflinePlayer> list = whitelisted;

        // Async: resolve offline skins, then build GUI on main thread
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            int start = fp * PAGE_SIZE;
            int end   = Math.min(start + PAGE_SIZE, list.size());
            for (int i = start; i < end; i++) {
                OfflinePlayer op = list.get(i);
                if (!op.isOnline()) {
                    // Paper API: populate skin from Mojang for offline players
                    try {
                        PlayerProfile profile = Bukkit.createProfile(op.getUniqueId(), op.getName());
                        profile.complete(false); // fetch from Mojang (non-signed)
                    } catch (Exception ignored) {}
                }
            }
            Bukkit.getScheduler().runTask(plugin, () -> buildAndOpen(viewer, list, fp, tp, mode));
        });
    }

    // ═══════════════════════════════════════════════════════════
    // BUILD
    // ═══════════════════════════════════════════════════════════

    private void buildAndOpen(Player viewer, List<OfflinePlayer> list, int page, int totalPages, SortMode mode) {
        Component title = plugin.parseMessage(
                "<italic:false><gradient:#667EEA:#764BA2><bold>ᴡʜɪᴛᴇʟɪꜱᴛ ᴍᴀɴᴀɢᴇʀ</bold></gradient>"
                + " <dark_gray>» <gray>" + (page + 1) + "/" + totalPages + "</gray></italic:false>"
        );
        Inventory inv = Bukkit.createInventory(null, INV_SIZE, title);

        // Border rows
        ItemStack grayPane  = pane(Material.GRAY_STAINED_GLASS_PANE);
        ItemStack blackPane = pane(Material.BLACK_STAINED_GLASS_PANE);
        for (int i = 36; i < 45; i++) inv.setItem(i, grayPane);
        for (int i = 45; i < 54; i++) inv.setItem(i, blackPane);

        // Player heads
        int start = page * PAGE_SIZE;
        int end   = Math.min(start + PAGE_SIZE, list.size());
        for (int i = start; i < end; i++) {
            inv.setItem(i - start, makePlayerHead(list.get(i)));
        }

        // Navigation
        inv.setItem(45, makeNavBtn(Material.SPECTRAL_ARROW,
                "<gradient:#F7971E:#FFD200><bold>« ᴘʀᴇᴠ</bold></gradient>",
                page > 0
                        ? "<gray>ɢᴏ ᴛᴏ ᴘᴀɢᴇ <yellow>" + page + "</yellow></gray>"
                        : "<red>ꜰɪʀꜱᴛ ᴘᴀɢᴇ ᴀʟʀᴇᴀᴅʏ</red>",
                page > 0));

        inv.setItem(48, makeInfoItem(list.size(), page, totalPages));
        inv.setItem(49, makeActionBtn(Material.LIME_DYE,
                "<gradient:#11998E:#38EF7D><bold>↺ ʀᴇꜰʀᴇꜱʜ</bold></gradient>",
                "<gray>ᴄʟɪᴄᴋ ᴛᴏ ʀᴇꜰʀᴇꜱʜ ᴛʜᴇ ʟɪꜱᴛ</gray>"));
        inv.setItem(50, makeSortItem(mode));

        inv.setItem(53, makeNavBtn(Material.SPECTRAL_ARROW,
                "<gradient:#F7971E:#FFD200><bold>ɴᴇхᴛ »</bold></gradient>",
                page < totalPages - 1
                        ? "<gray>ɢᴏ ᴛᴏ ᴘᴀɢᴇ <yellow>" + (page + 2) + "</yellow></gray>"
                        : "<red>ʟᴀꜱᴛ ᴘᴀɢᴇ ᴀʟʀᴇᴀᴅʏ</red>",
                page < totalPages - 1));

        viewer.openInventory(inv);
        viewer.playSound(viewer.getLocation(), Sound.BLOCK_CHEST_OPEN, 0.5f, 1.2f);
    }

    // ═══════════════════════════════════════════════════════════
    // PLAYER HEAD ITEM
    // ═══════════════════════════════════════════════════════════

    private ItemStack makePlayerHead(OfflinePlayer op) {
        ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta  = (SkullMeta) skull.getItemMeta();

        if (op.isOnline()) {
            meta.setOwningPlayer(op);
        } else {
            try {
                PlayerProfile profile = Bukkit.createProfile(op.getUniqueId(), op.getName());
                profile.complete(false);
                meta.setPlayerProfile(profile);
            } catch (Exception e) {
                meta.setOwningPlayer(op);
            }
        }

        String name     = op.getName() != null ? op.getName() : "ᴜɴᴋɴᴏᴡɴ";
        boolean online  = op.isOnline();
        String group    = getRank(op);
        String lastSeen = online ? "ᴄᴜʀʀᴇɴᴛʟʏ ᴏɴʟɪɴᴇ" : formatLastSeen(op.getLastPlayed());
        String statusLine = online
                ? "<gradient:#11998E:#38EF7D>● ᴏɴʟɪɴᴇ</gradient>"
                : "<gradient:#ED213A:#93291E>● ᴏꜰꜰʟɪɴᴇ</gradient>";

        meta.displayName(plugin.parseMessage(
                "<italic:false><gradient:#667EEA:#764BA2><bold>" + name + "</bold></gradient></italic:false>"
        ));

        List<Component> lore = new ArrayList<>();
        lore.add(plugin.parseMessage("<italic:false><dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</italic:false>"));
        lore.add(plugin.parseMessage("<italic:false> <gray>ꜱᴛᴀᴛᴜꜱ   </gray>" + statusLine + "</italic:false>"));
        lore.add(plugin.parseMessage("<italic:false> <gray>ʀᴀɴᴋ     </gray><gradient:#FFD700:#FFA500>" + group + "</gradient></italic:false>"));
        lore.add(plugin.parseMessage("<italic:false> <gray>ʟᴀꜱᴛ ꜱᴇᴇɴ </gray><yellow>" + lastSeen + "</yellow></italic:false>"));
        lore.add(plugin.parseMessage("<italic:false><dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</italic:false>"));
        lore.add(plugin.parseMessage("<italic:false> <gradient:#11998E:#38EF7D>✔ ᴡʜɪᴛᴇʟɪꜱᴛᴇᴅ</gradient></italic:false>"));
        lore.add(Component.empty());
        lore.add(plugin.parseMessage("<italic:false> <gradient:#ED213A:#93291E>⇧ ꜱʜɪꜰᴛ-ᴄʟɪᴄᴋ</gradient> <gray>ᴛᴏ ʀᴇᴍᴏᴠᴇ</gray></italic:false>"));
        lore.add(plugin.parseMessage("<italic:false><dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</italic:false>"));

        meta.lore(lore);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        skull.setItemMeta(meta);
        return skull;
    }

    // ═══════════════════════════════════════════════════════════
    // UI ITEMS
    // ═══════════════════════════════════════════════════════════

    private ItemStack makeInfoItem(int total, int page, int totalPages) {
        ItemStack item = new ItemStack(Material.BOOK);
        ItemMeta meta  = item.getItemMeta();
        meta.displayName(plugin.parseMessage(
                "<italic:false><gradient:#F7971E:#FFD200><bold>ᴡʜɪᴛᴇʟɪꜱᴛ ɪɴꜰᴏ</bold></gradient></italic:false>"));
        List<Component> lore = new ArrayList<>();
        lore.add(plugin.parseMessage("<italic:false><dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</italic:false>"));
        lore.add(plugin.parseMessage("<italic:false> <gray>ᴛᴏᴛᴀʟ ᴘʟᴀʏᴇʀꜱ </gray><yellow>" + total + "</yellow></italic:false>"));
        lore.add(plugin.parseMessage("<italic:false> <gray>ᴄᴜʀʀᴇɴᴛ ᴘᴀɢᴇ  </gray><yellow>" + (page + 1) + " / " + totalPages + "</yellow></italic:false>"));
        lore.add(plugin.parseMessage("<italic:false> <gray>ᴏɴʟɪɴᴇ ɴᴏᴡ    </gray><green>" + Bukkit.getOnlinePlayers().size() + "</green></italic:false>"));
        lore.add(plugin.parseMessage("<italic:false><dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</italic:false>"));
        meta.lore(lore);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack makeSortItem(SortMode mode) {
        ItemStack item = new ItemStack(Material.HOPPER);
        ItemMeta meta  = item.getItemMeta();
        meta.displayName(plugin.parseMessage(
                "<italic:false><gradient:#00BFFF:#1E90FF><bold>ꜱᴏʀᴛɪɴɢ ᴍᴏᴅᴇ</bold></gradient></italic:false>"));
        List<Component> lore = new ArrayList<>();
        lore.add(plugin.parseMessage("<italic:false><dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</italic:false>"));
        lore.add(plugin.parseMessage("<italic:false> <gray>ᴄᴜʀʀᴇɴᴛ  </gray><yellow>" + mode.display + "</yellow></italic:false>"));
        lore.add(plugin.parseMessage("<italic:false> <gray>ᴀʙᴏᴜᴛ    </gray><white>" + mode.description + "</white></italic:false>"));
        lore.add(plugin.parseMessage("<italic:false><dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</italic:false>"));
        lore.add(plugin.parseMessage("<italic:false> <aqua>ᴄʟɪᴄᴋ ᴛᴏ ᴄʏᴄʟᴇ ᴍᴏᴅᴇꜱ</aqua></italic:false>"));
        lore.add(plugin.parseMessage("<italic:false><dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</italic:false>"));
        meta.lore(lore);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack makeNavBtn(Material mat, String name, String loreLine, boolean active) {
        ItemStack item = new ItemStack(active ? mat : Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta  = item.getItemMeta();
        meta.displayName(plugin.parseMessage("<italic:false>" + name + "</italic:false>"));
        List<Component> lore = new ArrayList<>();
        lore.add(plugin.parseMessage("<italic:false><dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</italic:false>"));
        lore.add(plugin.parseMessage("<italic:false>" + loreLine + "</italic:false>"));
        lore.add(plugin.parseMessage("<italic:false><dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</italic:false>"));
        meta.lore(lore);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack makeActionBtn(Material mat, String name, String loreLine) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta  = item.getItemMeta();
        meta.displayName(plugin.parseMessage("<italic:false>" + name + "</italic:false>"));
        List<Component> lore = new ArrayList<>();
        lore.add(plugin.parseMessage("<italic:false><dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</italic:false>"));
        lore.add(plugin.parseMessage("<italic:false>" + loreLine + "</italic:false>"));
        lore.add(plugin.parseMessage("<italic:false><dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</italic:false>"));
        meta.lore(lore);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack pane(Material mat) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta  = item.getItemMeta();
        meta.displayName(Component.empty());
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        item.setItemMeta(meta);
        return item;
    }

    // ═══════════════════════════════════════════════════════════
    // SORTING
    // ═══════════════════════════════════════════════════════════

    private void sortPlayers(List<OfflinePlayer> players, SortMode mode) {
        players.sort((a, b) -> {
            String na = a.getName() != null ? a.getName() : "";
            String nb = b.getName() != null ? b.getName() : "";
            switch (mode) {
                case NAME_ASC:  return na.compareToIgnoreCase(nb);
                case NAME_DESC: return nb.compareToIgnoreCase(na);
                case RECENT:    return Long.compare(b.getLastPlayed(), a.getLastPlayed());
                case ONLINE:
                    if (a.isOnline() != b.isOnline()) return a.isOnline() ? -1 : 1;
                    return na.compareToIgnoreCase(nb);
                case PRIORITY:
                    int wa = getWeight(a), wb = getWeight(b);
                    if (wa != wb) return Integer.compare(wb, wa);
                    return na.compareToIgnoreCase(nb);
                default: return 0;
            }
        });
    }

    // ═══════════════════════════════════════════════════════════
    // HELPERS
    // ═══════════════════════════════════════════════════════════

    private String getRank(OfflinePlayer op) {
        try {
            RegisteredServiceProvider<LuckPerms> p = Bukkit.getServicesManager().getRegistration(LuckPerms.class);
            if (p == null) return "Default";
            User user = p.getProvider().getUserManager().getUser(op.getUniqueId());
            if (user == null) return "Default";
            String g = user.getPrimaryGroup();
            return g != null && !g.isEmpty()
                    ? Character.toUpperCase(g.charAt(0)) + g.substring(1)
                    : "Default";
        } catch (Exception e) { return "Default"; }
    }

    private int getWeight(OfflinePlayer op) {
        try {
            RegisteredServiceProvider<LuckPerms> p = Bukkit.getServicesManager().getRegistration(LuckPerms.class);
            if (p == null) return 0;
            User user = p.getProvider().getUserManager().getUser(op.getUniqueId());
            if (user == null) return 0;
            return user.getPrimaryGroup().equalsIgnoreCase("default") ? 0 : 100;
        } catch (Exception e) { return 0; }
    }

    private String formatLastSeen(long millis) {
        if (millis <= 0) return "Never";
        return new SimpleDateFormat("dd MMM yyyy").format(new Date(millis));
    }

    public void cycleSortMode(Player player) {
        SortMode cur = playerSortMode.getOrDefault(player.getUniqueId(), SortMode.NAME_ASC);
        playerSortMode.put(player.getUniqueId(), cur.next());
    }

    public static int getPageFromTitle(String title) {
        try {
            // Title format: "ᴡʜɪᴛᴇʟɪꜱᴛ ᴍᴀɴᴀɢᴇʀ » X/Y"
            int slash = title.lastIndexOf('/');
            if (slash == -1) return 0;
            // number before slash
            int numStart = slash - 1;
            while (numStart > 0 && Character.isDigit(title.charAt(numStart - 1))) numStart--;
            return Integer.parseInt(title.substring(numStart, slash).trim()) - 1;
        } catch (Exception e) { return 0; }
    }
}
