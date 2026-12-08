package org.malvo.cloudstorage.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.malvo.cloudstorage.config.SecurityConfig;
import org.malvo.cloudstorage.dto.DirectoryResponseDto;
import org.malvo.cloudstorage.dto.FileResponseDto;
import org.malvo.cloudstorage.entity.AppUserDetails;
import org.malvo.cloudstorage.exception.ResourceAlreadyExistsException;
import org.malvo.cloudstorage.exception.ResourceNotFoundException;
import org.malvo.cloudstorage.exception.RestAuthenticationEntryPoint;
import org.malvo.cloudstorage.service.DataStorageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.malvo.cloudstorage.exception.ErrorMessages.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

@WebMvcTest(DirectoryController.class)
@Import({SecurityConfig.class, RestAuthenticationEntryPoint.class})
public class DirectoryControllerTest {
    @Autowired
    MockMvcTester mockMvc;
    @MockitoBean
    DataStorageService dataStorageService;
    AppUserDetails appUserDetails = new AppUserDetails(1L, "admin", "admin", Collections.singleton(new SimpleGrantedAuthority("USER")));

    @Nested
    @DisplayName("GET /directory?path=$path")
    class GetDirectoryContent {
        @Test
        void getDirectoryContentSuccess() {
            doReturn(List.of(new FileResponseDto("test/","test.txt",4L),
                    new DirectoryResponseDto("test/","test2")))
            .when(dataStorageService)
                    .getDirectoryContent(1L, "test/");

            assertThat(mockMvc.get().uri("/api/directory")
                    .with(user(appUserDetails))
                    .param("path", "test/"))
                    .hasStatusOk()
                    .hasContentType(MediaType.APPLICATION_JSON)
            ;
            verify(dataStorageService).getDirectoryContent(1L, "test/");
        }
        @Test
        void getDirectoryContentFailure400IfPathIsAbsent() {
            assertThat(mockMvc.get().uri("/api/directory")
                    .with(user(appUserDetails))
            )
                    .hasStatus(400)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(INVALID_OR_MISSING_PATH);
            verifyNoInteractions(dataStorageService);
        }
        @Test
        void getDirectoryContentFailure400IfPathContainsForbiddenSymbols() {
            assertThat(mockMvc.get().uri("/api/directory")
                    .with(user(appUserDetails))
            )
                    .hasStatus(400)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(INVALID_OR_MISSING_PATH);
            verifyNoInteractions(dataStorageService);
        }

        @Test
        void getDirectoryContentFailure404IfPathAlreadyExists() {
            doThrow(new ResourceNotFoundException(DIRECTORY_DOESNT_EXIST))
                    .when(dataStorageService).getDirectoryContent(1L, "test/");

            assertThat(mockMvc.get().uri("/api/directory")
                    .with(user(appUserDetails))
                    .param("path", "test/")
            )
                    .hasStatus(404)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(DIRECTORY_DOESNT_EXIST);
        }


        @Test
        void getDirectoryContentFailure401IfNotAuthorized() {
            assertThat(mockMvc.get().uri("/api/directory")
                    .param("path", "/test")
            )
                    .hasStatus(401)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(USER_NOT_AUTHORIZED);
            verifyNoInteractions(dataStorageService);
        }

    }
    @Nested
    @DisplayName("POST /directory?path=$path")
    class CreateDirectory {
        @Test
        void createDirectorySuccess() {}
        @Test
        void createDirectoryFailure400IfPathIsAbsent() {
            assertThat(mockMvc.post().uri("/api/directory")
                    .with(user(appUserDetails))
            )
                    .hasStatus(400)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(INVALID_OR_MISSING_PATH_TO_NEW_DIRECTORY);
            verifyNoInteractions(dataStorageService);
        }
        @Test
        void createDirectoryFailure401IfNotAuthorized() {
            assertThat(mockMvc.post().uri("/api/directory")
                    .param("path", "test/"))
                    .hasStatus(401)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(USER_NOT_AUTHORIZED);
            verifyNoInteractions(dataStorageService);
        }
        @Test
        void createDirectoryFailure404IfParentDirectoryDoesNotExist() {
            doThrow(new ResourceNotFoundException(PARENT_DIRECTORY_DOESNT_EXIST))
                    .when(dataStorageService)
                    .createEmptyDirectory(1L, "test/test2/");

            assertThat(mockMvc.post().uri("/api/directory")
                    .with(user(appUserDetails))
                    .param("path", "test/test2/"))
                    .hasStatus(404)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(PARENT_DIRECTORY_DOESNT_EXIST);

            verify(dataStorageService).createEmptyDirectory(1L, "test/test2/");

        }
        @Test
        void createDirectoryFailure409IfDirectoryAlreadyExists() {
            doThrow(new ResourceAlreadyExistsException(DIRECTORY_ALREADY_EXISTS))
                    .when(dataStorageService)
                    .createEmptyDirectory(1L, "test/test2/");

            assertThat(mockMvc.post().uri("/api/directory")
                    .with(user(appUserDetails))
                    .param("path", "test/test2/"))
                    .hasStatus(409)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(DIRECTORY_ALREADY_EXISTS);

            verify(dataStorageService).createEmptyDirectory(1L, "test/test2/");
        }

    }
}
