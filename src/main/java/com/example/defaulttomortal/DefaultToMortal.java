package com.yourserver.defaulttomortal;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.Node;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public class DefaultToMortal extends JavaPlugin implements Listener {

    private LuckPerms luckPerms;

    @Override
    public void onEnable() {
        // Get LuckPerms API
        RegisteredServiceProvider<LuckPerms> provider = Bukkit.getServicesManager().getRegistration(LuckPerms.class);
        if (provider != null) {
            luckPerms = provider.getProvider();
            getLogger().info("LuckPerms API hooked successfully!");
        } else {
            getLogger().severe("LuckPerms not found! Disabling plugin...");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        // Register event listener
        getServer().getPluginManager().registerEvents(this, this);
        
        // Process all online players on plugin load
        for (Player player : Bukkit.getOnlinePlayers()) {
            processPlayer(player);
        }
        
        getLogger().info("DefaultToMortal has been enabled!");
    }

    @Override
    public void onDisable() {
        getLogger().info("DefaultToMortal has been disabled!");
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        
        // Run async to avoid blocking the main thread
        Bukkit.getScheduler().runTaskAsynchronously(this, () -> processPlayer(player));
    }

    private void processPlayer(Player player) {
        // Load the user from LuckPerms
        luckPerms.getUserManager().loadUser(player.getUniqueId()).thenAcceptAsync(user -> {
            if (user == null) {
                getLogger().warning("Could not load user data for " + player.getName());
                return;
            }

            // Check if player is in the "default" group
            boolean isInDefaultGroup = user.getNodes().stream()
                    .anyMatch(node -> node.getKey().equals("group.default"));

            if (isInDefaultGroup) {
                getLogger().info("Player " + player.getName() + " is in 'default' group. Changing to 'mortal'...");

                // Remove from default group
                user.data().remove(Node.builder("group.default").build());

                // Add to mortal group
                user.data().add(Node.builder("group.mortal").build());

                // Save the user data
                luckPerms.getUserManager().saveUser(user).thenRun(() -> {
                    getLogger().info("Successfully changed " + player.getName() + " from 'default' to 'mortal' group!");
                });
            }
        });
    }
}