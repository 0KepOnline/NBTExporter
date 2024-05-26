package net.scenariopla.nbtexporter.command;

import java.io.File;
import java.util.ArrayList;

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

public class ExportItemStackGiveCommand extends NBTExporterCommand {
    private static final String FILE_EXTENSION = ".txt";
    
    private enum ExportItemStackGiveExceptions implements ExceptionCollection {
        SYNTAX_ERROR_USAGE("commands.nbtexporter.global.usage") {
            @Override
            public Object[] getArguments(Object[] args) {
                return new Object[] {Component.translatable("commands.nbtexporter.exportgive.usage", args)};
            }
        };
        
        
        private final String messageKey;
        ExportItemStackGiveExceptions(String messageKey) {
            this.messageKey = messageKey;
        }

        @Override
        public String getMessageKey() {
            return messageKey;
        }
    }
    
    public void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(literal("exportgive")
                            .executes(context -> {
                                return execute(context, getFilename());
                            })
                            .then(argument("filename", StringArgumentType.greedyString())
                                  .suggests(globalSuggestion)
                                  .requires(globalRequirement)
                                  .executes(context -> {
                                      return execute(context, getFilename(context, exception(ExportItemStackGiveExceptions.SYNTAX_ERROR_USAGE)));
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
        
        ArrayList<String> giveCommand = new ArrayList<String>();
        giveCommand.add("/give");
        giveCommand.add(player.getDisplayName().getString());
        final CompoundTag heldItemTag = heldItem.save(new CompoundTag());
        final String heldItemKey = heldItemTag.getString("id");
        final byte heldItemCount = heldItemTag.getByte("Count");
        final CompoundTag nbtTagCompound = heldItemTag.getCompound("tag");
        giveCommand.add(!nbtTagCompound.isEmpty()
                        ? heldItemKey.concat(nbtTagCompound.toString())
                        : heldItemKey);
        if (heldItemCount != 1) {
            giveCommand.add(Byte.toString(heldItemCount));
        }
        
        filename = FileSystemNamesakes.addIndex(filename,
                                                FILE_EXTENSION,
                                                NBTExporter.modDirFiles);
        
        File outputFile = new File(DirectoryInit.modDir, filename);
        outputFile = writeToFile(outputFile, String.join(" ", giveCommand).getBytes());
        
        final Component successMessage = Component.translatable("commands.nbtexporter.exportgive.success",
                                                                heldItem.getDisplayName(),
                                                                buildFileComponent(outputFile));
        sourceStack.sendFeedback(successMessage);
        return 1;
    }
}
