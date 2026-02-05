package me.prism3.logger.events;

import me.prism3.logger.Main;
import me.prism3.logger.database.external.ExternalData;
import me.prism3.logger.database.sqlite.global.SQLiteData;
import me.prism3.logger.utils.BedrockChecker;
import me.prism3.logger.utils.Data;
import me.prism3.logger.utils.FileHandler;
import me.prism3.logger.utils.Log;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.time.ZonedDateTime;
import java.util.Objects;

public class OnBlockBreak implements Listener {

    private final Main main = Main.getInstance();

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onBreak(final BlockBreakEvent event) {

        if (!event.isCancelled() && this.main.getConfig().getBoolean("Log-Player.Block-Break")) {

            final Player player = event.getPlayer();

            if (player.hasPermission(Data.loggerExempt) || BedrockChecker.isBedrock(player.getUniqueId())) return;

            final String playerName = player.getName();
            final World world = player.getWorld();
            final String worldName = world.getName();
            final int x = event.getBlock().getLocation().getBlockX();
            final int y = event.getBlock().getLocation().getBlockY();
            final int z = event.getBlock().getLocation().getBlockZ();
            final Material blockType = event.getBlock().getType();

            // Log To Files
            if (Data.isLogToFiles) {

                if (Data.isStaffEnabled && player.hasPermission(Data.loggerStaffLog)) {

                    if (!Objects.requireNonNull(this.main.getMessages().get().getString("Discord.Block-Break-Staff")).isEmpty()) {

                        this.main.getDiscord().staffChat(player, Objects.requireNonNull(this.main.getMessages().get().getString("Discord.Block-Break-Staff")).replace("%time%", Data.dateTimeFormatter.format(ZonedDateTime.now())).replace("%world%", worldName).replace("%x%", String.valueOf(x)).replace("%y%", String.valueOf(y)).replace("%z%", String.valueOf(z)).replace("%block%", String.valueOf(blockType)), false);

                    }

                    try {

                        BufferedWriter out = new BufferedWriter(new FileWriter(FileHandler.getStaffFile(), true));
                        out.write(Objects.requireNonNull(this.main.getMessages().get().getString("Files.Block-Break-Staff")).replace("%time%", Data.dateTimeFormatter.format(ZonedDateTime.now())).replace("%world%", worldName).replace("%player%", playerName).replace("%x%", String.valueOf(x)).replace("%y%", String.valueOf(y)).replace("%z%", String.valueOf(z)).replace("%block%", String.valueOf(blockType)) + "\n");
                        out.close();

                    } catch (IOException e) {

                        Log.warning("An error occurred while logging into the appropriate file.");
                        e.printStackTrace();

                    }

                    // Database writes async to prevent blocking region threads on Folia
                    if (Data.isExternal && this.main.getExternal().isConnected()) {
                        final int finalX = x, finalY = y, finalZ = z;
                        final String blockTypeStr = blockType.toString();
                        this.main.getAsyncDatabase().executeAsync(() -> 
                            ExternalData.blockBreak(Data.serverName, player, blockTypeStr, finalX, finalY, finalZ, true)
                        );
                    }

                    if (Data.isSqlite && this.main.getSqLite().isConnected()) {
                        final Material finalBlockType = blockType;
                        this.main.getAsyncDatabase().executeAsync(() -> 
                            SQLiteData.insertBlockBreak(Data.serverName, player, finalBlockType, true)
                        );
                    }

                    return;

                }

                try {

                    BufferedWriter out = new BufferedWriter(new FileWriter(FileHandler.getBlockBreakLogFile(), true));
                    out.write(Objects.requireNonNull(this.main.getMessages().get().getString("Files.Block-Break")).replace("%time%", Data.dateTimeFormatter.format(ZonedDateTime.now())).replace("%world%", worldName).replace("%player%", playerName).replace("%x%", String.valueOf(x)).replace("%y%", String.valueOf(y)).replace("%z%", String.valueOf(z)).replace("%block%", String.valueOf(blockType)) + "\n");
                    out.close();

                } catch (IOException e) {

                    Log.warning("An error occurred while logging into the appropriate file.");
                    e.printStackTrace();

                }
            }

            // Discord
            if (!player.hasPermission(Data.loggerExemptDiscord)) {

                if (Data.isStaffEnabled && player.hasPermission(Data.loggerStaffLog)) {

                    if (!Objects.requireNonNull(this.main.getMessages().get().getString("Discord.Block-Break-Staff")).isEmpty()) {

                        this.main.getDiscord().staffChat(player, Objects.requireNonNull(this.main.getMessages().get().getString("Discord.Block-Break-Staff")).replace("%time%", Data.dateTimeFormatter.format(ZonedDateTime.now())).replace("%world%", worldName).replace("%x%", String.valueOf(x)).replace("%y%", String.valueOf(y)).replace("%z%", String.valueOf(z)).replace("%block%", String.valueOf(blockType)), false);

                    }

                } else {

                    if (!Objects.requireNonNull(this.main.getMessages().get().getString("Discord.Block-Break")).isEmpty()) {

                        this.main.getDiscord().blockBreak(player, Objects.requireNonNull(this.main.getMessages().get().getString("Discord.Block-Break")).replace("%time%", Data.dateTimeFormatter.format(ZonedDateTime.now())).replace("%world%", worldName).replace("%x%", String.valueOf(x)).replace("%y%", String.valueOf(y)).replace("%z%", String.valueOf(z)).replace("%block%", String.valueOf(blockType)), false);
                    }
                }
            }

            // Database writes async to prevent blocking region threads on Folia
            // External
            if (Data.isExternal && this.main.getExternal().isConnected()) {
                final int finalX = x, finalY = y, finalZ = z;
                final String blockTypeStr = blockType.toString();
                final boolean isStaff = player.hasPermission(Data.loggerStaffLog);
                this.main.getAsyncDatabase().executeAsync(() -> {
                    try {
                        ExternalData.blockBreak(Data.serverName, player, blockTypeStr, finalX, finalY, finalZ, isStaff);
                    } catch (Exception e) { 
                        e.printStackTrace(); 
                    }
                });
            }

            // SQLite
            if (Data.isSqlite && this.main.getSqLite().isConnected()) {
                final Material finalBlockType = blockType;
                final boolean isStaff = player.hasPermission(Data.loggerStaffLog);
                this.main.getAsyncDatabase().executeAsync(() -> {
                    try {
                        SQLiteData.insertBlockBreak(Data.serverName, player, finalBlockType, isStaff);
                    } catch (Exception e) { 
                        e.printStackTrace(); 
                    }
                });
            }
        }
    }
}
