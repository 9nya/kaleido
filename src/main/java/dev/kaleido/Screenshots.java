package dev.kaleido;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

/** Screenshot helper: open the screenshots folder or copy the newest screenshot path. */
public final class Screenshots {
    private Screenshots() {}

    /** Last message for the menu toast, or null. */
    public static String lastMessage;

    public static Path folder() {
        return FabricLoader.getInstance().getGameDir().resolve("screenshots");
    }

    public static void openFolder() {
        Path dir = folder();
        try {
            Files.createDirectories(dir);
        } catch (IOException ignored) {
        }
        try {
            //? if >=26.3 {
            com.mojang.blaze3d.Blaze3D.openPath(dir);
            //?} else {
            /*net.minecraft.util.Util.getPlatform().openPath(dir);
            *///?}
            lastMessage = "Opened screenshots folder";
        } catch (Throwable t) {
            lastMessage = "Could not open the folder";
        }
    }

    public static Path newest() {
        Path dir = folder();
        if (!Files.isDirectory(dir)) return null;
        try (Stream<Path> files = Files.list(dir)) {
            return files.filter(p -> p.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".png"))
                    .max(java.util.Comparator.comparingLong(p -> p.toFile().lastModified()))
                    .orElse(null);
        } catch (IOException e) {
            return null;
        }
    }

    public static void copyLast() {
        Minecraft mc = Minecraft.getInstance();
        Path last = newest();
        if (last == null) {
            lastMessage = "No screenshots found";
            return;
        }
        String path = last.toAbsolutePath().toString();
        try {
            mc.keyboardHandler.setClipboard(path);
            lastMessage = "Copied " + last.getFileName();
        } catch (Throwable t) {
            lastMessage = "Could not copy the path";
        }
    }
}
