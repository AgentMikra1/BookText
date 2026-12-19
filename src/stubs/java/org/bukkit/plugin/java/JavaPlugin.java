package org.bukkit.plugin.java;
public abstract class JavaPlugin implements org.bukkit.plugin.Plugin {
    public void onEnable() { }
    public void onDisable() { }
    public org.bukkit.configuration.file.FileConfiguration getConfig() { throw new UnsupportedOperationException(); }
    public void saveDefaultConfig() { }
    public void reloadConfig() { }
    public org.bukkit.command.PluginCommand getCommand(String name) { throw new UnsupportedOperationException(); }
    public java.util.logging.Logger getLogger() { throw new UnsupportedOperationException(); }
}
