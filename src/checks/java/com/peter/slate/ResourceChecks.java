package com.peter.slate;

import com.google.gson.JsonParser;

import javax.imageio.ImageIO;
import java.awt.Font;
import java.lang.classfile.ClassFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/** Decode the shipped assets; do not initialize Minecraft or create a window. */
public final class ResourceChecks {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        int images = 0;
        int json = 0;
        int fonts = 0;
        try (var paths = Files.walk(root)) {
            for (Path path : paths.filter(Files::isRegularFile).toList()) {
                String name = path.getFileName().toString();
                if (name.endsWith(".png")) {
                    var image = ImageIO.read(path.toFile());
                    if (image == null || image.getWidth() <= 0 || image.getHeight() <= 0) {
                        throw new AssertionError("Unreadable image " + path);
                    }
                    if (path.getParent().getFileName().toString().equals("capes")
                        && image.getWidth() != image.getHeight() * 2) {
                        throw new AssertionError("Cape must have a 2:1 aspect ratio: " + path);
                    }
                    images++;
                } else if (name.endsWith(".json")) {
                    try (var reader = Files.newBufferedReader(path)) {
                        var value = JsonParser.parseReader(reader);
                        if (value.isJsonNull()) throw new AssertionError("Empty JSON " + path);
                    }
                    json++;
                } else if (name.endsWith(".ttf")) {
                    try (var input = Files.newInputStream(path)) {
                        Font.createFont(Font.TRUETYPE_FONT, input);
                    }
                    fonts++;
                }
            }
        }
        if (images == 0 || json == 0 || fonts == 0) throw new AssertionError("Missing packaged resources");
        checkEntrypoints(root.resolve("fabric.mod.json"));
        System.out.println("Decoded " + images + " images, " + json + " JSON resources and " + fonts + " font.");
    }

    private static void checkEntrypoints(Path metadata) throws Exception {
        var contracts = Map.of(
            "preLaunch", "net/fabricmc/loader/api/entrypoint/PreLaunchEntrypoint",
            "client", "net/fabricmc/api/ClientModInitializer",
            "modmenu", "com/terraformersmc/modmenu/api/ModMenuApi");
        try (var reader = Files.newBufferedReader(metadata)) {
            var entrypoints = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("entrypoints");
            for (var contract : contracts.entrySet()) {
                var entries = entrypoints.getAsJsonArray(contract.getKey());
                if (entries == null || entries.isEmpty()) throw new AssertionError("Missing " + contract.getKey() + " entrypoint");
                for (var entry : entries) {
                    String name = entry.getAsString().replace('.', '/');
                    try (var input = ResourceChecks.class.getResourceAsStream("/" + name + ".class")) {
                        if (input == null) throw new AssertionError("Entrypoint class is not packaged: " + name);
                        var model = ClassFile.of().parse(input.readAllBytes());
                        if (model.interfaces().stream().noneMatch(type -> type.asInternalName().equals(contract.getValue()))) {
                            throw new AssertionError("Entrypoint does not implement " + contract.getValue() + ": " + name);
                        }
                    }
                }
            }
        }
        System.out.println("Fabric startup and Mod Menu entrypoint classes match their declared interfaces.");
    }
}
