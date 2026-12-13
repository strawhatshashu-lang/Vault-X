package com.vaultx.services;

import com.vaultx.security.SecureRandomService;

import java.util.ArrayList;
import java.util.List;

/**
 * Generates cryptographically random passwords using {@link SecureRandomService}
 * without modulo bias.
 */
public class GeneratorService {

    public static final int MIN_LENGTH = 12;
    public static final int MAX_LENGTH = 64;

    private static final String UPPERCASE = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String LOWERCASE = "abcdefghijklmnopqrstuvwxyz";
    private static final String NUMBERS = "0123456789";
    private static final String SPECIAL = "!@#$%^&*()-_=+[]{}|;:,.<>?/~";

    private final SecureRandomService randomService;

    public GeneratorService(SecureRandomService randomService) {
        this.randomService = randomService;
    }

    public record Options(int length, boolean uppercase, boolean lowercase, boolean numbers, boolean special) {
    }

    public char[] generate(Options options) {
        if (options == null) {
            throw new IllegalArgumentException("Generator options must not be null");
        }
        if (options.length() < MIN_LENGTH || options.length() > MAX_LENGTH) {
            throw new IllegalArgumentException(
                    "Password length must be between " + MIN_LENGTH + " and " + MAX_LENGTH);
        }

        List<String> enabledGroups = new ArrayList<>();
        StringBuilder pool = new StringBuilder();

        if (options.uppercase()) {
            enabledGroups.add(UPPERCASE);
            pool.append(UPPERCASE);
        }
        if (options.lowercase()) {
            enabledGroups.add(LOWERCASE);
            pool.append(LOWERCASE);
        }
        if (options.numbers()) {
            enabledGroups.add(NUMBERS);
            pool.append(NUMBERS);
        }
        if (options.special()) {
            enabledGroups.add(SPECIAL);
            pool.append(SPECIAL);
        }

        if (enabledGroups.isEmpty()) {
            throw new IllegalArgumentException("At least one character group must be selected");
        }

        char[] result = new char[options.length()];
        int index = 0;

        // Guarantee at least one character from each selected group
        for (String group : enabledGroups) {
            result[index++] = group.charAt(randomService.nextIntUnbiased(group.length()));
        }

        String combinedPool = pool.toString();
        while (index < options.length()) {
            result[index++] = combinedPool.charAt(randomService.nextIntUnbiased(combinedPool.length()));
        }

        // Fisher-Yates shuffle using unbiased SecureRandom selection
        for (int i = result.length - 1; i > 0; i--) {
            int j = randomService.nextIntUnbiased(i + 1);
            char tmp = result[i];
            result[i] = result[j];
            result[j] = tmp;
        }

        return result;
    }
}
