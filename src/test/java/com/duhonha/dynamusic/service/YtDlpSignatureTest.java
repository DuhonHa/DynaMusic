package com.duhonha.dynamusic.service;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class YtDlpSignatureTest {

    private static byte[] resource(String name) throws IOException {
        try (InputStream in = YtDlpSignatureTest.class.getResourceAsStream("/ytdlp/" + name)) {
            if (in == null) throw new IOException("missing test resource " + name);
            return in.readAllBytes();
        }
    }

    private static byte[] sums() throws IOException {
        return resource("SHA2-256SUMS");
    }

    private static byte[] signature() throws IOException {
        return resource("SHA2-256SUMS.sig");
    }

    @Test
    void embeddedKeyIsTheFourKilobitRsaKeyOfYtDlp() {
        assertEquals(4096, YtDlpSignature.embeddedKey().getModulus().bitLength());
    }

    @Test
    void acceptsTheChecksumsPublishedAndSignedByYtDlp() throws IOException {
        assertTrue(YtDlpSignature.verify(sums(), signature()));
    }

    @Test
    void rejectsChecksumsChangedAfterSigning() throws IOException {
        byte[] tampered = sums();
        tampered[0] = (byte) (tampered[0] == 'a' ? 'b' : 'a');
        assertFalse(YtDlpSignature.verify(tampered, signature()));
    }

    @Test
    void rejectsAChecksumFileWithAnExtraLine() throws IOException {
        byte[] extra = (new String(sums(), StandardCharsets.UTF_8) + "0".repeat(64) + "  yt-dlp.exe\n")
                .getBytes(StandardCharsets.UTF_8);
        assertFalse(YtDlpSignature.verify(extra, signature()));
    }

    @Test
    void rejectsACorruptedSignature() throws IOException {
        byte[] broken = signature();
        broken[broken.length - 1] ^= 0x01;
        assertFalse(YtDlpSignature.verify(sums(), broken));
    }

    @Test
    void rejectsATruncatedOrEmptySignature() throws IOException {
        assertFalse(YtDlpSignature.verify(sums(), Arrays.copyOf(signature(), 40)));
        assertFalse(YtDlpSignature.verify(sums(), new byte[0]));
        assertFalse(YtDlpSignature.verify(sums(), null));
    }

    @Test
    void rejectsTheRightSignatureCheckedAgainstAnotherKey() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair other = generator.generateKeyPair();
        assertFalse(YtDlpSignature.verify(sums(), signature(), (RSAPublicKey) other.getPublic()));
    }

    @Test
    void signedSumsReturnsTheTextOnlyWhenTheSignatureHolds() throws IOException {
        assertTrue(YtDlpManager.signedSums(sums(), signature()).contains("yt-dlp.exe"));
        byte[] tampered = sums();
        tampered[0] = (byte) (tampered[0] == 'a' ? 'b' : 'a');
        IOException error = assertThrows(IOException.class, () -> YtDlpManager.signedSums(tampered, signature()));
        assertEquals(YtDlpManager.VERIFY_FAILED, error.getMessage());
    }
}
