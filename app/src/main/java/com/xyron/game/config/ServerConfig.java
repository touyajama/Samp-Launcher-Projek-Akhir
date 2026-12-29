package com.xyron.game.config;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;
import android.util.Log;

import org.ini4j.Wini;

import java.io.File;
import java.io.IOException;

/**
 * Konfigurasi tunggal untuk Dedicated Server Launcher.
 * Ubah konstanta di bawah ini dari Termux / MT Manager sebelum build.
 */
public final class ServerConfig {
    private static final String TAG = "ServerConfig";

    // === UBAH KONFIGURASI SERVER, DISCORD & CDN DI SINI ===
    public static final String SERVER_NAME = "SA-MP Roleplay";
    public static final String SERVER_HOST = "51.38.205.167";
    public static final int SERVER_PORT = 16886;
    public static final String MANIFEST_URL = "https://raw.githubusercontent.com/tohbobo51/data-gta-base/main/manifest.json";
    public static final String DISCORD_URL = "https://discord.gg/7Ed5jHySM";
    // =======================================================

    public static final String UI_ENTRY_RELATIVE_PATH = "ui/index.html";
    public static final String SETTINGS_INI_RELATIVE_PATH = "SAMP/settings.ini";
    public static final String DEFAULT_NICKNAME = "Enter Name";

    public static final int CONNECT_TIMEOUT_MS = 15000;
    public static final int READ_TIMEOUT_MS = 30000;
    public static final int MAX_RETRY_ATTEMPTS = 3;
    public static final int DOWNLOAD_BUFFER_SIZE = 65536;

    private static final String PREFS_NAME = "samp_dedicated_prefs";
    private static final String KEY_NICKNAME = "nickname";
    private static final String KEY_MANIFEST_VERSION = "manifest_version";
    private static final String KEY_FPS_LIMIT = "fps_limit";
    private static final String KEY_SHOW_FPS = "show_fps";
    private static final String KEY_ANDROID_KB = "android_keyboard";
    private static final String KEY_AUTO_AIM = "auto_aim";
    private static final String KEY_VOICE_CHAT = "voice_chat";
    private static final String KEY_CUTOUT = "cutout";
    private static final String KEY_CHAT_LINES = "chat_lines";

    public static final class GameSettings {
        public int fpsLimit = 60;
        public boolean showFps = true;
        public boolean androidKeyboard = true;
        public boolean autoAim = false;
        public boolean voiceChat = true;
        public boolean cutout = true;
        public int chatMaxMessages = 9;
    }

    private ServerConfig() {
    }

    public static String getFormattedAddress() {
        return SERVER_HOST + ":" + SERVER_PORT;
    }

    public static String sanitizeNickname(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim().replaceAll("[^A-Za-z0-9_\\[\\]\\(\\)\\.$@=]", "");
        if (trimmed.length() > 24) {
            trimmed = trimmed.substring(0, 24);
        }
        return trimmed;
    }

    public static boolean isValidNickname(String nickname) {
        return nickname != null && nickname.length() >= 3 && nickname.length() <= 24;
    }

    public static String getSavedNickname(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String saved = sanitizeNickname(prefs.getString(KEY_NICKNAME, ""));
        return TextUtils.isEmpty(saved) ? DEFAULT_NICKNAME : saved;
    }

    public static void saveNickname(Context context, String nickname) {
        String clean = sanitizeNickname(nickname);
        if (TextUtils.isEmpty(clean)) {
            return;
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_NICKNAME, clean)
                .apply();
    }

    public static String getInstalledManifestVersion(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_MANIFEST_VERSION, "");
    }

    public static void saveInstalledManifestVersion(Context context, String version) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_MANIFEST_VERSION, version == null ? "" : version)
                .apply();
    }

    public static GameSettings loadGameSettings(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        GameSettings settings = new GameSettings();
        settings.fpsLimit = prefs.getInt(KEY_FPS_LIMIT, 120);
        settings.showFps = prefs.getBoolean(KEY_SHOW_FPS, true);
        settings.androidKeyboard = prefs.getBoolean(KEY_ANDROID_KB, true);
        settings.autoAim = prefs.getBoolean(KEY_AUTO_AIM, false);
        settings.voiceChat = prefs.getBoolean(KEY_VOICE_CHAT, true);
        settings.cutout = prefs.getBoolean(KEY_CUTOUT, true);
        settings.chatMaxMessages = prefs.getInt(KEY_CHAT_LINES, 15);

        File root = context.getExternalFilesDir(null);
        if (root != null) {
            File iniFile = new File(root, SETTINGS_INI_RELATIVE_PATH);
            if (iniFile.exists()) {
                try {
                    Wini wini = new Wini(iniFile);
                    String fps = wini.get("gui", "FPSLimit");
                    if (!TextUtils.isEmpty(fps)) {
                        settings.fpsLimit = clampFps(Integer.parseInt(fps.trim()));
                    }
                    String showFps = wini.get("gui", "fps");
                    if (!TextUtils.isEmpty(showFps)) {
                        settings.showFps = parseIniBool(showFps);
                    }
                    String kb = wini.get("gui", "androidkeyboard23123");
                    if (!TextUtils.isEmpty(kb)) {
                        settings.androidKeyboard = parseIniBool(kb);
                    }
                    String autoAim = wini.get("client", "autoaim");
                    if (!TextUtils.isEmpty(autoAim)) {
                        settings.autoAim = parseIniBool(autoAim);
                    }
                    String voice = wini.get("gui", "VoiceChatEnable");
                    if (!TextUtils.isEmpty(voice)) {
                        settings.voiceChat = parseIniBool(voice);
                    }
                    String cutout = wini.get("gui", "cutout");
                    if (!TextUtils.isEmpty(cutout)) {
                        settings.cutout = parseIniBool(cutout);
                    }
                    String chatLines = wini.get("gui", "ChatMaxMessages");
                    if (!TextUtils.isEmpty(chatLines)) {
                        settings.chatMaxMessages = Math.max(5, Math.min(15, Integer.parseInt(chatLines.trim())));
                    }
                } catch (Exception e) {
                    Log.w(TAG, "Gagal membaca settings.ini, memakai nilai tersimpan", e);
                }
            }
        }
        return settings;
    }

    public static boolean saveGameSettings(Context context, GameSettings settings) {
        if (settings == null) {
            return false;
        }
        int safeFps = clampFps(settings.fpsLimit);
        int safeChat = Math.max(5, Math.min(15, settings.chatMaxMessages));
        settings.fpsLimit = safeFps;
        settings.chatMaxMessages = safeChat;

        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_FPS_LIMIT, safeFps)
                .putBoolean(KEY_SHOW_FPS, settings.showFps)
                .putBoolean(KEY_ANDROID_KB, settings.androidKeyboard)
                .putBoolean(KEY_AUTO_AIM, settings.autoAim)
                .putBoolean(KEY_VOICE_CHAT, settings.voiceChat)
                .putBoolean(KEY_CUTOUT, settings.cutout)
                .putInt(KEY_CHAT_LINES, safeChat)
                .apply();

        File iniFile = ensureSettingsIni(context);
        if (iniFile == null) {
            return false;
        }
        try {
            Wini wini = new Wini(iniFile);
            wini.put("client", "host", SERVER_HOST);
            wini.put("client", "port", String.valueOf(SERVER_PORT));
            wini.put("client", "autoaim", settings.autoAim ? "1" : "0");
            wini.put("gui", "FPSLimit", String.valueOf(safeFps));
            wini.put("gui", "fps", settings.showFps ? "1" : "0");
            wini.put("gui", "androidkeyboard", settings.androidKeyboard ? "1" : "0");
            wini.put("gui", "androidkeyboard23123", settings.androidKeyboard ? "1" : "0");
            wini.put("gui", "VoiceChatEnable", settings.voiceChat ? "1" : "0");
            wini.put("gui", "cutout", settings.cutout ? "1" : "0");
            wini.put("gui", "ChatMaxMessages", String.valueOf(safeChat));
            wini.store();
            return true;
        } catch (IOException e) {
            Log.e(TAG, "Gagal menyimpan pengaturan ke settings.ini", e);
            return false;
        }
    }

    /**
     * Mengunci host, port, dan nickname langsung ke SAMP/settings.ini sebelum game dibuka.
     */
    public static boolean applyLockedServerToIni(Context context, String nickname) {
        File iniFile = ensureSettingsIni(context);
        if (iniFile == null) {
            return false;
        }
        try {
            Wini wini = new Wini(iniFile);
            wini.put("client", "host", SERVER_HOST);
            wini.put("client", "port", String.valueOf(SERVER_PORT));
            String cleanNick = sanitizeNickname(nickname);
            if (!TextUtils.isEmpty(cleanNick)) {
                wini.put("client", "name", cleanNick);
            }
            GameSettings settings = loadGameSettings(context);
            wini.put("client", "autoaim", settings.autoAim ? "1" : "0");
            wini.put("gui", "FPSLimit", String.valueOf(clampFps(settings.fpsLimit)));
            wini.put("gui", "fps", settings.showFps ? "1" : "0");
            wini.put("gui", "androidkeyboard", settings.androidKeyboard ? "1" : "0");
            wini.put("gui", "androidkeyboard23123", settings.androidKeyboard ? "1" : "0");
            wini.put("gui", "VoiceChatEnable", settings.voiceChat ? "1" : "0");
            wini.put("gui", "cutout", settings.cutout ? "1" : "0");
            wini.put("gui", "ChatMaxMessages", String.valueOf(Math.max(5, Math.min(15, settings.chatMaxMessages))));
            wini.store();
            return true;
        } catch (IOException e) {
            Log.e(TAG, "Gagal menulis settings.ini", e);
            return false;
        }
    }

    private static File ensureSettingsIni(Context context) {
        File root = context.getExternalFilesDir(null);
        if (root == null) {
            Log.e(TAG, "External files dir null");
            return null;
        }
        File iniFile = new File(root, SETTINGS_INI_RELATIVE_PATH);
        File parent = iniFile.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            Log.e(TAG, "Gagal membuat folder SAMP/");
            return null;
        }
        try {
            if (!iniFile.exists() && !iniFile.createNewFile()) {
                Log.e(TAG, "Gagal membuat settings.ini");
                return null;
            }
            return iniFile;
        } catch (IOException e) {
            Log.e(TAG, "Gagal membuat settings.ini", e);
            return null;
        }
    }

    private static int clampFps(int fps) {
        if (fps <= 30) return 30;
        if (fps <= 60) return 60;
        if (fps <= 90) return 90;
        return 120;
    }

    private static boolean parseIniBool(String raw) {
        String s = raw.trim().toLowerCase();
        return "1".equals(s) || "true".equals(s) || "yes".equals(s) || "on".equals(s);
    }
}
