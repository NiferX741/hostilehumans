package com.niferx.hostilehumans.client;

import com.niferx.hostilehumans.Config;
import com.niferx.hostilehumans.HostileHumans;
import com.niferx.hostilehumans.PlayerSkins;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.NativeImage;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class SkinCache {
    private static final Map<String, ResourceLocation> READY = new ConcurrentHashMap<String, ResourceLocation>();
    private static final Map<String, Boolean> SLIM = new ConcurrentHashMap<String, Boolean>();
    private static final Set<String> QUEUED = ConcurrentHashMap.newKeySet();
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "hostilehumans-skins");
        thread.setDaemon(true);
        return thread;
    });

    private SkinCache() {}

    public static void prefetchConfigured() {
        for (String name : Config.PLAYERS.get()) {
            if (PlayerSkins.valid(name)) {
                enqueue(name);
            }
        }
    }

    public static ResourceLocation resolve(String skinName, int entityId) {
        if (skinName == null || skinName.isEmpty() || skinName.startsWith("builtin:")) {
            return builtin(skinName == null || skinName.isEmpty() ? entityId : index(skinName, entityId));
        }
        String key = key(skinName);
        ResourceLocation ready = READY.get(key);
        if (ready != null) {
            return ready;
        }
        enqueue(skinName);
        return builtin(Math.floorMod(key.hashCode(), PlayerSkins.FALLBACKS));
    }

    public static boolean slim(String skinName) {
        if (skinName == null || skinName.isEmpty() || skinName.startsWith("builtin:")) {
            return false;
        }
        Boolean value = SLIM.get(key(skinName));
        return value != null && value;
    }

    private static void enqueue(String name) {
        if (!PlayerSkins.valid(name)) {
            return;
        }
        String key = key(name);
        if (READY.containsKey(key) || !QUEUED.add(key)) {
            return;
        }
        EXECUTOR.execute(() -> load(name, key));
    }

    private static void load(String name, String key) {
        try {
            byte[] bytes = readCache(key);
            if (bytes == null) {
                Thread.sleep(250L);
                bytes = download("https://minotar.net/skin/" + name);
                if (bytes == null) {
                    bytes = download("https://mc-heads.net/skin/" + name);
                }
                if (bytes != null) {
                    writeCache(key, bytes);
                }
            }
            if (bytes == null) {
                return;
            }
            byte[] png = bytes;
            Minecraft.getInstance().execute(() -> upload(key, png));
        } catch (Exception error) {
            HostileHumans.LOG.debug("Skin indisponible pour {}", name, error);
        }
    }

    private static void upload(String key, byte[] png) {
        try {
            NativeImage image = NativeImage.read(new ByteArrayInputStream(png));
            image = expand(image);
            boolean slim = detectSlim(image);
            ResourceLocation location = new ResourceLocation(HostileHumans.MODID, "skins/" + key);
            Minecraft.getInstance().getTextureManager().register(location, new DynamicTexture(image));
            SLIM.put(key, slim);
            READY.put(key, location);
        } catch (Exception error) {
            HostileHumans.LOG.debug("Skin illisible {}", key, error);
        }
    }

    private static NativeImage expand(NativeImage source) {
        if (source.getHeight() >= 64 && source.getWidth() >= 64) {
            return source;
        }
        NativeImage dest = new NativeImage(64, 64, true);
        int width = Math.min(source.getWidth(), 64);
        int height = Math.min(source.getHeight(), 32);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                dest.setPixelRGBA(x, y, source.getPixelRGBA(x, y));
            }
        }
        copy(source, dest, 0, 16, 16, 48, 16, 16);
        copy(source, dest, 40, 16, 32, 48, 16, 16);
        source.close();
        return dest;
    }

    private static void copy(NativeImage source, NativeImage dest, int sx, int sy, int dx, int dy, int w, int h) {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (sx + x < source.getWidth() && sy + y < source.getHeight()) {
                    dest.setPixelRGBA(dx + x, dy + y, source.getPixelRGBA(sx + x, sy + y));
                }
            }
        }
    }

    private static boolean detectSlim(NativeImage image) {
        if (image.getWidth() < 64 || image.getHeight() < 32) {
            return false;
        }
        int transparent = 0;
        int total = 0;
        int[] xs = {46, 47, 50, 51};
        for (int x : xs) {
            for (int y = 16; y < 20; y++) {
                total++;
                if ((image.getPixelRGBA(x, y) >>> 24) == 0) {
                    transparent++;
                }
            }
        }
        return transparent * 2 > total;
    }

    private static byte[] download(String address) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(address).openConnection();
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(8000);
            connection.setInstanceFollowRedirects(true);
            connection.setRequestProperty("User-Agent", "HostileHumans/1.0 Minecraft");
            if (connection.getResponseCode() != 200) {
                return null;
            }
            try (InputStream input = connection.getInputStream()) {
                byte[] bytes = readLimited(input, 256 * 1024);
                if (bytes.length < 8 || bytes[0] != (byte) 0x89 || bytes[1] != 0x50) {
                    return null;
                }
                return bytes;
            }
        } catch (Exception error) {
            return null;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static byte[] readLimited(InputStream input, int max) throws Exception {
        byte[] buffer = new byte[4096];
        int total = 0;
        java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream();
        int read;
        while ((read = input.read(buffer)) != -1) {
            total += read;
            if (total > max) {
                throw new IllegalStateException("skin too large");
            }
            output.write(buffer, 0, read);
        }
        return output.toByteArray();
    }

    private static Path cache(String key) {
        return FMLPaths.CONFIGDIR.get().resolve("hostilehumans").resolve("skincache").resolve(key + ".png");
    }

    private static byte[] readCache(String key) {
        try {
            Path path = cache(key);
            if (Files.isRegularFile(path)) {
                return Files.readAllBytes(path);
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static void writeCache(String key, byte[] bytes) {
        try {
            Path path = cache(key);
            Files.createDirectories(path.getParent());
            Files.write(path, bytes);
        } catch (Exception ignored) {
        }
    }

    private static ResourceLocation builtin(int index) {
        int safe = Math.floorMod(index, PlayerSkins.FALLBACKS);
        return new ResourceLocation(HostileHumans.MODID, "textures/entity/skin/skin_" + safe + ".png");
    }

    private static int index(String skinName, int entityId) {
        if (skinName != null && skinName.startsWith("builtin:")) {
            try {
                return Integer.parseInt(skinName.substring("builtin:".length()));
            } catch (NumberFormatException ignored) {
                return entityId;
            }
        }
        return entityId;
    }

    private static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
