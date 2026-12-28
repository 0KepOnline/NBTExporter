package net.scenariopla.nbtexporter.command;

import java.io.File;
import java.util.ArrayList;
import java.util.StringJoiner;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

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
    
    public void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("exportgive")
                            .executes(context -> execute(context, getFilename()))
                            .then(Commands.argument("filename", StringArgumentType.greedyString())
                                  .suggests(globalSuggestion)
                                  .requires(globalRequirement)
                                  .executes(context ->
                                      execute(context, getFilename(context, exception(ExportItemStackGiveExceptions.SYNTAX_ERROR_USAGE)))
                                  )));
    }

    private static String formatComponents(CompoundTag components) {
        final StringJoiner stringJoiner = new StringJoiner(",", "[", "]");
        for (String key : components.getAllKeys()) {
            // ! for removed default components
            stringJoiner.add(key.startsWith("!")
                    ? key
                    : key + "=" + components.get(key));
        }
        return stringJoiner.toString();
    }

    private static int execute(CommandContext<CommandSourceStack> context,
                               String filename)
    throws CommandSyntaxException {
        final CommandSourceStack sourceStack = context.getSource();
        NBTExporter.refreshModDir();
        
        final Player player = (Player) sourceStack.getEntity();
        final ItemStack heldItem = player.getMainHandItem();
        if (heldItem.isEmpty()) {
            throw exception(GlobalExceptions.HELD_ITEM_ERROR_EMPTY).create();
        }
        
        ArrayList<String> giveCommand = new ArrayList<>();
        giveCommand.add("/give");
        giveCommand.add(player.getName().getString());
        final String heldItemKey = ForgeRegistries.ITEMS.getKey(heldItem.getItem()).toString();
        final int heldItemCount = heldItem.getCount();
        final CompoundTag components = encodeItemComponents(sourceStack, heldItem);
        giveCommand.add(components != null
                        ? heldItemKey.concat(formatComponents(components))
                        : heldItemKey);
        if (heldItemCount != 1) {
            giveCommand.add(Integer.toString(heldItemCount));
        }
        
        filename = FileSystemNamesakes.addIndex(filename,
                                                FILE_EXTENSION,
                                                NBTExporter.modDirFiles);
        
        File outputFile = new File(DirectoryInit.modDir, filename);
        outputFile = writeToFile(outputFile, String.join(" ", giveCommand).getBytes());
        
        final Component successMessage = Component.translatable("commands.nbtexporter.exportgive.success",
                                                                heldItem.getDisplayName(),
                                                                buildFileComponent(outputFile));
        sourceStack.sendSuccess(() -> successMessage, false);
        return 1;
    }
}
