package com.vaultx.services;

import com.vaultx.models.Credential;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Local heuristic password strength analyzer and vault health auditor.
 * Never transmits passwords to any external API during strength analysis.
 * Optional breach checking uses the Have I Been Pwned k-anonymity range API (5-char SHA-1 prefix only).
 */
public class PasswordService {

    public enum StrengthLevel {
        VERY_WEAK("Very Weak"),
        WEAK("Weak"),
        FAIR("Fair"),
        STRONG("Strong"),
        VERY_STRONG("Very Strong");

        private final String displayName;

        StrengthLevel(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public record PasswordAnalysis(
            int score,
            StrengthLevel level,
            double estimatedEntropyBits,
            String estimatedCrackTime,
            List<String> warnings,
            List<String> suggestions
    ) {
    }

    public record VaultHealthSummary(
            int totalCount,
            int strongCount,
            int weakCount,
            int reusedCount
    ) {
    }

    private static final Set<String> COMMON_WORDS = Set.of(
            "password", "passw0rd", "qwerty", "qwertyuiop", "admin", "administrator",
            "letmein", "welcome", "dragon", "baseball", "football", "iloveyou",
            "monkey", "sunshine", "princess", "master", "shadow", "superman",
            "trustno1", "starwars", "batman", "charlie", "donald", "ashley",
            "michael", "jessica", "jordan", "freedom", "mustang", "access",
            "secret", "vaultx", "changeme", "login", "pass", "test", "user",
            "root", "toor", "guest", "default", "abcdef", "abc123", "123456",
            "12345678", "123456789", "111111", "000000", "654321", "987654321"
    );

    private static final List<String> KEYBOARD_SEQUENCES = List.of(
            "qwertyuiop", "asdfghjkl", "zxcvbnm",
            "1234567890", "0987654321",
            "abcdefghijklmnopqrstuvwxyz"
    );

    private static final Pattern YEAR_PATTERN = Pattern.compile("(19|20)\\d{2}");

    public PasswordAnalysis analyze(char[] password) {
        if (password == null || password.length == 0) {
            return new PasswordAnalysis(
                    0,
                    StrengthLevel.VERY_WEAK,
                    0.0,
                    "Instant (estimate)",
                    List.of("No password entered."),
                    List.of("Enter a password of at least 12 characters.")
            );
        }

        String raw = new String(password);
        String lower = raw.toLowerCase(Locale.ROOT);
        String deLeet = normalizeLeet(lower);

        List<String> warnings = new ArrayList<>();
        List<String> suggestions = new ArrayList<>();

        boolean hasLower = false;
        boolean hasUpper = false;
        boolean hasDigit = false;
        boolean hasSpecial = false;

        for (char c : password) {
            if (Character.isLowerCase(c)) hasLower = true;
            else if (Character.isUpperCase(c)) hasUpper = true;
            else if (Character.isDigit(c)) hasDigit = true;
            else hasSpecial = true;
        }

        int poolSize = 0;
        if (hasLower) poolSize += 26;
        if (hasUpper) poolSize += 26;
        if (hasDigit) poolSize += 10;
        if (hasSpecial) poolSize += 32;
        if (poolSize == 0) poolSize = 26;

        // Effective length penalizes repeats and predictable sequences
        int length = password.length;
        int repeatPenalty = countRepeatedRuns(raw);
        int sequencePenalty = countSequentialRuns(lower);

        double effectiveLength = Math.max(1.0, length - (repeatPenalty * 0.6) - (sequencePenalty * 0.7));
        double entropyBits = effectiveLength * (Math.log(poolSize) / Math.log(2));

        // Base score from entropy (capped at 100)
        int score = (int) Math.round(Math.min(100.0, (entropyBits / 90.0) * 100.0));

        // Pattern checks
        if (length < 8) {
            score = Math.min(score, 25);
            warnings.add("Password is shorter than 8 characters.");
            suggestions.add("Use at least 12 characters for stronger protection.");
        } else if (length < 12) {
            score -= 10;
            warnings.add("Password is under 12 characters.");
            suggestions.add("Increase length to 12–16+ characters.");
        }

        if (COMMON_WORDS.contains(lower) || COMMON_WORDS.contains(deLeet)) {
            score = Math.min(score, 15);
            warnings.add("Matches a commonly used password.");
            suggestions.add("Avoid well-known passwords or simple character substitutions.");
        } else {
            for (String word : COMMON_WORDS) {
                if (word.length() >= 5 && (lower.contains(word) || deLeet.contains(word))) {
                    score -= 22;
                    warnings.add("Contains a common dictionary or breached password pattern (\"" + word + "\").");
                    suggestions.add("Replace predictable words with unrelated random words or characters.");
                    break;
                }
            }
        }

        if (repeatPenalty >= 2) {
            score -= 15;
            warnings.add("Contains repeated characters (e.g., \"aaa\" or \"111\").");
            suggestions.add("Avoid repeating the same character consecutively.");
        }

        if (sequencePenalty >= 1) {
            score -= 18;
            warnings.add("Contains sequential or keyboard-walk characters (e.g., \"abcd\", \"1234\", \"qwerty\").");
            suggestions.add("Avoid predictable keyboard or alphabetical sequences.");
        }

        if (YEAR_PATTERN.matcher(raw).find()) {
            score -= 8;
            warnings.add("Contains a calendar year pattern.");
            suggestions.add("Avoid dates or years that are easy to guess.");
        }

        int classCount = (hasLower ? 1 : 0) + (hasUpper ? 1 : 0) + (hasDigit ? 1 : 0) + (hasSpecial ? 1 : 0);
        if (classCount <= 1 && length < 16) {
            score -= 15;
            suggestions.add("Mix uppercase, lowercase, numbers, and symbols.");
        } else if (classCount == 2 && length < 14) {
            suggestions.add("Add numbers or special characters to increase character variety.");
        }

        score = Math.max(0, Math.min(100, score));
        StrengthLevel level = toStrengthLevel(score);
        String crackTime = estimateCrackTime(entropyBits, score);

        if (suggestions.isEmpty() && score >= 80) {
            suggestions.add("Strong password. Keep it unique to this account.");
        }

        return new PasswordAnalysis(score, level, entropyBits, crackTime, warnings, suggestions);
    }

    public VaultHealthSummary analyzeVaultHealth(List<Credential> credentials) {
        if (credentials == null || credentials.isEmpty()) {
            return new VaultHealthSummary(0, 0, 0, 0);
        }
        int strong = 0;
        int weak = 0;
        Map<String, Integer> frequency = new HashMap<>();

        for (Credential cred : credentials) {
            char[] pwd = cred.getPassword();
            PasswordAnalysis analysis = analyze(pwd);
            Arrays.fill(pwd, '\0');

            if (analysis.score() >= 70) {
                strong++;
            } else if (analysis.score() < 50) {
                weak++;
            }

            String key = cred.getPasswordAsString();
            frequency.merge(key, 1, Integer::sum);
        }

        int reused = 0;
        for (int count : frequency.values()) {
            if (count > 1) {
                reused += count;
            }
        }

        return new VaultHealthSummary(credentials.size(), strong, weak, reused);
    }

    /**
     * Opt-in Have I Been Pwned k-anonymity check.
     * Only sends the first 5 hex characters of the SHA-1 hash over HTTPS.
     *
     * @return number of times seen in known breaches, or 0 if not found.
     */
    public int checkBreachKAnonymity(char[] password) throws Exception {
        if (password == null || password.length == 0) {
            return 0;
        }
        CharBuffer cb = CharBuffer.wrap(password);
        ByteBuffer bb = StandardCharsets.UTF_8.encode(cb);
        byte[] bytes = new byte[bb.remaining()];
        bb.get(bytes);
        if (bb.hasArray()) {
            Arrays.fill(bb.array(), (byte) 0);
        }

        String sha1Hex;
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] digest = md.digest(bytes);
            StringBuilder hex = new StringBuilder(40);
            for (byte b : digest) {
                hex.append(String.format("%02X", b));
            }
            sha1Hex = hex.toString();
        } finally {
            Arrays.fill(bytes, (byte) 0);
        }

        String prefix = sha1Hex.substring(0, 5);
        String suffix = sha1Hex.substring(5);

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.pwnedpasswords.com/range/" + prefix))
                .timeout(Duration.ofSeconds(8))
                .header("User-Agent", "VaultX-Desktop-PasswordManager")
                .GET()
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IllegalStateException("HIBP API returned HTTP " + response.statusCode());
        }

        for (String line : response.body().split("\\R")) {
            int colon = line.indexOf(':');
            if (colon > 0 && line.substring(0, colon).trim().equalsIgnoreCase(suffix)) {
                return Integer.parseInt(line.substring(colon + 1).trim());
            }
        }
        return 0;
    }

    private StrengthLevel toStrengthLevel(int score) {
        if (score < 25) return StrengthLevel.VERY_WEAK;
        if (score < 50) return StrengthLevel.WEAK;
        if (score < 70) return StrengthLevel.FAIR;
        if (score < 85) return StrengthLevel.STRONG;
        return StrengthLevel.VERY_STRONG;
    }

    private String estimateCrackTime(double entropyBits, int score) {
        if (score < 20 || entropyBits < 28) return "Seconds (estimate)";
        if (entropyBits < 40) return "Minutes to hours (estimate)";
        if (entropyBits < 55) return "Days to months (estimate)";
        if (entropyBits < 72) return "Years (estimate)";
        return "Centuries+ (estimate)";
    }

    private int countRepeatedRuns(String s) {
        int penalties = 0;
        int run = 1;
        for (int i = 1; i < s.length(); i++) {
            if (s.charAt(i) == s.charAt(i - 1)) {
                run++;
                if (run >= 3) {
                    penalties++;
                }
            } else {
                run = 1;
            }
        }
        return penalties;
    }

    private int countSequentialRuns(String lower) {
        if (lower.length() < 3) return 0;
        int matches = 0;
        for (String seq : KEYBOARD_SEQUENCES) {
            String rev = new StringBuilder(seq).reverse().toString();
            for (int i = 0; i <= lower.length() - 3; i++) {
                String sub = lower.substring(i, i + 3);
                if (seq.contains(sub) || rev.contains(sub)) {
                    matches++;
                }
            }
        }
        return matches;
    }

    private String normalizeLeet(String lower) {
        return lower
                .replace('0', 'o')
                .replace('1', 'i')
                .replace('3', 'e')
                .replace('4', 'a')
                .replace('5', 's')
                .replace('7', 't')
                .replace('@', 'a')
                .replace('$', 's');
    }
}
