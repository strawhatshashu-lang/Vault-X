package com.vaultx;

import com.vaultx.security.SecureRandomService;
import com.vaultx.services.GeneratorService;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class GeneratorServiceTest {

    private final GeneratorService generatorService = new GeneratorService(new SecureRandomService());

    @Test
    void generatesRequestedLengthAndSelectedCharacterGroups() {
        GeneratorService.Options options = new GeneratorService.Options(24, true, true, true, true);
        char[] password = generatorService.generate(options);

        assertEquals(24, password.length);
        String s = new String(password);
        assertTrue(s.chars().anyMatch(Character::isUpperCase), "Should contain uppercase");
        assertTrue(s.chars().anyMatch(Character::isLowerCase), "Should contain lowercase");
        assertTrue(s.chars().anyMatch(Character::isDigit), "Should contain digit");
        assertTrue(s.chars().anyMatch(ch -> !Character.isLetterOrDigit(ch)), "Should contain special char");
    }

    @Test
    void generatesUniquePasswordsAcrossCalls() {
        GeneratorService.Options options = new GeneratorService.Options(16, true, true, true, false);
        Set<String> generated = new HashSet<>();
        for (int i = 0; i < 50; i++) {
            generated.add(new String(generatorService.generate(options)));
        }
        assertEquals(50, generated.size());
    }

    @Test
    void rejectsInvalidLengthsAndEmptyCharacterGroups() {
        assertThrows(IllegalArgumentException.class, () ->
                generatorService.generate(new GeneratorService.Options(8, true, true, true, true)));
        assertThrows(IllegalArgumentException.class, () ->
                generatorService.generate(new GeneratorService.Options(65, true, true, true, true)));
        assertThrows(IllegalArgumentException.class, () ->
                generatorService.generate(new GeneratorService.Options(16, false, false, false, false)));
    }
}
