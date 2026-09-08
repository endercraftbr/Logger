package me.prism3.logger.events.oncommands;

import me.prism3.logger.Main;
import me.prism3.logger.database.external.ExternalData;
import me.prism3.logger.database.sqlite.global.SQLiteData;
import me.prism3.logger.events.spy.OnCommandSpy;
import me.prism3.logger.utils.BedrockChecker;
import me.prism3.logger.utils.Data;
import me.prism3.logger.utils.FileHandler;
import me.prism3.logger.utils.Log;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public class OnCommand implements Listener {

    private final Main main = Main.getInstance();

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerCmd(final PlayerCommandPreprocessEvent event) {

        // Commands Spy
        if (this.main.getConfig().getBoolean("Spy-Features.Commands-Spy.Enable")) {

            new OnCommandSpy().onCmdSpy(event);

        }

        // Admin Command Logging - Logs ALL players regardless of permissions
        if (Data.isAdminCommandsEnabled) {

            final String command = event.getMessage();
            final List<String> commandParts = Arrays.asList(command.split("\\s+"));
            final String baseCommand = commandParts.get(0).toLowerCase();

            // Check if this is an admin command (with or without slash)
            for (String adminCmd : Data.adminCommandsToMonitor) {
                final String normalizedAdminCmd = adminCmd.startsWith("/") ? adminCmd.toLowerCase() : ("/" + adminCmd.toLowerCase());
                
                if (baseCommand.equals(normalizedAdminCmd)) {
                    // This is an admin command - log it regardless of player permissions
                    logAdminCommand(event.getPlayer(), command);
                    break;  // Exit loop after logging
                }
            }
        }

        // Whitelist Commands
        if (Data.isWhitelisted) {

            new OnCommandWhitelist().onWhitelistedCommand(event);

            return;
        }

        if (!event.isCancelled() && this.main.getConfig().getBoolean("Log-Player.Commands")) {

            final Player player = event.getPlayer();

            if (!player.hasPermission(Data.loggerLog) || (Data.isWhitelisted && Data.isBlacklisted) || BedrockChecker.isBedrock(player.getUniqueId())) return;

            final World world = player.getWorld();
            final String worldName = world.getName();
            final String playerName = player.getName();
            final String command = event.getMessage().replace("\\", "\\\\");
            final List<String> commandParts = Arrays.asList(event.getMessage().split("\\s+"));

            // Blacklisted Commands
            if (Data.isBlacklisted) {

                for (String m : Data.commandsToBlock) {

                    if (commandParts.get(0).equalsIgnoreCase(m)) return;

                }
            }

            if (Data.isLogToFiles) {

                if (Data.isStaffEnabled && player.hasPermission(Data.loggerStaffLog)) {

                    if (!Objects.requireNonNull(this.main.getMessages().get().getString("Discord.Player-Commands-Staff")).isEmpty()) {

                        this.main.getDiscord().staffChat(player, Objects.requireNonNull(this.main.getMessages().get().getString("Discord.Player-Commands-Staff")).replace("%time%", Data.dateTimeFormatter.format(ZonedDateTime.now())).replace("%world%", worldName).replace("%command%", command), false);

                    }

                    try {

                        BufferedWriter out = new BufferedWriter(new FileWriter(FileHandler.getStaffFile(), true));
                        out.write(Objects.requireNonNull(this.main.getMessages().get().getString("Files.Player-Commands-Staff")).replace("%time%", Data.dateTimeFormatter.format(ZonedDateTime.now())).replace("%world%", worldName).replace("%player%", playerName).replace("%command%", command) + "\n");
                        out.close();

                    } catch (IOException e) {

                        Log.warning("An error occurred while logging into the appropriate file.");
                        e.printStackTrace();

                    }

                    if (Data.isExternal && this.main.getExternal().isConnected()) {

                        ExternalData.playerCommands(Data.serverName, player, command, true);

                    }

                    if (Data.isSqlite && this.main.getSqLite().isConnected()) {

                        SQLiteData.insertPlayerCommands(Data.serverName, player, command, true);

                    }

                    return;

                }

                try {

                    BufferedWriter out = new BufferedWriter(new FileWriter(FileHandler.getCommandLogFile(), true));
                    out.write(Objects.requireNonNull(this.main.getMessages().get().getString("Files.Player-Commands")).replace("%time%", Data.dateTimeFormatter.format(ZonedDateTime.now())).replace("%world%", worldName).replace("%player%", playerName).replace("%command%", command) + "\n");
                    out.close();

                } catch (IOException e) {

                    Log.warning("An error occurred while logging into the appropriate file.");
                    e.printStackTrace();

                }
            }

            // Discord
            if (player.hasPermission(Data.loggerLogDiscord)) {

                if (Data.isStaffEnabled && player.hasPermission(Data.loggerStaffLog)) {

                    if (!Objects.requireNonNull(this.main.getMessages().get().getString("Discord.Player-Commands-Staff")).isEmpty()) {

                        this.main.getDiscord().staffChat(player, Objects.requireNonNull(this.main.getMessages().get().getString("Discord.Player-Commands-Staff")).replace("%time%", Data.dateTimeFormatter.format(ZonedDateTime.now())).replace("%world%", worldName).replace("%command%", command), false);

                    }
                } else {

                    if (!Objects.requireNonNull(this.main.getMessages().get().getString("Discord.Player-Commands")).isEmpty()) {

                        this.main.getDiscord().playerCommand(player, Objects.requireNonNull(this.main.getMessages().get().getString("Discord.Player-Commands")).replace("%time%", Data.dateTimeFormatter.format(ZonedDateTime.now())).replace("%world%", worldName).replace("%command%", command), false);
                    }
                }
            }

            // Logging to MySQL if logging to MySQL and Command Logging is enabled
            if (Data.isExternal && this.main.getExternal().isConnected()) {

                try {

                    ExternalData.playerCommands(Data.serverName, player, command, player.hasPermission(Data.loggerStaffLog));

                } catch (Exception exception) { exception.printStackTrace(); }
            }

            // Logging to SQLite if logging to SQLite and Command Logging is enabled
            if (Data.isSqlite && this.main.getSqLite().isConnected()) {

                try {

                    SQLiteData.insertPlayerCommands(Data.serverName, player, command, player.hasPermission(Data.loggerStaffLog));

                } catch (Exception exception) { exception.printStackTrace(); }
            }
        }
    }

    /**
     * Logs admin commands for ALL players, ignoring permission checks.
     * This method is called when a player executes a command from the admin commands list.
     */
    private void logAdminCommand(final Player player, final String command) {

        if (BedrockChecker.isBedrock(player.getUniqueId())) return;  // Still skip Bedrock players

        final String playerName = player.getName();
        final String worldName = player.getWorld().getName();
        final String safeCommand = command.replace("\\", "\\\\");

        // Log To Files
        if (Data.isLogToFiles) {

            try {

                BufferedWriter out = new BufferedWriter(new FileWriter(FileHandler.getAdminCommandsLogFile(), true));
                String message = this.main.getMessages().get() != null ? this.main.getMessages().get().getString("Files.Player-Commands-Admin") : null;
                if (message != null) {
                    out.write(message.replace("%time%", Data.dateTimeFormatter.format(ZonedDateTime.now())).replace("%world%", worldName).replace("%player%", playerName).replace("%command%", safeCommand) + "\n");
                }
                out.close();

            } catch (IOException e) {

                Log.warning("An error occurred while logging admin command to file.");
                e.printStackTrace();

            }
        }

        // Discord - NO permission check for admin commands
        String discordMessage = this.main.getMessages().get() != null ? this.main.getMessages().get().getString("Discord.Player-Commands-Admin") : null;
        if (discordMessage != null && !discordMessage.isEmpty()) {

            this.main.getDiscord().adminCommand(player, discordMessage.replace("%time%", Data.dateTimeFormatter.format(ZonedDateTime.now())).replace("%world%", worldName).replace("%player%", playerName).replace("%command%", safeCommand).replace("%server%", Data.serverName), false);

        }

        // Database logging with admin flag
        if (Data.isExternal && this.main.getExternal().isConnected()) {

            this.main.getAsyncDatabase().executeAsync(() -> {
                try {
                    ExternalData.playerCommands(Data.serverName, player, safeCommand, player.hasPermission(Data.loggerStaffLog), true);
                } catch (Exception exception) {
                    exception.printStackTrace();
                }
            });
        }

        if (Data.isSqlite && this.main.getSqLite().isConnected()) {

            this.main.getAsyncDatabase().executeAsync(() -> {
                try {
                    SQLiteData.insertPlayerCommands(Data.serverName, player, safeCommand, player.hasPermission(Data.loggerStaffLog), true);
                } catch (Exception exception) {
                    exception.printStackTrace();
                }
            });
        }
    }
}
