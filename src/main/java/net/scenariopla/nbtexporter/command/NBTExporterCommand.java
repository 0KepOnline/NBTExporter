package net.scenariopla.nbtexporter.command;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Date;
import java.util.List;
import java.util.function.Predicate;

import com.google.common.base.Function;
import com.google.common.collect.Lists;
import org.apache.commons.io.IOUtils;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.serialization.Codec;

import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import net.scenariopla.nbtexporter.NBTExporter;
import net.scenariopla.nbtexporter.NBTExporter.Reference;
import static net.scenariopla.nbtexporter.command.NBTExporterCommandExceptions.ExceptionCollection;
import static net.scenariopla.nbtexporter.command.NBTExporterCommandExceptions.exception;

public abstract class NBTExporterCommand implements ICommand {
    protected static final String FILE_EXTENSION = ".nbt";
    
    protected enum GlobalExceptions implements ExceptionCollection {
        PERMISSION_ERROR_REQUIRES_CREATIVE("commands.nbtexporter.global.heldItemError.empty"),
        HELD_ITEM_ERROR_EMPTY("commands.nbtexporter.global.heldItemError.empty"),
        SYNTAX_ERROR_STRING_TERMINATION("commands.nbtexporter.global.syntaxError.stringTermination"),
        IO_ERROR_WRITE("commands.nbtexporter.global.ioError.write"),
        IO_ERROR_WRITE_ACCESS("commands.nbtexporter.global.ioError.writeAccess");
        
        
        private final String messageKey;
        GlobalExceptions(String messageKey) {
            this.messageKey = messageKey;
        }

        @Override
        public String getMessageKey() {
            return messageKey;
        }
    }

    protected static final Function<String, String> heldName = _ -> {
        String suggestion = "";
        final Player player = Reference.MINECRAFT.player;
        if (player != null) {
            final ItemStack heldItem = player.getMainHandItem();
            if (!heldItem.isEmpty()) {
                String heldItemName = heldItem.getDisplayName().getString();
                heldItemName = heldItemName.substring(1, heldItemName.length() - 1);
                suggestion = heldItemName.contains(" ")
                             ? '"' + heldItemName + '"'
                             : heldItemName;
            }
        }
        return suggestion;
    };
    protected static SuggestionProvider<CommandSourceStack> globalSuggestion = (context, builder) ->
            builder.suggest(heldName.apply("")).buildFuture();
    static {
        try {
            final Object literal = Class.forName("net.minecraft.commands.suggestions.SuggestLiteralString")
                                        .getConstructors()[0].newInstance(Lists.transform(List.of(""), heldName));
            globalSuggestion = (SuggestionProvider<CommandSourceStack>) literal.getClass().getMethod("toBrigadier").invoke(literal);
        } catch (ReflectiveOperationException ignored) { }
    }
    
    protected static final Predicate<CommandSourceStack> globalRequirement = Commands.hasPermission(PermissionCheck.AlwaysPass.INSTANCE);

    protected static CompoundTag encodeItemStack(CommandSourceStack source,
                                                 ItemStack stack) {
        return encode(ItemStack.CODEC, source, stack);
    }

    protected static CompoundTag encodeItemComponents(CommandSourceStack source,
                                                      ItemStack stack) {
        final DataComponentPatch patch = stack.getComponentsPatch();
        return patch.isEmpty()
                ? null
                : encode(DataComponentPatch.CODEC, source, patch);
    }

    private static <T> CompoundTag encode(Codec<T> codec,
                                          CommandSourceStack source,
                                          T value) {
        final Tag tag = codec.encodeStart(Reference.MINECRAFT.level.registryAccess()
                                                .createSerializationContext(NbtOps.INSTANCE), value).getOrThrow();
        if (tag instanceof CompoundTag compoundTag) {
            return compoundTag;
        }
        throw new IllegalStateException("Expected a compound tag but got " + tag);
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
    
    protected static String getFilename(CommandContext<CommandSourceStack> context,
                                        final SimpleCommandExceptionType wrongUsageException)
    throws CommandSyntaxException {
        final String argsString = StringArgumentType.getString(context, "filename");
        String filename = null;
        if (!argsString.isEmpty()) {
            if (argsString.startsWith("\"")) {
                if (argsString.substring(1).contains("\"")) {
                    filename = argsString.substring(1, argsString.substring(1).indexOf('\"') + 1);
                } else {
                    throw exception(GlobalExceptions.SYNTAX_ERROR_STRING_TERMINATION,
                                    new Object[] {argsString}).create();
                }
            } else if (!argsString.contains(" ")) {
                filename = argsString;
            } else {
                throw wrongUsageException.create();
            }
        }
        
        return filename == null
               ? Reference.DATE_FORMAT.format(new Date())
               : replaceIllegalCharacters(trimExtension(filename, FILE_EXTENSION),
                                          Reference.FILE_NAME_CHAR_REPLACE_NEW);
    }
    
    protected static File writeToFile(File file,
                                      CompoundTag tag)
    throws CommandSyntaxException {
        ByteArrayOutputStream byteArrayOutputStream = null;
        try {
            byteArrayOutputStream = new ByteArrayOutputStream();
            NbtIo.writeCompressed(tag, byteArrayOutputStream);
            return writeToFile(file, byteArrayOutputStream.toByteArray());
        } catch (IOException e) {
            e.printStackTrace();
            throw exception(GlobalExceptions.IO_ERROR_WRITE,
                            new Object[] {file.getName()}).create();
        } finally {
            IOUtils.closeQuietly(byteArrayOutputStream);
        }
    }
    
    protected static File writeToFile(File file,
                                      byte[] byteArray)
    throws CommandSyntaxException {
        String filename = file.getName();
        try {
            if (file.exists() && !file.canWrite()) {
                throw exception(GlobalExceptions.IO_ERROR_WRITE_ACCESS,
                                new Object[] {filename}).create();
            }
            try {
                file.createNewFile();
            } catch (IOException e) {
                filename = replaceIllegalCharacters(filename,
                                                    Reference.FILE_NAME_CHAR_REPLACE_NEW,
                                                    true);
                file = new File(file.getParentFile(), filename);
                try {
                    file.createNewFile();
                }  catch (SecurityException se) {
                    throw exception(GlobalExceptions.IO_ERROR_WRITE_ACCESS,
                                    new Object[] {filename}).create();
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
                            new Object[] {filename}).create();
        }
    }
    
    protected static Component buildFileComponent(String text, File file) {
        return text == null
               ? buildFileComponent(file)
               : buildFileComponent(text, file.getAbsolutePath());
    }
    
    protected static Component buildFileComponent(File file) {
        return buildFileComponent(file.getName(), file.getAbsolutePath());
    }
    
    protected static Component buildFileComponent(String text, String filePath) {
        final ClickEvent clickEvent = new ClickEvent.OpenFile(new File(filePath));
        return Component.literal(text).withStyle(style -> style.withClickEvent(clickEvent));
    }
}
