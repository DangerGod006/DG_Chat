package com.dangergod.dgchat.glow;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicReference;

public class GlowSlotAnimation extends BukkitRunnable {

    private static final Material[] BLOCKS = {
            Material.DIAMOND_BLOCK, Material.BLUE_ICE, Material.LAPIS_BLOCK,
            Material.PRISMARINE_BRICKS, Material.LIGHT_BLUE_CONCRETE, Material.PACKED_ICE
    };
    private static final Material[] ICONS = {
            Material.DIAMOND, Material.EMERALD, Material.GOLD_INGOT,
            Material.NETHER_STAR, Material.BLAZE_ROD
    };

    // Tick milestones
    private static final int LOCK_1  = 120;
    private static final int LOCK_2  = 200;
    private static final int LOCK_3  = 260;
    private static final int TRIGGER = 300;

    private final JavaPlugin plugin;
    private final Player player;
    private final boolean isWinner;
    private final Runnable onFinish; // called only for winner players at TRIGGER

    // Display entities
    private final List<BlockDisplay> blocks = new ArrayList<>(3);
    private TextDisplay statusText;
    private TextDisplay nameTag;
    private ItemDisplay shuffleItem;

    // Async position brain
    private record AnimState(
            org.bukkit.Location left, org.bukkit.Location center, org.bukkit.Location right,
            org.bukkit.Location textLoc, org.bukkit.Location itemLoc,
            org.bukkit.Location nameTagLoc, float itemYaw) {}

    private final AtomicReference<AnimState> mathRef = new AtomicReference<>();
    private final org.bukkit.Location tempLoc;
    private BukkitTask brainTask;
    private int ticks = 0;
    private int lockedSlots = 0;

    public GlowSlotAnimation(JavaPlugin plugin, Player player, boolean isWinner, Runnable onFinish) {
        this.plugin = plugin;
        this.player = player;
        this.isWinner = isWinner;
        this.onFinish = onFinish;
        this.tempLoc = player.getLocation().clone();
        spawnEntities();
        startBrain();
    }

    private void spawnEntities() {
        org.bukkit.Location loc = player.getLocation();
        for (int i = 0; i < 3; i++) {
            BlockDisplay bd = loc.getWorld().spawn(loc, BlockDisplay.class, d -> {
                d.setGravity(false);
                d.setTeleportDuration(3);
                d.setBlock(Bukkit.createBlockData(BLOCKS[0]));
                d.setTransformation(new Transformation(
                        new Vector3f(-0.3f, -0.3f, -0.3f), new AxisAngle4f(),
                        new Vector3f(0.6f), new AxisAngle4f()));
            });
            blocks.add(bd);
        }
        statusText = loc.getWorld().spawn(loc, TextDisplay.class, t -> {
            t.text(net.kyori.adventure.text.Component.text("..."));
            t.setBillboard(Display.Billboard.CENTER);
            t.setGravity(false);
            t.setTeleportDuration(3);
            t.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            t.setShadowed(true);
        });
        nameTag = loc.getWorld().spawn(loc, TextDisplay.class, t -> {
            t.text(net.kyori.adventure.text.Component.text("???"));
            t.setBillboard(Display.Billboard.CENTER);
            t.setGravity(false);
            t.setTeleportDuration(2);
            t.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            t.setShadowed(true);
        });
        shuffleItem = loc.getWorld().spawn(loc, ItemDisplay.class, d -> {
            d.setItemStack(new ItemStack(ICONS[0]));
            d.setBillboard(Display.Billboard.FIXED);
            d.setGravity(false);
            d.setTeleportDuration(3);
            d.setTransformation(new Transformation(
                    new Vector3f(), new AxisAngle4f(), new Vector3f(0.3f), new AxisAngle4f()));
        });
    }

    private void startBrain() {
        brainTask = new BukkitRunnable() {
            private final Vector dir = new Vector();
            private final Vector left = new Vector();
            private final org.bukkit.Location calc = tempLoc.clone();

            @Override
            public void run() {
                if (!player.isOnline()) { cancel(); return; }
                synchronized (tempLoc) {
                    calc.setWorld(tempLoc.getWorld());
                    calc.setX(tempLoc.getX()); calc.setY(tempLoc.getY()); calc.setZ(tempLoc.getZ());
                    calc.setYaw(tempLoc.getYaw()); calc.setPitch(tempLoc.getPitch());
                }
                org.bukkit.Location center = calc.clone().add(0, 2.6, 0);
                dir.setX(Math.cos(Math.toRadians(calc.getYaw() + 90)));
                dir.setZ(Math.sin(Math.toRadians(calc.getYaw() + 90)));
                dir.setY(0).normalize();
                left.setX(dir.getZ()).setY(0).setZ(-dir.getX());
                float itemYaw = (ticks * 10) % 360;
                mathRef.set(new AnimState(
                        center.clone().add(left.getX() * 0.8, 0, left.getZ() * 0.8),
                        center.clone(),
                        center.clone().subtract(left.getX() * 0.8, 0, left.getZ() * 0.8),
                        center.clone().add(0, 0.7, 0),
                        center.clone().add(0, 1.1, 0),
                        calc.clone().add(0, 2.4, 0),
                        itemYaw
                ));
            }
        }.runTaskTimerAsynchronously(plugin, 0L, 1L);
    }

    @Override
    public void run() {
        if (!player.isOnline()) { forceEnd(); return; }
        synchronized (tempLoc) { player.getLocation(tempLoc); }

        AnimState s = mathRef.get();
        if (s != null) {
            blocks.get(0).teleport(s.left());
            blocks.get(1).teleport(s.center());
            blocks.get(2).teleport(s.right());
            if (statusText != null && statusText.isValid()) statusText.teleport(s.textLoc());
            if (nameTag   != null && nameTag.isValid())     nameTag.teleport(s.nameTagLoc());
            if (shuffleItem != null && shuffleItem.isValid()) {
                s.itemLoc().setYaw(s.itemYaw());
                shuffleItem.teleport(s.itemLoc());
            }
        }

        // Spin blocks while slots not locked
        if (lockedSlots < 3 && ticks % 2 == 0) spinBlocks();

        // Lock slots at milestones
        if (ticks == LOCK_1) lockSlot(0);
        if (ticks == LOCK_2) lockSlot(1);
        if (ticks == LOCK_3) finishSpin();
        if (ticks == TRIGGER) {
            if (isWinner && onFinish != null) onFinish.run();
            forceEnd();
        }

        ticks++;
    }

    private void spinBlocks() {
        for (int i = lockedSlots; i < 3; i++) {
            blocks.get(i).setBlock(Bukkit.createBlockData(BLOCKS[(ticks + i) % BLOCKS.length]));
        }
        if (shuffleItem != null && ticks % 5 == 0) {
            shuffleItem.setItemStack(new ItemStack(ICONS[ThreadLocalRandom.current().nextInt(ICONS.length)]));
        }
        if (ticks % 4 == 0) {
            List<? extends Player> online = new ArrayList<>(Bukkit.getOnlinePlayers());
            if (!online.isEmpty()) {
                String rolled = online.get(ThreadLocalRandom.current().nextInt(online.size())).getName();
                if (nameTag   != null) nameTag.text(net.kyori.adventure.text.Component.text(rolled));
                if (statusText != null) statusText.text(net.kyori.adventure.text.Component.text(rolled));
            }
        }
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.5f, 2.0f);
    }

    private void lockSlot(int index) {
        lockedSlots = index + 1;
        blocks.get(index).setBlock(Bukkit.createBlockData(isWinner ? BLOCKS[0] : Material.RED_STAINED_GLASS));
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 2.0f);
    }

    private void finishSpin() {
        if (isWinner) {
            lockedSlots = 4;
            for (BlockDisplay bd : blocks) bd.setBlock(Bukkit.createBlockData(BLOCKS[0]));
            if (shuffleItem != null) shuffleItem.setItemStack(new ItemStack(ICONS[0]));
            if (statusText != null) statusText.text(
                    net.kyori.adventure.text.Component.text("★ " + player.getName() + " ★"));
            if (nameTag != null) nameTag.text(
                    net.kyori.adventure.text.Component.text("➤ " + player.getName() + " ➤"));
            player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
        } else {
            if (statusText != null) statusText.text(
                    net.kyori.adventure.text.Component.text("Better luck next time!"));
            if (nameTag != null) nameTag.text(
                    net.kyori.adventure.text.Component.text(player.getName()));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
        }
    }

    public void forceEnd() {
        if (brainTask != null && !brainTask.isCancelled()) brainTask.cancel();
        blocks.forEach(bd -> { if (bd != null && bd.isValid()) bd.remove(); });
        blocks.clear();
        if (statusText  != null && statusText.isValid())  statusText.remove();
        if (nameTag     != null && nameTag.isValid())     nameTag.remove();
        if (shuffleItem != null && shuffleItem.isValid()) shuffleItem.remove();
        try { cancel(); } catch (Exception ignored) {}
    }
}
