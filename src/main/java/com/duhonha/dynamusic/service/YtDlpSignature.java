package com.duhonha.dynamusic.service;

import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;

final class YtDlpSignature {

    static final String PUBLIC_KEY_BASE64 = "MIICIjANBgkqhkiG9w0BAQEFAAOCAg8AMIICCgKCAgEA9Kxfc4xjwLdLYZbeQtXm83HAFV+zW9b/nqkI5PlhGXUxE1QoN1gDOZ4AK5R3Zv32as1IDvqQGKwetBinoO331A3/ktFxShGXXkS2HgGqqioUom1WpQ47zgTs7bt1utOxyxE0AKgO8Ez7iLdlqpqS+tDSHMq9uy8apoHTd5jb2doizvmz9Jykfwvj4BPR+MrcsA2tdszMej5mQp1Tjjrul2RBZnVMcXUPXxQ6nfS3ASmNiwznEmKNbGmNGFomVh7c1aGbtZDs450uRY6v8gRySyJgx+6TcR5u7Pz52rq6ZkBbQxa7pLftpYQ56SlJhq/yP9yB6h/1/vZz6EuLoqkOR6W5QfASvuFn6WohIO+S577jj32SDymMl2v9AO0KIzMIDqw/PKM0/lQpCpJCfoo12e4BzY5nAWlHSiu3wyBDmCOty8nOkFpBkE4oBX30lF1hwwjvWlzYT93o6hVoBjLQlLK25HCZFrlmO6uQEcv9OR20jNyuA1PXqrZ8ZoldVkPJ17iPSYCUEb4eT05J8uS7cas3Jqr1jvU4xwW67NeATxDvX3F8Si/whQW81w0r7wIAK3aqpTKJ3EP8onE5Xy+qsyfBChYqlteEDE3QJ+krrmU6HVwk4iJ8KE+1o47hTyinb3x9Rj+G56nc058y8QkgyBLX8nz7CF/vRiOyZJP82Y0CAwEAAQ==";

    private static final int BINARY_DOCUMENT = 0x00;
    private static final int RSA = 1;
    private static final Map<Integer, String> HASHES = Map.of(
            8, "SHA256withRSA",
            9, "SHA384withRSA",
            10, "SHA512withRSA");

    private YtDlpSignature() {}

    static RSAPublicKey embeddedKey() {
        try {
            byte[] der = Base64.getDecoder().decode(PUBLIC_KEY_BASE64);
            return (RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(der));
        } catch (GeneralSecurityException | IllegalArgumentException | ClassCastException e) {
            throw new IllegalStateException("embedded yt-dlp key is invalid", e);
        }
    }

    static boolean verify(byte[] data, byte[] detachedSignature) {
        return verify(data, detachedSignature, embeddedKey());
    }

    static boolean verify(byte[] data, byte[] detachedSignature, RSAPublicKey key) {
        if (data == null || detachedSignature == null || key == null) return false;
        Optional<PgpSignaturePacket> parsed = PgpSignaturePacket.parse(detachedSignature);
        if (parsed.isEmpty()) return false;
        PgpSignaturePacket packet = parsed.get();
        String algorithm = HASHES.get(packet.hashAlgorithm());
        if (packet.signatureType() != BINARY_DOCUMENT || packet.publicKeyAlgorithm() != RSA || algorithm == null) {
            return false;
        }
        try {
            Signature s = Signature.getInstance(algorithm);
            s.initVerify(key);
            s.update(data);
            s.update(packet.hashedPortion());
            s.update(trailer(packet.hashedPortion().length));
            return s.verify(padded(packet.signatureValue(), key.getModulus()));
        } catch (GeneralSecurityException | RuntimeException e) {
            return false;
        }
    }

    private static byte[] trailer(int hashedLength) {
        return ByteBuffer.allocate(6).put((byte) 0x04).put((byte) 0xff).putInt(hashedLength).array();
    }

    private static byte[] padded(byte[] value, BigInteger modulus) {
        int size = (modulus.bitLength() + 7) / 8;
        if (value.length >= size) return value;
        byte[] out = new byte[size];
        System.arraycopy(value, 0, out, size - value.length, value.length);
        return out;
    }
}
