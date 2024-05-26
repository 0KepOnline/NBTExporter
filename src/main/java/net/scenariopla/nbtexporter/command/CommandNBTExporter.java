package net.scenariopla.nbtexporter.command;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Date;
import java.util.List;

import javax.annotation.Nullable;

import org.apache.commons.io.IOUtils;

import com.google.common.collect.Lists;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.SyntaxErrorException;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.event.ClickEvent;

import net.scenariopla.nbtexporter.NBTExporter;
import net.scenariopla.nbtexporter.NBTExporter.Reference;

public abstract class CommandNBTExporter extends CommandBase {
    protected static final String FILE_EXTENSION = ".nbt";
    
    protected enum GlobalExceptions {
        PERMISSION_ERROR_REQUIRES_CREATIVE,
        HELD_ITEM_ERROR_EMPTY,
        SYNTAX_ERROR_STRING_TERMINATION,
        IO_ERROR_WRITE,
        IO_ERROR_WRITE_ACCESS
    }
    
    protected static CommandException exception(GlobalExceptions exception) {
        return exception(exception, new Object[0]);
    }
    
    protected static CommandException exception(GlobalExceptions exception,
                                                Object[] args) {
        switch (exception) {
        case HELD_ITEM_ERROR_EMPTY:
            return new CommandException("commands.nbtexporter.global.heldItemError.empty", args);
        case PERMISSION_ERROR_REQUIRES_CREATIVE:
            return new CommandException("commands.nbtexporter.global.permissionError", args);
        case SYNTAX_ERROR_STRING_TERMINATION:
            return new SyntaxErrorException("commands.nbtexporter.global.syntaxError.stringTermination", args);
        case IO_ERROR_WRITE:
            return new CommandException("commands.nbtexporter.global.ioError.write", args);
        case IO_ERROR_WRITE_ACCESS:
            return new CommandException("commands.nbtexporter.global.ioError.writeAccess", args);
        }
        return null;
    }
    
    @Override
    public boolean checkPermission(MinecraftServer server,
                                   ICommandSender sender) {
        return true;
    }
    
    @Override
    public List<String> getTabCompletions(MinecraftServer server,
                                          ICommandSender sender,
                                          String[] args,
                                          @Nullable BlockPos targetPos) {
        if (sender instanceof EntityPlayer) {
            final ItemStack heldItem = ((EntityPlayer) sender).getHeldItemMainhand();
            if (!heldItem.isEmpty()) {
                final String heldItemName = heldItem.getDisplayName();
                final boolean heldItemNameHasSpaces = heldItemName.contains(" ");
                if (args.length == 1) {
                    if (heldItemNameHasSpaces) {
                        return Lists.newArrayList('"' + heldItemName + '"');
                    }
                    return Lists.newArrayList(heldItemName);
                } else if (args.length > 1 && heldItemNameHasSpaces) {
                    String[] argsExpected = ('"' + heldItemName + '"').split(" ");
                    if (args.length <= argsExpected.length) {
                        for (int argNum = 0; argNum < args.length - 1; argNum++) {
                            if (!args[argNum].equals(argsExpected[argNum])) {
                                return Lists.newArrayList();
                            }
                        }
                        final StringBuilder stringBuilder = new StringBuilder();
                        for (int argNum = args.length - 1; argNum < argsExpected.length; argNum++) {
                            stringBuilder.append(argsExpected[argNum]).append(" ");
                        }
                        return Lists.newArrayList(stringBuilder.toString().trim());
                    }
                }
            }
        }
        return Lists.newArrayList();
    }

    protected static boolean hasExtension(final String originalString,
                                          final String extension) {
        return originalString.toLowerCase().endsWith(extension.toLowerCase());
    }
    
    protected static String trimExtension(final String originalString,
                                          final String extension) {
        return hasExtension(originalString, extension)
               ? originalString.substring(0, originalString.length() - extension.length())
               : originalString;
    }
    
    protected static String replaceIllegalCharacters(final String nameWithExtension,
                                                     final char replacedChar) {
        return replaceIllegalCharacters(nameWithExtension, replacedChar, false);
    }
    
    protected static String replaceIllegalCharacters(final String nameWithExtension,
                                                     final char replacedChar,
                                                     final boolean ignoreSimplified) {
        if (!NBTExporter.simplifiedFilenameValidation || ignoreSimplified) {
            return Reference.FILE_NAME_CHAR_REPLACE_PATTERN.matcher(nameWithExtension)
                                                           .replaceAll(String.valueOf(replacedChar));
        }
        return nameWithExtension.replace('/', replacedChar).replace('"', replacedChar);
               
    }
    
    protected static String getFilename() {
        return Reference.DATE_FORMAT.format(new Date());
    }
    
    protected static String getFilename(String[] args,
                                        final WrongUsageException usageException)
    throws CommandException {
        String filename = null;
        if (args.length >= 1) {
            final String argsString = buildString(args, 0);
            if (argsString.startsWith("\"")) {
                if (argsString.substring(1).contains("\"")) {
                    filename = argsString.substring(1, argsString.substring(1).indexOf('\"') + 1);
                } else {
                    throw exception(GlobalExceptions.SYNTAX_ERROR_STRING_TERMINATION,
                                    new Object[] {argsString});
                }
            } else if (args.length == 1) {
                filename = argsString;
            } else {
                throw usageException;
            }
        }
        
        return filename == null
               ? Reference.DATE_FORMAT.format(new Date())
               : replaceIllegalCharacters(trimExtension(filename, FILE_EXTENSION),
                                          Reference.FILE_NAME_CHAR_REPLACE_NEW);
    }
    
    protected static File writeToFile(File file,
                                      NBTTagCompound tag)
    throws CommandException {
        ByteArrayOutputStream byteArrayOutputStream = null;
        try {
            byteArrayOutputStream = new ByteArrayOutputStream();
            CompressedStreamTools.writeCompressed(tag, byteArrayOutputStream);
            return writeToFile(file, byteArrayOutputStream.toByteArray());
        } catch (IOException e) {
            e.printStackTrace();
            throw exception(GlobalExceptions.IO_ERROR_WRITE,
                            new Object[] {file.getName()});
        } finally {
            IOUtils.closeQuietly(byteArrayOutputStream);
        }
    }
    
    protected static File writeToFile(File file,
                                      byte[] byteArray)
    throws CommandException {
        String filename = file.getName();
        try {
            if (file.exists() && !file.canWrite()) {
                throw exception(GlobalExceptions.IO_ERROR_WRITE_ACCESS,
                                new Object[] {filename});
            }
            try {
                file.createNewFile();
            } catch (Exception e) {
                filename = replaceIllegalCharacters(filename,
                                                    Reference.FILE_NAME_CHAR_REPLACE_NEW,
                                                    true);
                file = new File(file.getParentFile(), filename);
                try {
                    file.createNewFile();
                }  catch (SecurityException se) {
                    throw exception(GlobalExceptions.IO_ERROR_WRITE_ACCESS,
                                    new Object[] {filename});
                }
            }
            FileOutputStream fileOutputStream = null;
            try {
                fileOutputStream = new FileOutputStream(file);
                fileOutputStream.write(byteArray);
                return file;
            } finally {
                IOUtils.closeQuietly(fileOutputStream);
            }
        } catch (Exception e) {
            e.printStackTrace();
            throw exception(GlobalExceptions.IO_ERROR_WRITE,
                            new Object[] {filename});
        }
    }
    
    protected static TextComponentString buildFileComponent(String text, File file) {
        return text == null
               ? buildFileComponent(file)
               : buildFileComponent(text, file.getAbsolutePath());
    }
    
    protected static TextComponentString buildFileComponent(File file) {
        return buildFileComponent(file.getName(), file.getAbsolutePath());
    }
    
    protected static TextComponentString buildFileComponent(String text, String filePath) {
        final TextComponentString component = new TextComponentString(text);
        component.getStyle().setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_FILE, filePath));
        return component;
    }
}
