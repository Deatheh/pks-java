package petproject.javapks.exception;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.io.DecodingException;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.WeakKeyException;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import javax.crypto.SecretKey;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

        private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

        private HttpServletRequest request(String uri) {
                HttpServletRequest request = mock(HttpServletRequest.class);
                when(request.getRequestURI()).thenReturn(uri);
                return request;
        }

        @Test
        void handleStoredFileNotFoundReturns404() {
                StoredFileNotFoundException ex = new StoredFileNotFoundException("File not found: 123");

                ResponseEntity<ErrorResponse> response = handler.handleStoredFileNotFound(ex, request("/api/v1/file/123"));

                assertEquals(404, response.getStatusCode().value());
                assertEquals("File not found: 123", response.getBody().message());
                assertEquals(404, response.getBody().status());
        }

        @Test
        void handleStorageReturns500() {
                StorageException ex = new StorageException("Failed to delete file");

                ResponseEntity<ErrorResponse> response = handler.handleStorage(ex, request("/api/v1/file/123"));

                assertEquals(500, response.getStatusCode().value());
                assertEquals("Failed to delete file", response.getBody().message());
                assertEquals(500, response.getBody().status());
        }

        // Issue #28: ошибка конфигурации ключа при выпуске токена — серверная проблема,
        // а не ошибка аутентификации: 500 без сырого текста исключения
        @Test
        void handleJwtDecodingFailureReturns500WithoutRawMessage() {
                DecodingException ex = new DecodingException("Illegal base64 character: '-'");

                ResponseEntity<ErrorResponse> response = handler.handleJwt(ex, request("/api/v1/auth/login"));

                assertEquals(500, response.getStatusCode().value());
                assertEquals("Internal server error", response.getBody().message());
                assertEquals(500, response.getBody().status());
        }

        @Test
        void handleJwtWeakKeyFailureReturns500WithoutRawMessage() {
                WeakKeyException ex = new WeakKeyException("The specified key byte array is 32 bits");

                ResponseEntity<ErrorResponse> response = handler.handleJwt(ex, request("/api/v1/auth/login"));

                assertEquals(500, response.getStatusCode().value());
                assertEquals("Internal server error", response.getBody().message());
                assertEquals(500, response.getBody().status());
        }

        // Битый клиентский токен — 401 с нейтральным текстом вместо деталей реализации
        @Test
        void handleJwtMalformedTokenReturns401NeutralMessage() {
                MalformedJwtException ex = new MalformedJwtException("JWT strings must contain exactly 2 period characters");

                ResponseEntity<ErrorResponse> response = handler.handleJwt(ex, request("/api/v1/auth/refresh"));

                assertEquals(401, response.getStatusCode().value());
                assertEquals("Invalid token", response.getBody().message());
                assertEquals(401, response.getBody().status());
        }

        @Test
        void handleJwtExpiredTokenReturns401TokenExpired() {
                SecretKey key = Keys.hmacShaKeyFor(new byte[32]);
                String expired = Jwts.builder()
                        .subject("user")
                        .expiration(new Date(System.currentTimeMillis() - 1000))
                        .signWith(key)
                        .compact();
                ExpiredJwtException ex = assertThrows(ExpiredJwtException.class,
                        () -> Jwts.parser().verifyWith(key).build().parseSignedClaims(expired));

                ResponseEntity<ErrorResponse> response = handler.handleJwt(ex, request("/api/v1/auth/refresh"));

                assertEquals(401, response.getStatusCode().value());
                assertEquals("Token expired", response.getBody().message());
                assertEquals(401, response.getBody().status());
        }
}
