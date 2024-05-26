package net.scenariopla.nbtexporter.command;

import java.io.File;
import java.util.ArrayList;

import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import net.scenariopla.nbtexporter.NBTExporter;
import net.scenariopla.nbtexporter.init.DirectoryInit;
import net.scenariopla.nbtexporter.util.FileSystemNamesakes;

public class CommandExportItemStackGive extends CommandNBTExporter {
    private static final String FILE_EXTENSION = ".txt";
    
    @Override
    public String getName() {
        return "exportgive";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "commands.nbtexporter.exportgive.usage";
    }
    
    private enum ExportStringifiedItemStackNBTExceptions {
        SYNTAX_ERROR_USAGE
    }
    
    private static CommandException exception(ExportStringifiedItemStackNBTExceptions exception) {
        return exception(exception, new Object[0]);
    }
    
    private static CommandException exception(ExportStringifiedItemStackNBTExceptions exception,
                                              Object[] args) {
        switch (exception) {
        case SYNTAX_ERROR_USAGE:
            return new WrongUsageException("commands.nbtexporter.exportgive.usage", args);
        default:
            return null;
        }
    }
    
    
    @Override
    public void execute(MinecraftServer server,
                        ICommandSender sender,
                        String[] args)
    throws CommandException {
        if (sender instanceof EntityPlayer) {
            NBTExporter.refreshModDir();
            
            final EntityPlayer player = (EntityPlayer) sender;
            final ItemStack heldItem = player.getHeldItemMainhand();
            if (heldItem.isEmpty()) {
                throw exception(GlobalExceptions.HELD_ITEM_ERROR_EMPTY);
            }
            
            ArrayList<String> giveCommand = new ArrayList<String>();
            giveCommand.add("/give");
            giveCommand.add(player.getDisplayName().getUnformattedText());
            giveCommand.add(ForgeRegistries.ITEMS.getKey(heldItem.getItem()).toString());
            final int heldItemCount = heldItem.getCount();
            final int heldItemDamage = heldItem.getItemDamage();
            final NBTTagCompound nbtTagCompound = heldItem.getTagCompound();
            if (nbtTagCompound != null) {
                giveCommand.add(Integer.toString(heldItemCount));
                giveCommand.add(Integer.toString(heldItemDamage));
                giveCommand.add(nbtTagCompound.toString());
            } else {
                if (heldItemDamage != 0 || heldItemCount != 1) {
                    giveCommand.add(Integer.toString(heldItemCount));
                    if (heldItemDamage != 0) {
                        giveCommand.add(Integer.toString(heldItemDamage));
                    }
                }
            }
            
            String filename = getFilename(args,
                    (WrongUsageException) exception(ExportStringifiedItemStackNBTExceptions.SYNTAX_ERROR_USAGE));
            
            filename = FileSystemNamesakes.addIndex(filename,
                                                    FILE_EXTENSION,
                                                    NBTExporter.modDirFiles);
            
            File outputFile = new File(DirectoryInit.modDir, filename);
            outputFile = writeToFile(outputFile, String.join(" ", giveCommand).getBytes());
            
            player.sendMessage(new TextComponentTranslation("commands.nbtexporter.exportgive.success",
                                                            heldItem.getTextComponent(),
                                                            buildFileComponent(outputFile)));
        }
    }
}
