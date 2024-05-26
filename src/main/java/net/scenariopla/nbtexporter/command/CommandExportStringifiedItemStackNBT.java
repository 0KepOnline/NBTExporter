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

public class CommandExportStringifiedItemStackNBT extends CommandNBTExporter {
    private static final String FILE_EXTENSION = ".snbt";
    
    @Override
    public String getName() {
        return "exportnbtstr";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "commands.nbtexporter.exportnbtstr.usage";
    }
    
    private enum ExportStringifiedItemStackNBTExceptions {
        SYNTAX_ERROR_USAGE,
        
        NBT_ERROR_EMPTY
    }
    
    private static CommandException exception(ExportStringifiedItemStackNBTExceptions exception) {
        return exception(exception, new Object[0]);
    }
    
    private static CommandException exception(ExportStringifiedItemStackNBTExceptions exception,
                                              Object[] args) {
        switch (exception) {
        case SYNTAX_ERROR_USAGE:
            return new WrongUsageException("commands.nbtexporter.exportnbtstr.usage", args);
        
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
                throw exception(ExportStringifiedItemStackNBTExceptions.NBT_ERROR_EMPTY);
            }
            
            String filename = getFilename(args,
                    (WrongUsageException) exception(ExportStringifiedItemStackNBTExceptions.SYNTAX_ERROR_USAGE));
            
            filename = FileSystemNamesakes.addIndex(filename,
                                                    FILE_EXTENSION,
                                                    NBTExporter.modDirFiles);
            
            File outputFile = new File(DirectoryInit.modDir, filename);
            outputFile = writeToFile(outputFile, nbtTagCompound.toString().getBytes());
            
            player.sendMessage(new TextComponentTranslation("commands.nbtexporter.exportnbt.success",
                                                            heldItem.getTextComponent(),
                                                            buildFileComponent(outputFile)));
        }
    }
}
