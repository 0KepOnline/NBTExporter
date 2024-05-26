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

public class CommandExportItemStack extends CommandNBTExporter {
    private static final String FILE_EXTENSION = ".stack.nbt";
    
    @Override
    public String getName() {
        return "exportstack";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "commands.nbtexporter.exportstack.usage";
    }
    
    private enum ExportItemStackExceptions {
        SYNTAX_ERROR_USAGE
    }
    
    private static CommandException exception(ExportItemStackExceptions exception) {
        return exception(exception, new Object[0]);
    }
    
    private static CommandException exception(ExportItemStackExceptions exception,
                                              Object[] args) {
        switch (exception) {
        case SYNTAX_ERROR_USAGE:
            return new WrongUsageException("commands.nbtexporter.exportstack.usage", args);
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
            
            final NBTTagCompound nbtTagCompound = heldItem.writeToNBT(new NBTTagCompound());
            
            String filename = getFilename(args,
                    (WrongUsageException) exception(ExportItemStackExceptions.SYNTAX_ERROR_USAGE));
            
            filename = FileSystemNamesakes.addIndex(filename,
                                                    FILE_EXTENSION,
                                                    NBTExporter.modDirFiles);
            
            File outputFile = new File(DirectoryInit.modDir, filename);
            outputFile = writeToFile(outputFile, nbtTagCompound);
            
            player.sendMessage(new TextComponentTranslation("commands.nbtexporter.exportstack.success",
                                                            heldItem.getTextComponent(),
                                                            buildFileComponent(outputFile)));
        }
    }
}
