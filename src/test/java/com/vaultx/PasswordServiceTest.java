package com.vaultx;

import com.vaultx.models.Credential;
import com.vaultx.services.PasswordService;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PasswordServiceTest {

    private final PasswordService passwordService = new PasswordService();

    @Test
    void detectsCommonAndSequentialWeakPasswords() {
        PasswordService.PasswordAnalysis common = passwordService.analyze("password123".toCharArray());
        assertTrue(common.score() < 40, "Common password should score low");
        assertFalse(common.warnings().isEmpty());

        PasswordService.PasswordAnalysis seq = passwordService.analyze("Abcd1234!".toCharArray());
        assertTrue(seq.warnings().stream().anyMatch(w -> w.toLowerCase().contains("sequential")));
    }

    @Test
    void detectsRepeatedCharacters() {
        PasswordService.PasswordAnalysis repeated = passwordService.analyze("aaaaBBBB1111!!!!".toCharArray());
        assertTrue(repeated.warnings().stream().anyMatch(w -> w.toLowerCase().contains("repeated")));
    }

    @Test
    void scoresHighEntropyDummyPasswordAsStrong() {
        PasswordService.PasswordAnalysis strong =
                passwordService.analyze("k9#Xm2!qL7$vP4@nR8&wZ3".toCharArray());
        assertTrue(strong.score() >= 75, "High-entropy random password should score strong");
        assertTrue(strong.estimatedEntropyBits() > 70.0);
    }

    @Test
    void summarizesVaultHealthIncludingReusedPasswords() {
        Instant now = Instant.now();
        Credential c1 = new Credential(1, "SiteA", "https://a.example.com", "user1",
                "weak123".toCharArray(), "", "General", now, now);
        Credential c2 = new Credential(2, "SiteB", "https://b.example.com", "user2",
                "weak123".toCharArray(), "", "General", now, now);
        Credential c3 = new Credential(3, "SiteC", "https://c.example.com", "user3",
                "k9#Xm2!qL7$vP4@nR8&wZ3".toCharArray(), "", "Work", now, now);

        PasswordService.VaultHealthSummary summary = passwordService.analyzeVaultHealth(List.of(c1, c2, c3));
        assertEquals(3, summary.totalCount());
        assertEquals(1, summary.strongCount());
        assertEquals(2, summary.weakCount());
        assertEquals(2, summary.reusedCount());
    }
}
