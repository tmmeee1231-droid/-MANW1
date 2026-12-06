package com.manw.shadowcontrol;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.ByteBuffer;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

final class DeviceCredentialStore {
    private static final String STORE = "manw_secure";
    private static final String ALIAS = "MANW_DEVICE_TOKEN_AES";

    private DeviceCredentialStore() {}

    static void save(Context context, String token) throws Exception {
        SecretKey key = getOrCreateKey();
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key);
        byte[] encrypted = cipher.doFinal(token.getBytes("UTF-8"));
        ByteBuffer payload = ByteBuffer.allocate(4 + cipher.getIV().length + encrypted.length);
        payload.putInt(cipher.getIV().length);
        payload.put(cipher.getIV());
        payload.put(encrypted);
        String encoded = Base64.encodeToString(payload.array(), Base64.NO_WRAP);
        prefs(context).edit().putString("device_token", encoded).apply();
    }

    static String load(Context context) throws Exception {
        String encoded = prefs(context).getString("device_token", null);
        if (encoded == null) return null;
        byte[] payload = Base64.decode(encoded, Base64.NO_WRAP);
        ByteBuffer buffer = ByteBuffer.wrap(payload);
        int ivLength = buffer.getInt();
        if (ivLength < 12 || ivLength > 16 || buffer.remaining() <= ivLength) {
            throw new IllegalStateException("Invalid encrypted token");
        }
        byte[] iv = new byte[ivLength];
        buffer.get(iv);
        byte[] encrypted = new byte[buffer.remaining()];
        buffer.get(encrypted);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), new GCMParameterSpec(128, iv));
        return new String(cipher.doFinal(encrypted), "UTF-8");
    }

    static void saveBotToken(Context context, String token) throws Exception {
        saveEncryptedValue(context, "telegram_bot_token", token);
    }

    static String loadBotToken(Context context) throws Exception {
        return loadEncryptedValue(context, "telegram_bot_token");
    }

    private static void saveEncryptedValue(Context context, String preferenceKey, String value)
            throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey());
        byte[] encrypted = cipher.doFinal(value.getBytes("UTF-8"));
        ByteBuffer payload = ByteBuffer.allocate(4 + cipher.getIV().length + encrypted.length);
        payload.putInt(cipher.getIV().length);
        payload.put(cipher.getIV());
        payload.put(encrypted);
        prefs(context).edit().putString(preferenceKey,
                Base64.encodeToString(payload.array(), Base64.NO_WRAP)).apply();
    }

    private static String loadEncryptedValue(Context context, String preferenceKey)
            throws Exception {
        String encoded = prefs(context).getString(preferenceKey, null);
        if (encoded == null) return null;
        byte[] payload = Base64.decode(encoded, Base64.NO_WRAP);
        ByteBuffer buffer = ByteBuffer.wrap(payload);
        int ivLength = buffer.getInt();
        if (ivLength < 12 || ivLength > 16 || buffer.remaining() <= ivLength) {
            throw new IllegalStateException("Invalid encrypted value");
        }
        byte[] iv = new byte[ivLength];
        buffer.get(iv);
        byte[] encrypted = new byte[buffer.remaining()];
        buffer.get(encrypted);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), new GCMParameterSpec(128, iv));
        return new String(cipher.doFinal(encrypted), "UTF-8");
    }

    static void clear(Context context) {
        prefs(context).edit().remove("device_token").remove("device_id").remove("telegram_bot_token").apply();
    }

    static void saveDeviceId(Context context, String id) {
        prefs(context).edit().putString("device_id", id).apply();
    }

    static String deviceId(Context context) {
        return prefs(context).getString("device_id", null);
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(STORE, Context.MODE_PRIVATE);
    }

    private static SecretKey getOrCreateKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
        keyStore.load(null);
        if (keyStore.containsAlias(ALIAS)) {
            return ((SecretKey) keyStore.getKey(ALIAS, null));
        }
        KeyGenerator generator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build());
        return generator.generateKey();
    }
}
