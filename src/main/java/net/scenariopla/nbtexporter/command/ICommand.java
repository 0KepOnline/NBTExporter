package net.scenariopla.nbtexporter.command;

import com.mojang.brigadier.CommandDispatcher;

import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

public interface ICommand {
    void register(CommandDispatcher<FabricClientCommandSource> dispatcher);
}
