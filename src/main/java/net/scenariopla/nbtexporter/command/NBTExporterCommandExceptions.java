package net.scenariopla.nbtexporter.command;

import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;

import net.minecraft.network.chat.Component;

public class NBTExporterCommandExceptions {
    public interface ExceptionCollection {
        String getMessageKey();
        public default Object[] getArguments(Object[] args) {
            return args;
        }
    }
    
    public static <E extends Enum<E> & ExceptionCollection> SimpleCommandExceptionType exception(E exception) {
        return exception(exception, new Object[0]);
    }

    public static <E extends Enum<E> & ExceptionCollection> SimpleCommandExceptionType exception(E exception,
                                                                                                 Object[] args) {
        return new SimpleCommandExceptionType(Component.translatable(exception.getMessageKey(),
                                                                     exception.getArguments(args)));
    }
}
