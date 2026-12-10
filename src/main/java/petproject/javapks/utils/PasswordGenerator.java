package petproject.javapks.utils;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class PasswordGenerator {
    public static void main(String[] args) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        // Укажи пароль, который хочешь использовать
        String rawPassword = "admin123";

        // Генерируем хеш
        String encodedPassword = encoder.encode(rawPassword);

        System.out.println("=========================================");
        System.out.println("Пароль: " + rawPassword);
        System.out.println("Хеш для базы данных: " + encodedPassword);
        System.out.println("=========================================");

        // Проверка (для уверенности)
        boolean matches = encoder.matches(rawPassword, encodedPassword);
        System.out.println("Проверка хеша: " + matches);
    }
}