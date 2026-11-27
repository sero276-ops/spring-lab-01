package kz.iitu.springlab.security;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Lab 10, task 2.2: generates the BCrypt hashes pasted into V5__security.sql.
 * Run it twice (green arrow next to main) and compare: the same password gives a
 * different hash every time, because every hash gets its own random salt.
 */
public class PasswordHashGenerator {

    public static void main(String[] args) {
        var encoder = new BCryptPasswordEncoder();   // cost 10 by default -> "$2a$10$..."

        String first = encoder.encode("user123");
        String second = encoder.encode("user123");

        System.out.println("user123  -> " + first);
        System.out.println("user123  -> " + second + "   (same password again)");
        System.out.println("admin123 -> " + encoder.encode("admin123"));
        System.out.println();
        System.out.println("identical hashes?     " + first.equals(second));
        System.out.println("both match user123?   " + (encoder.matches("user123", first)
                && encoder.matches("user123", second)));
        System.out.println("hash length:          " + first.length());
    }
}
