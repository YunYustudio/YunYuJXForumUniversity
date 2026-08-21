package yunyu.jxforum.common.security;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/** AES-256-GCM encryption for secrets persisted in system configuration. */
@Component
public class ConfigAesCipher {

    private static final String PREFIX = "ENC:v1:";
    private static final int IV_LENGTH = 12;
    private static final int TAG_BITS = 128;
    private final byte[] key;
    private final SecureRandom secureRandom = new SecureRandom();

    public ConfigAesCipher(@Value("${CONFIG_AES_KEY:}") String encodedKey) {
        if (!StringUtils.hasText(encodedKey)) {
            this.key = null;
            return;
        }
        byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(encodedKey.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("CONFIG_AES_KEY 必须是 Base64 编码的 32 字节密钥", e);
        }
        if (decoded.length != 32) {
            throw new IllegalStateException("CONFIG_AES_KEY 解码后必须恰好为 32 字节");
        }
        this.key = decoded;
    }

    public String encrypt(String plaintext) {
        if (!StringUtils.hasText(plaintext)) return plaintext;
        requireKey();
        try {
            byte[] iv = new byte[IV_LENGTH];
            secureRandom.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            byte[] payload = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, payload, 0, iv.length);
            System.arraycopy(encrypted, 0, payload, iv.length, encrypted.length);
            return PREFIX + Base64.getEncoder().encodeToString(payload);
        } catch (Exception e) {
            throw new IllegalStateException("系统配置密钥加密失败", e);
        }
    }

    public String decrypt(String ciphertext) {
        if (!StringUtils.hasText(ciphertext)) return ciphertext;
        if (!ciphertext.startsWith(PREFIX)) {
            throw new IllegalStateException("检测到未加密的系统配置密钥，请在管理后台重新保存该字段");
        }
        requireKey();
        try {
            byte[] payload = Base64.getDecoder().decode(ciphertext.substring(PREFIX.length()));
            if (payload.length <= IV_LENGTH) throw new IllegalArgumentException("密文长度无效");
            byte[] iv = java.util.Arrays.copyOfRange(payload, 0, IV_LENGTH);
            byte[] encrypted = java.util.Arrays.copyOfRange(payload, IV_LENGTH, payload.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(TAG_BITS, iv));
            return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("系统配置密钥解密失败，请检查 CONFIG_AES_KEY", e);
        }
    }

    public boolean isEncrypted(String value) {
        return StringUtils.hasText(value) && value.startsWith(PREFIX);
    }

    private void requireKey() {
        if (key == null) {
            throw new IllegalStateException("未配置 CONFIG_AES_KEY，禁止读写支付密钥");
        }
    }
}
