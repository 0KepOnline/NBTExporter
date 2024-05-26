package net.scenariopla.nbtexporter.command;

import java.io.File;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import net.scenariopla.nbtexporter.NBTExporter;
import net.scenariopla.nbtexporter.init.DirectoryInit;
import net.scenariopla.nbtexporter.util.FileSystemNamesakes;
import static net.scenariopla.nbtexporter.command.NBTExporterCommandExceptions.ExceptionCollection;
import static net.scenariopla.nbtexporter.command.NBTExporterCommandExceptions.exception;

public class ExportItemStackNBTCommand extends NBTExporterCommand {
    private enum ExportItemStackNBTExceptions implements ExceptionCollection {
        SYNTAX_ERROR_USAGE("commands.nbtexporter.global.usage") {
            @Override
            public Object[] getArguments(Object[] args) {
                return new Object[] {Component.translatable("commands.nbtexporter.exportnbt.usage", args)};
            }
        },
        NBT_ERROR_EMPTY("commands.nbtexporter.exportnbt.nbtError.empty");
        
        
        private final String messageKey;
        ExportItemStackNBTExceptions(String messageKey) {
            this.messageKey = messageKey;
        }

        @Override
        public String getMessageKey() {
            return messageKey;
        }
    }
    
    public void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(literal("exportnbt")
                            .executes(context -> {
                                return execute(context, getFilename());
                            })
                            .then(argument("filename", StringArgumentType.greedyString())
                                  .suggests(globalSuggestion)
                                  .requires(globalRequirement)
                                  .executes(context -> {
                                      return execute(context, getFilename(context, exception(ExportItemStackNBTExceptions.SYNTAX_ERROR_USAGE)));
                                  })));
    }
    
    private static int execute(CommandContext<FabricClientCommandSource> context,
                               String filename)
    throws CommandSyntaxException {
        final FabricClientCommandSource sourceStack = context.getSource();
        NBTExporter.refreshModDir();
        
        final Player player = (Player) sourceStack.getEntity();
        final ItemStack heldItem = player.getMainHandItem();
        if (heldItem.isEmpty()) {
            throw exception(GlobalExceptions.HELD_ITEM_ERROR_EMPTY).create();
        }
        
        final CompoundTag nbtTagCompound = heldItem.getTag();
        if (nbtTagCompound == null) {
            throw exception(ExportItemStackNBTExceptions.NBT_ERROR_EMPTY).create();
        }
        
        filename = FileSystemNamesakes.addIndex(filename,
                                                FILE_EXTENSION,
                                                NBTExporter.modDirFiles);
        
        File outputFile = new File(DirectoryInit.modDir, filename);
        outputFile = writeToFile(outputFile, nbtTagCompound);
        
        final Component successMessage = Component.translatable("commands.nbtexporter.exportnbt.success",
                                                                heldItem.getDisplayName(),
                                                                buildFileComponent(outputFile));
        sourceStack.sendFeedback(successMessage);
        return 1;
    }
}
