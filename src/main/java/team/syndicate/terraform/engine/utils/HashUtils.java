package team.syndicate.terraform.engine.utils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class HashUtils {

    public static final String HMAC_SHA256_ALGORITHM = "HmacSHA256";
    private static final char[] HEX_CODE = "0123456789ABCDEF".toCharArray();

    private HashUtils() {
        throw new UnsupportedOperationException("Class is not designed for an instantiation");
    }

    public static byte[] hmac(final String algorithm, final String secret, final String payload)
            throws NoSuchAlgorithmException, InvalidKeyException {
        final SecretKeySpec secretKeySpec = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), algorithm);
        final Mac mac = Mac.getInstance(algorithm);
        mac.init(secretKeySpec);
        return mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
    }

    public static String hmacHex(final String algorithm, final String secret, final String payload) throws NoSuchAlgorithmException, InvalidKeyException {
        final byte[] hmac = hmac(algorithm, secret, payload);
        return HexFormat.of().formatHex(hmac);
    }

    private static String toHex(final byte[] data) {
        final StringBuilder builder = new StringBuilder(data.length * 2);
        for (byte b : data) {
            builder.append(HEX_CODE[(b >> 4) & 0xF]);
            builder.append(HEX_CODE[(b & 0xF)]);
        }
        return builder.toString();
    }
}
