package com.beyonders.core;

import com.beyonders.BeyondersPlugin;
import com.beyonders.util.Txt;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Pulls the newest release from GitHub into plugins/update/.
 * Paper swaps it in on the next restart.
 */
public final class Updater {

    private static final String PREFIX = "<#C9A8FF>&l✦ &f";

    private final BeyondersPlugin plugin;
    private final File currentJar;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    private final AtomicBoolean busy = new AtomicBoolean();

    /** Newest version seen on GitHub, if it is newer than the running one. */
    private volatile String available;
    /** Version already downloaded and waiting for a restart. */
    private volatile String staged;

    public Updater(BeyondersPlugin plugin, File currentJar) {
        this.plugin = plugin;
        this.currentJar = currentJar;
    }

    public String current() { return plugin.getPluginMeta().getVersion(); }

    private String repo() { return plugin.getConfig().getString("updater.repo", "Superdanielguy/Beyonders"); }

    /** Quiet check at startup: logs it and tells ops when they join. */
    public void checkOnStart() {
        if (!plugin.getConfig().getBoolean("updater.check-on-start", true)) return;
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                Release r = latest();
                if (r != null && newer(r.version, current())) {
                    available = r.version;
                    plugin.getLogger().info("Update available: v" + r.version + " (running v" + current() + "). Run /beyonder update, then restart.");
                }
            } catch (Exception e) {
                plugin.getLogger().warning("Could not check for updates: " + e.getMessage());
            }
        });
    }

    /** Tell ops on join that an update is waiting. */
    public void notifyJoin(Player p) {
        if (!p.hasPermission("beyonders.admin")) return;
        if (staged != null) msg(p, "&av" + staged + " &7is downloaded. &fRestart the server &7to apply it.");
        else if (available != null) msg(p, "&ev" + available + " &7is out &8· &fRun &e/beyonder update");
    }

    /** /beyonder update: download the newest release if it is newer. */
    public void update(CommandSender s, boolean force) {
        if (!busy.compareAndSet(false, true)) { msg(s, "&cAlready checking for an update."); return; }
        msg(s, "&7Checking GitHub for updates...");
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                Release r = latest();
                if (r == null) { reply(s, "&cNo releases found on GitHub yet."); return; }
                if (!force && !newer(r.version, current())) {
                    reply(s, "&a✔ Up to date &8· &7running &fv" + current());
                    return;
                }
                if (r.version.equals(staged)) {
                    reply(s, "&av" + r.version + " &7is already downloaded. &fRestart the server &7to apply it.");
                    return;
                }
                File folder = Bukkit.getUpdateFolderFile();
                if (!folder.exists() && !folder.mkdirs()) throw new IllegalStateException("cannot create " + folder);
                Path target = new File(folder, currentJar.getName()).toPath();
                Path tmp = target.resolveSibling(target.getFileName() + ".part");

                HttpRequest req = HttpRequest.newBuilder(URI.create(r.url))
                        .timeout(Duration.ofSeconds(60))
                        .header("User-Agent", "Beyonders-Updater")
                        .header("Accept", "application/octet-stream")
                        .build();
                HttpResponse<InputStream> res = http.send(req, HttpResponse.BodyHandlers.ofInputStream());
                if (res.statusCode() != 200) throw new IllegalStateException("download failed (HTTP " + res.statusCode() + ")");
                try (InputStream in = res.body()) {
                    Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
                }
                if (Files.size(tmp) < 10_000 || !isJar(tmp)) {
                    Files.deleteIfExists(tmp);
                    throw new IllegalStateException("downloaded file is not a valid jar");
                }
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
                staged = r.version;
                available = null;
                plugin.getLogger().info("Downloaded v" + r.version + " to " + target + ". Restart to apply.");
                reply(s, "&a✔ Downloaded v" + r.version + " &8· &7running &fv" + current() + " &8· &fRestart the server &7to apply it.");
            } catch (Exception e) {
                plugin.getLogger().warning("Update failed: " + e.getMessage());
                reply(s, "&c✘ Update failed: " + e.getMessage());
            } finally {
                busy.set(false);
            }
        });
    }

    // ------------------------------------------ GITHUB ------------------------------------------ //

    private record Release(String version, String url) {}

    private Release latest() throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create("https://api.github.com/repos/" + repo() + "/releases/latest"))
                .timeout(Duration.ofSeconds(15))
                .header("User-Agent", "Beyonders-Updater")
                .header("Accept", "application/vnd.github+json")
                .build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() == 404) return null;
        if (res.statusCode() != 200) throw new IllegalStateException("GitHub answered HTTP " + res.statusCode());
        JsonObject o = JsonParser.parseString(res.body()).getAsJsonObject();
        String tag = o.get("tag_name").getAsString();
        JsonArray assets = o.getAsJsonArray("assets");
        for (JsonElement el : assets) {
            JsonObject a = el.getAsJsonObject();
            String name = a.get("name").getAsString();
            if (name.endsWith(".jar")) return new Release(tag.startsWith("v") ? tag.substring(1) : tag, a.get("browser_download_url").getAsString());
        }
        throw new IllegalStateException("release " + tag + " has no jar attached");
    }

    private static boolean isJar(Path p) {
        try (InputStream in = Files.newInputStream(p)) {
            return in.read() == 'P' && in.read() == 'K';
        } catch (Exception e) {
            return false;
        }
    }

    /** True if a is a higher version than b ("1.0.12" > "1.0.9"). */
    static boolean newer(String a, String b) {
        String[] x = a.split("[.\\-]"), y = b.split("[.\\-]");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length ? num(x[i]) : 0, q = i < y.length ? num(y[i]) : 0;
            if (p != q) return p > q;
        }
        return false;
    }

    private static int num(String s) {
        try { return Integer.parseInt(s.replaceAll("\\D", "")); } catch (NumberFormatException e) { return 0; }
    }

    // ------------------------------------------ MESSAGES ------------------------------------------ //

    private void msg(CommandSender s, String m) { s.sendMessage(Txt.c(PREFIX + m)); }

    private void reply(CommandSender s, String m) {
        Bukkit.getScheduler().runTask(plugin, () -> msg(s, m));
    }
}
