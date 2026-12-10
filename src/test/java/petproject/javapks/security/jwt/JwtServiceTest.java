package petproject.javapks.security.jwt;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import petproject.javapks.dto.response.jwt.JwtTokenResponse;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class JwtServiceTest {

        private static final long ACCESS_MS = 900_000L;
        private static final long REFRESH_MS = 86_400_000L;

        private JwtService serviceWithSecret(String secret) {
                JwtService service = new JwtService(mock(TokenBlacklistService.class));
                ReflectionTestUtils.setField(service, "secret", secret);
                ReflectionTestUtils.setField(service, "accessExpiration", ACCESS_MS);
                ReflectionTestUtils.setField(service, "refreshExpiration", REFRESH_MS);
                return service;
        }

        // Issue #28: сырой текст с символами вне base64-алфавита ('!', '@')
        // раньше падал DecodingException «Illegal base64 character» на каждом выпуске токена
        @Test
        void generateToken_worksWithRawTextSecretContainingNonBase64Characters() {
                JwtService service = serviceWithSecret("raw-secret-with-!-and-@-chars-0123456789");

                JwtTokenResponse tokens = service.generateToken("admin@example.com");

                assertNotNull(tokens.accessToken());
                assertNotNull(tokens.refreshToken());
        }

        // Issue #28: значение из .env.example («secret», 6 байт) раньше падало
        // WeakKeyException от Keys.hmacShaKeyFor
        @Test
        void generateToken_worksWithShortSecretFromEnvExample() {
                JwtService service = serviceWithSecret("secret");

                JwtTokenResponse tokens = service.generateToken("admin@example.com");

                assertNotNull(tokens.accessToken());
                assertNotNull(tokens.refreshToken());
        }

        // base64url-секрет (содержит '-' и '_') не должен попадать в raw-байты
        @Test
        void generateToken_worksWithBase64UrlEncodedSecret() {
                JwtService service = serviceWithSecret("aB-cDeF_gHiJkLmNoPqRsTuVwXyZ0123456789-_abc");

                JwtTokenResponse tokens = service.generateToken("admin@example.com");

                assertNotNull(tokens.accessToken());
                assertNotNull(tokens.refreshToken());
        }

        // Обратная совместимость: для валидного standard base64 секретом остаются
        // именно ДЕКОДИРОВАННЫЕ байты (как до фикса) — иначе существующие выпущенные
        // токены перестали бы проверяться
        @Test
        void signingKeyForValidBase64SecretIsTheDecodedBytes() {
                byte[] expectedKeyBytes = "test-signing-key-material-of-48-bytes-0123456789"
                        .getBytes(StandardCharsets.UTF_8);
                String secret = Base64.getEncoder().encodeToString(expectedKeyBytes);
                JwtService service = serviceWithSecret(secret);

                String accessToken = service.generateToken("admin@example.com").accessToken();

                // подпись проверяется ключом из декодированных байт
                assertDoesNotThrow(() ->
                        Jwts.parser().verifyWith(Keys.hmacShaKeyFor(expectedKeyBytes)).build()
                                .parseSignedClaims(accessToken));
        }

        // Выпущенные токены должны проходить собственную валидацию сервиса
        @Test
        void issuedTokensRoundTripThroughOwnValidation() {
                JwtService service = serviceWithSecret("raw-secret-with-!-and-@-chars-0123456789");

                JwtTokenResponse tokens = service.generateToken("admin@example.com");

                assertTrue(service.validateToken(tokens.accessToken()));
                assertTrue(service.validateToken(tokens.refreshToken()));
                assertEquals("admin@example.com", service.extractUsername(tokens.accessToken()));
                assertTrue(service.isAccessToken(tokens.accessToken()));
                assertTrue(service.isRefreshToken(tokens.refreshToken()));
        }
}
