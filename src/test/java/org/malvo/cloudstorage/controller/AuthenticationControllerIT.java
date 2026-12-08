package org.malvo.cloudstorage.controller;

import io.minio.ListObjectsArgs;
import io.minio.MinioClient;
import io.minio.RemoveObjectArgs;
import io.minio.Result;
import io.minio.errors.MinioException;
import io.minio.messages.Item;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.malvo.cloudstorage.config.SecurityConfig;
import org.malvo.cloudstorage.dto.ErrorDto;
import org.malvo.cloudstorage.dto.RequestUserDto;
import org.malvo.cloudstorage.dto.UsernameResponseDto;
import org.malvo.cloudstorage.exception.RestAuthenticationEntryPoint;
import org.malvo.cloudstorage.service.UserService;
import org.malvo.cloudstorage.testcontainers.MinioTestContainer;
import org.malvo.cloudstorage.testcontainers.PostgresTestContainer;
import org.malvo.cloudstorage.testcontainers.RedisTestContainer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.session.Session;
import org.springframework.session.data.redis.RedisSessionRepository;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.malvo.cloudstorage.exception.ErrorMessages.*;


@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@Import({SecurityConfig.class, RestAuthenticationEntryPoint.class,
        RedisTestContainer.class, PostgresTestContainer.class,
        MinioTestContainer.class})
public class AuthenticationControllerIT {

    @Autowired
    TestRestTemplate rest;
    @Autowired
    UserService userService;
    @Autowired
    RedisSessionRepository sessionRepo;
    @Autowired
    StringRedisTemplate redisTemplate;
    @Autowired
    JdbcTemplate jdbcTemplate;
    @Autowired
    MinioClient minioClient;
    ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    public void setUp() {
        assert redisTemplate.getConnectionFactory() != null;
        redisTemplate.getConnectionFactory().getConnection().serverCommands().flushAll();
        jdbcTemplate.execute("TRUNCATE TABLE users RESTART IDENTITY CASCADE");
        String bucket = "user-files";
        Iterable<Result<Item>> results = minioClient.listObjects(
                ListObjectsArgs.builder()
                        .bucket(bucket)
                        .prefix("")
                        .build()
        );
        List<String> toDelete = new ArrayList<>();
        for (Result<Item> result : results) {
            try {
                toDelete.add(result.get().objectName());
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
        toDelete.forEach(resource -> {
            try {
                minioClient.removeObject(
                        RemoveObjectArgs.builder()
                                .bucket(bucket)
                                .object(resource)
                                .build()
                );
            } catch (MinioException e) {
                throw new RuntimeException(e);
            }
        });
    }

    @Nested
    class SingUp {
        @Test
        public void signUpSuccessfully() {
            RequestUserDto user = new RequestUserDto("unknown123", "12345678");
            UsernameResponseDto dto = new UsernameResponseDto("unknown123");

            ResponseEntity<String> response = rest.postForEntity("/api/auth/sign-up", user, String.class);
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);

            String body = response.getBody();
            assertEquals(body, mapper.writeValueAsString(dto));

            String cookie = getCookie(response.getHeaders());
            assertNotNull(cookie);

            Session redisSession = sessionRepo.findById(cookie);
            assertNotNull(redisSession);

        }

        @Test
        public void singUpFail400IfUserNameAbsent() {
            RequestUserDto user = new RequestUserDto("", "12345678");
            ResponseEntity<String> response = rest.postForEntity("/api/auth/sign-up", user, String.class);
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            assertTrue(
                    response.getBody().contains(USERNAME_CONSTRAINT_VIOLATION)
            || response.getBody().contains(EMPTY_USERNAME_CONSTRAINT_VIOLATION)
            );
        }

        @Test
        public void singUpFail400IfPasswordAbsent() {
            RequestUserDto user = new RequestUserDto("unknown123", "");
            ResponseEntity<String> response = rest.postForEntity("/api/auth/sign-up", user, String.class);
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

            assertTrue(
                    response.getBody().contains(PASSWORD_CONSTRAINT_VIOLATION)
                            || response.getBody().contains(EMPTY_PASSWORD_CONSTRAINT_VIOLATION)
            );
        }

        @Test
        public void singUpFail400IfUserNameIsTooShort() {
            RequestUserDto user = new RequestUserDto("unknown", "12345678");
            ResponseEntity<String> response = rest.postForEntity("/api/auth/sign-up", user, String.class);
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            assertEquals(mapper.writeValueAsString(new ErrorDto(USERNAME_CONSTRAINT_VIOLATION)), response.getBody());
        }

        @Test
        public void singUpFail400IfPasswordIsTooShort() {
            RequestUserDto user = new RequestUserDto("unknown123", "1234567");
            ResponseEntity<String> response = rest.postForEntity("/api/auth/sign-up", user, String.class);
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            assertEquals(mapper.writeValueAsString(new ErrorDto(PASSWORD_CONSTRAINT_VIOLATION)), response.getBody());
        }

        @Test
        public void singUpFail409IfUserNameIsAlreadyExists() {
            RequestUserDto user = new RequestUserDto("unknown123", "12345678");
            userService.registerNewUser(user.username(), user.password());
            ResponseEntity<String> response = rest.postForEntity("/api/auth/sign-up", user, String.class);
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
            assertEquals(mapper.writeValueAsString(new ErrorDto(USERNAME_ALREADY_EXISTS)), response.getBody());
        }

    }

    @Nested
    class SingIn {
        @Test
        public void signInSuccessfully() {
            RequestUserDto user = new RequestUserDto("unknown123", "12345678");
            UsernameResponseDto dto = new UsernameResponseDto("unknown123");
            userService.registerNewUser(user.username(), user.password());

            ResponseEntity<String> response = rest.postForEntity("/api/auth/sign-in", user, String.class);
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);

            String body = response.getBody();
            assertEquals(body, mapper.writeValueAsString(dto));

            String cookie = getCookie(response.getHeaders());
            assertNotNull(cookie);

            Session redisSession = sessionRepo.findById(cookie);
            assertNotNull(redisSession);
        }

        @Test
        public void singUpFail400IfUserNameAbsent() {
            RequestUserDto user = new RequestUserDto("", "12345678");
            ResponseEntity<String> response = rest.postForEntity("/api/auth/sign-in", user, String.class);
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            assertTrue(
                    response.getBody().contains(USERNAME_CONSTRAINT_VIOLATION)
                            || response.getBody().contains(EMPTY_USERNAME_CONSTRAINT_VIOLATION)
            );
        }

        @Test
        public void singUpFail400IfPasswordAbsent() {
            RequestUserDto user = new RequestUserDto("unknown123", "");
            ResponseEntity<String> response = rest.postForEntity("/api/auth/sign-in", user, String.class);
            assertTrue(
                    response.getBody().contains(PASSWORD_CONSTRAINT_VIOLATION)
                            || response.getBody().contains(EMPTY_PASSWORD_CONSTRAINT_VIOLATION)
            );
        }

        @Test
        public void singUpFail400IfUserNameIsTooShort() {
            RequestUserDto user = new RequestUserDto("unknown", "12345678");
            ResponseEntity<String> response = rest.postForEntity("/api/auth/sign-in", user, String.class);
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            assertEquals(mapper.writeValueAsString(new ErrorDto(USERNAME_CONSTRAINT_VIOLATION)), response.getBody());
        }

        @Test
        public void singUpFail400IfPasswordIsTooShort() {
            RequestUserDto user = new RequestUserDto("unknown123", "1234567");
            ResponseEntity<String> response = rest.postForEntity("/api/auth/sign-in", user, String.class);
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            assertEquals(mapper.writeValueAsString(new ErrorDto(PASSWORD_CONSTRAINT_VIOLATION)), response.getBody());
        }

        @Test
        public void singUpFail401IfUsernameDoesntExist() {
            RequestUserDto user = new RequestUserDto("unknown123", "12345678");
            ResponseEntity<String> response = rest.postForEntity("/api/auth/sign-in", user, String.class);
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
            assertEquals(mapper.writeValueAsString(new ErrorDto(USERNAME_OR_PASSWORD_IS_WRONG)), response.getBody());
        }

        @Test
        public void singUpFail401IfPasswordIsWrong() {
            RequestUserDto user = new RequestUserDto("unknown123", "12345678");
            userService.registerNewUser(user.username(), "87654321");
            ResponseEntity<String> response = rest.postForEntity("/api/auth/sign-in", user, String.class);
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
            assertEquals(mapper.writeValueAsString(new ErrorDto(USERNAME_OR_PASSWORD_IS_WRONG)), response.getBody());
        }
    }

    @Nested
    class Logout {
        @Test
        public void logoutSuccessfully() {
            RequestUserDto user = new RequestUserDto("unknown123", "12345678");
            ResponseEntity<String> singUp = rest.postForEntity("/api/auth/sign-up", user, String.class);

            HttpHeaders headers = singUp.getHeaders();

            String cookie = getCookie(headers);

            List<String> cookies = headers.get("set-cookie");
            assert cookies != null;
            String undecodedCookie = cookies.getFirst()
                    .split(";")[0];

            HttpHeaders sessionHeaders = new HttpHeaders();
            sessionHeaders.add(HttpHeaders.COOKIE, undecodedCookie);

            ResponseEntity<String> exchange = rest.exchange(
                    "/api/auth/sign-out",
                    HttpMethod.POST,
                    new HttpEntity<>(sessionHeaders),
                    String.class
            );

            assertThat(exchange.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
            assertFalse(exchange.hasBody());

            Session redisSession = sessionRepo.findById(cookie);
            assertNull(redisSession);
        }

        @Test
        public void logoutFail401IfUserNotAuthorized() {
            ResponseEntity<String> response = rest.postForEntity("/api/auth/sign-out", null, String.class);
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
            assertEquals(mapper.writeValueAsString(new ErrorDto(USER_NOT_AUTHENTICATED)), response.getBody());
        }
    }

    @Nested
    class UserMe{
        @Test
        public void userMeSuccessfully() {
            RequestUserDto user = new RequestUserDto("unknown123", "12345678");
            ResponseEntity<String> singUp = rest.postForEntity("/api/auth/sign-up", user, String.class);
            UsernameResponseDto dto = new UsernameResponseDto("unknown123");

            HttpHeaders headers = singUp.getHeaders();
            List<String> cookies = headers.get("set-cookie");
            assert cookies != null;
            String undecodedCookie = cookies.getFirst()
                    .split(";")[0];
            HttpHeaders sessionHeaders = new HttpHeaders();
            sessionHeaders.add(HttpHeaders.COOKIE, undecodedCookie);

            ResponseEntity<String> exchange = rest.exchange(
                    "/api/user/me",
                    HttpMethod.GET,
                    new HttpEntity<>(sessionHeaders),
                    String.class
            );

            assertThat(exchange.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(exchange.getBody()).isEqualTo(mapper.writeValueAsString(dto));
        }
        @Test
        public void userMeFail401IfNotAuthorized() {
            ResponseEntity<String> response = rest.getForEntity("/api/user/me", String.class);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
            assertThat(response.getBody()).contains(mapper.writeValueAsString(new ErrorDto(USER_NOT_AUTHORIZED)));
        }
    }

    private String getCookie(HttpHeaders headers) {
        List<String> header = headers.get("set-cookie");
        assert header != null;
        return new String(
                Base64.getDecoder()
                        .decode(header.getFirst()
                                .split(";")[0].split("=")[1]), StandardCharsets.UTF_8);
    }
}
