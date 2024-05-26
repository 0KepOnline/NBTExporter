package net.scenariopla.nbtexporter.command;

import java.io.File;

import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentTranslation;

import net.scenariopla.nbtexporter.NBTExporter;
import net.scenariopla.nbtexporter.init.DirectoryInit;
import net.scenariopla.nbtexporter.util.FileSystemNamesakes;

public class CommandExportItemStackNBT extends CommandNBTExporter {
    @Override
    public String getName() {
        return "exportnbt";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "commands.nbtexporter.exportnbt.usage";
    }
    
    private enum ExportItemStackNBTExceptions {
        SYNTAX_ERROR_USAGE,
        
        NBT_ERROR_EMPTY
    }
    
    private static CommandException exception(ExportItemStackNBTExceptions exception) {
        return exception(exception, new Object[0]);
    }
    
    private static CommandException exception(ExportItemStackNBTExceptions exception,
                                              Object[] args) {
        switch (exception) {
        case SYNTAX_ERROR_USAGE:
            return new WrongUsageException("commands.nbtexporter.exportnbt.usage", args);
        
        case NBT_ERROR_EMPTY:
            return new CommandException("commands.nbtexporter.exportnbt.nbtError.empty", args);
        }
        return null;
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
            
            final NBTTagCompound nbtTagCompound = heldItem.getTagCompound();
            if (nbtTagCompound == null) {
                throw exception(ExportItemStackNBTExceptions.NBT_ERROR_EMPTY);
            }
            
            String filename = getFilename(args,
                    (WrongUsageException) exception(ExportItemStackNBTExceptions.SYNTAX_ERROR_USAGE));
            
            filename = FileSystemNamesakes.addIndex(filename,
                                                    FILE_EXTENSION,
                                                    NBTExporter.modDirFiles);
            
            File outputFile = new File(DirectoryInit.modDir, filename);
            outputFile = writeToFile(outputFile, nbtTagCompound);
            
            player.sendMessage(new TextComponentTranslation("commands.nbtexporter.exportnbt.success",
                                                            heldItem.getTextComponent(),
                                                            outputFile));
        }
    }
}
