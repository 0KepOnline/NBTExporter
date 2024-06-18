package net.scenariopla.nbtexporter;

import java.io.File;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.regex.Pattern;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import net.scenariopla.nbtexporter.command.ExportItemStackCommand;
import net.scenariopla.nbtexporter.command.ExportItemStackGiveCommand;
import net.scenariopla.nbtexporter.command.ExportItemStackNBTCommand;
import net.scenariopla.nbtexporter.command.ExportStringifiedItemStackCommand;
import net.scenariopla.nbtexporter.command.ExportStringifiedItemStackNBTCommand;
import net.scenariopla.nbtexporter.command.ICommand;
import net.scenariopla.nbtexporter.init.DirectoryInit;

@Mod(NBTExporter.Reference.MOD_ID)
public class NBTExporter {
    public static class Reference {
        public static final String MOD_ID = "nbtexporter";
        public static final String NAME = "NBT Exporter";
        public static final String VERSION = "2.0.1";
        
        public static final String MOD_DIRECTORY = MOD_ID;
        
        public static final ICommand[] MOD_CLIENT_COMMANDS = {
            new ExportItemStackCommand(),
            new ExportItemStackNBTCommand(),
            new ExportStringifiedItemStackCommand(),
            new ExportStringifiedItemStackNBTCommand(),
            new ExportItemStackGiveCommand()
        };
        
        public static final Minecraft MINECRAFT = Minecraft.getInstance();
        public static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss");
    
        public static final String FILE_NAME_CHAR_REPLACE = "<>:\"/\\\\|?*\r\n\t\b\f";
        public static final Pattern FILE_NAME_CHAR_REPLACE_PATTERN = Pattern.compile("[" + FILE_NAME_CHAR_REPLACE + "]");
        public static final char FILE_NAME_CHAR_REPLACE_NEW = '_';
    }
    
    public static File[] modDirFiles;
    public static boolean simplifiedFilenameValidation;
    
    public static void refreshModDir() {
        modDirFiles = DirectoryInit.initModDirectory();
    }
    
    private static void checkFilenameValidation() {
        String fileStoreType;
        String osName;
        try {
            fileStoreType = Files.getFileStore(DirectoryInit.modDir.toPath()).type().toLowerCase();
        } catch (Exception e) {
            e.printStackTrace();
            fileStoreType = "";
        }
        try {
            osName = System.getProperty("os.name").toLowerCase();
        } catch (Exception e) {
            e.printStackTrace();
            osName = "";
        }
        
        simplifiedFilenameValidation = !fileStoreType.equals("ntfs") &&
                                       !osName.contains("win") &&
                                       !osName.contains("mac") &&
                                           (fileStoreType.startsWith("ext") ||
                                            fileStoreType.startsWith("ufs") ||
                                            fileStoreType.equals("btrfs") ||
                                            fileStoreType.equals("xfs") ||
                                            fileStoreType.equals("zfs") ||
                                            fileStoreType.equals("jfs") ||
                                            fileStoreType.equals("qfs"));
    }

    public NBTExporter() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::init);
        MinecraftForge.EVENT_BUS.register(this);
    }
    
    public void init(FMLClientSetupEvent event) {
        DirectoryInit.modDir = new File(Reference.MINECRAFT.gameDirectory,
                                        Reference.MOD_DIRECTORY);
        refreshModDir();
        checkFilenameValidation();
    }
    
    @Mod.EventBusSubscriber
    public class EventHandler {
        @SubscribeEvent
        @OnlyIn(Dist.CLIENT)
        public static void onRegisterCommands(RegisterClientCommandsEvent event) {
            for (ICommand clientCommand : Reference.MOD_CLIENT_COMMANDS) {
                clientCommand.register(event.getDispatcher());
            }
        }
    }
}
