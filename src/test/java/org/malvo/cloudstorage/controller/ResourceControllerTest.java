package org.malvo.cloudstorage.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.malvo.cloudstorage.config.SecurityConfig;
import org.malvo.cloudstorage.dto.DirectoryResponseDto;
import org.malvo.cloudstorage.dto.FileResource;
import org.malvo.cloudstorage.dto.FileResponseDto;
import org.malvo.cloudstorage.dto.ResourceResponseDto;
import org.malvo.cloudstorage.entity.AppUserDetails;
import org.malvo.cloudstorage.exception.ResourceAlreadyExistsException;
import org.malvo.cloudstorage.exception.ResourceNotFoundException;
import org.malvo.cloudstorage.exception.RestAuthenticationEntryPoint;
import org.malvo.cloudstorage.service.DataStorageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.AbstractJsonContentAssert;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.malvo.cloudstorage.exception.ErrorMessages.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

@WebMvcTest(ResourceController.class)
@Import({SecurityConfig.class, RestAuthenticationEntryPoint.class})
public class ResourceControllerTest {

    @Autowired
    MockMvcTester mockMvc;
    @MockitoBean
    DataStorageService dataStorageService;
    AppUserDetails appUserDetails = new AppUserDetails(1L, "admin", "admin", Collections.singleton(new SimpleGrantedAuthority("USER")));

    @Nested
    @DisplayName("GET /resource")
    class GetResourceInfo {
        @Test
        void getFileSuccess() {
            String path = "/test/test.txt";

            when(dataStorageService.getRecourseInfo(1, path)).thenReturn(new FileResponseDto("test/", "test.txt", 4L));

            AbstractJsonContentAssert<?> json = assertThat(mockMvc.get().uri("/api/resource")
                    .with(user(appUserDetails))
                    .param("path", path))
                    .hasStatus(200)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson();

            json.extractingPath("$.path").isEqualTo("test/");
            json.extractingPath("$.name").isEqualTo("test.txt");
            json.extractingPath("$.size").isEqualTo(4);
            json.extractingPath("$.type").isEqualTo("FILE");

            verify(dataStorageService).getRecourseInfo(1, path);
        }

        @Test
        void getDirectorySuccess() {
            String path = "test1/test2/";
            when(dataStorageService.getRecourseInfo(1, path)).thenReturn(new DirectoryResponseDto("test1/", "test2/"));

            AbstractJsonContentAssert<?> json = assertThat(mockMvc.get().uri("/api/resource")
                    .with(user(appUserDetails))
                    .param("path", path))
                    .hasStatus(200)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson();

            json.extractingPath("$.path").isEqualTo("test1/");
            json.extractingPath("$.name").isEqualTo("test2/");
            json.extractingPath("$.type").isEqualTo("DIRECTORY");
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " ", "   "})
        void Fail400IfPathIsEmpty(String path) {
            assertThat(mockMvc.get().uri("/api/resource")
                    .with(user(appUserDetails))
                    .param("path", path)
            )
                    .hasStatus(400)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(INVALID_OR_MISSING_PATH);
            verifyNoInteractions(dataStorageService);

        }

        @Test
        void Fail400IfPathIsAbsent() {
            assertThat(mockMvc.get().uri("/api/resource")
                    .with(user(appUserDetails))
            )
                    .hasStatus(400)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(INVALID_OR_MISSING_PATH);
            verifyNoInteractions(dataStorageService);
        }

        @Test
        void FailAccess401() {
            assertThat(mockMvc.get().uri("/api/resource")
            )
                    .hasStatus(401)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(USER_NOT_AUTHORIZED);
            verifyNoInteractions(dataStorageService);
        }

        @Test
        void fail404IfFileNotFound() {
            String path = "test/test.txt";
            when(dataStorageService.getRecourseInfo(1, path)).thenThrow(new ResourceNotFoundException(RESOURCE_NOT_FOUND));

            assertThat(mockMvc.get().uri("/api/resource")
                    .with(user(appUserDetails))
                    .param("path", path))
                    .hasStatus(404)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(RESOURCE_NOT_FOUND);

            verify(dataStorageService).getRecourseInfo(1, path);
        }

    }

    @Nested
    @DisplayName("DELETE /resource")
    class DeleteResource {
        @Test
        void deleteFileSuccess() {
            String path = "test/test.txt";

            assertThat(mockMvc.delete().uri("/api/resource")
                    .with(user(appUserDetails))
                    .param("path", path))
                    .hasStatus(204);
            verify(dataStorageService).delete(1L, path);
        }

        @Test
        void deleteDirectorySuccess() {
            String path = "test/";

            assertThat(mockMvc.delete().uri("/api/resource")
                    .with(user(appUserDetails))
                    .param("path", path))
                    .hasStatus(204);
            verify(dataStorageService).delete(1L, path);
        }

        @Test
        void deleteFail400DirectoryIfWayIsAbsent() {
            assertThat(mockMvc.delete().uri("/api/resource")
                    .with(user(appUserDetails)))
                    .hasStatus(400)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(INVALID_OR_MISSING_PATH);
            verifyNoInteractions(dataStorageService);
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " ", "   "})
        void deleteFail400IfPathIsEmpty(String path) {
            assertThat(mockMvc.delete().uri("/api/resource")
                    .with(user(appUserDetails))
                    .param("path", path))
                    .hasStatus(400)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(INVALID_OR_MISSING_PATH);
            verifyNoInteractions(dataStorageService);
        }

        @Test
        void deleteFail401IfUserIsAbsent() {
            assertThat(mockMvc.delete().uri("/api/resource"))
                    .hasStatus(401)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(USER_NOT_AUTHORIZED);
            verifyNoInteractions(dataStorageService);
        }

        @Test
        void deleteFail404IfFileIsAbsent() {
            String path = "test/test.txt";
            doThrow(new ResourceNotFoundException(RESOURCE_NOT_FOUND)).when(dataStorageService).delete(1L, path);

            assertThat(mockMvc.delete().uri("/api/resource")
                    .with(user(appUserDetails))
                    .param("path", path))
                    .hasStatus(404)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(RESOURCE_NOT_FOUND);

        }

    }


    @Nested
    @DisplayName("GET /resource/download")
    class GetResource {

        @Test
        void getFileSuccess() {
            String path = "test/test.txt";
            doReturn(new FileResource(MediaType.APPLICATION_OCTET_STREAM,
                    "",
                    4L,
                    out -> out.write("test".getBytes()))
            ).when(dataStorageService).download(1, path);

            assertThat(mockMvc.get().uri("/api/resource/download")
                    .with(user(appUserDetails))
                    .param("path", path)
            )
                    .hasContentType(MediaType.APPLICATION_OCTET_STREAM)
                    .hasStatus(200)
                    .body().containsExactly("test".getBytes());

            verify(dataStorageService).download(1, path);
        }

        @Test
        void getFileFail400IfPathIsAbsent() {
            assertThat(mockMvc.get().uri("/api/resource/download")
                    .with(user(appUserDetails))
            )
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .hasStatus(400)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(INVALID_OR_MISSING_PATH);
            verifyNoInteractions(dataStorageService);
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " ", "   "})
        void getFileFail400IfPathIsEmpty(String path) {
            assertThat(mockMvc.get().uri("/api/resource/download")
                    .with(user(appUserDetails))
                    .param("path", path)
            )
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .hasStatus(400)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(INVALID_OR_MISSING_PATH);
            verifyNoInteractions(dataStorageService);
        }

        @Test
        void getFileFail401IfUserIsAbsent() {
            assertThat(mockMvc.get().uri("/api/resource/download")
            )
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .hasStatus(401)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(USER_NOT_AUTHORIZED);
            verifyNoInteractions(dataStorageService);
        }

        @Test
        void getFileFail404IfFileIsAbsent() {
            String path = "test/test.txt";
            doThrow(new ResourceNotFoundException(RESOURCE_NOT_FOUND)).when(dataStorageService).download(1, path);

            assertThat(mockMvc.get().uri("/api/resource/download")
                    .with(user(appUserDetails))
                    .param("path", path)
            )
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .hasStatus(404)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(RESOURCE_NOT_FOUND);
            verify(dataStorageService).download(1L, path);
        }

    }

    @Nested
    @DisplayName("POST /resource/move?from=$from&to=$to")
    class MoveResource {
        @Test
        void moveFileSuccess() {
            String path1 = "test/test.txt";
            String path2 = "test/test2.txt";
            ResourceResponseDto dto = new FileResponseDto("texts/", "test2.txt", 4L);
            when(dataStorageService.move(1L, path1, path2)).thenReturn(dto);


            AbstractJsonContentAssert<?> json = assertThat(mockMvc.post().uri("/api/resource/move")
                    .with(user(appUserDetails))
                    .param("from", path1)
                    .param("to", path2))
                    .hasStatus(200)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson();

            json.extractingPath("$.path").isEqualTo("texts/");
            json.extractingPath("$.name").isEqualTo("test2.txt");
            json.extractingPath("$.size").isEqualTo(4);
            json.extractingPath("$.type").isEqualTo("FILE");

            verify(dataStorageService).move(1L, path1, path2);
        }

        @Test
        void error400IfAnyPathIsAbsent() {
            assertThat(mockMvc.post().uri("/api/resource/move")
                    .with(user(appUserDetails))
                    .param("to", "texts/test2.txt"))
                    .hasStatus(400)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(INVALID_OR_MISSING_PATH);

            assertThat(mockMvc.post().uri("/api/resource/move")
                    .with(user(appUserDetails))
                    .param("from", "texts/test.txt"))
                    .hasStatus(400)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(INVALID_OR_MISSING_PATH);

            verifyNoInteractions(dataStorageService);
        }

        @ParameterizedTest
        @CsvSource({"texts/test.txt, ", " ,texts/test.txt"})
        void error400IfAnyPathIsEmpty(String from, String to) {
            assertThat(mockMvc.post().uri("/api/resource/move")
                    .with(user(appUserDetails))
                    .param("from", from)
                    .param("to", to))
                    .hasStatus(400)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(INVALID_OR_MISSING_PATH);
            verifyNoInteractions(dataStorageService);
        }

        @Test
        void error401IfUserIsAbsent() {
            assertThat(mockMvc.post().uri("/api/resource/move")
                    .param("from", "texts/test.txt")
                    .param("to", "texts/test2.txt"))
                    .hasStatus(401)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(USER_NOT_AUTHORIZED);
            verifyNoInteractions(dataStorageService);
        }

        @Test
        void error404IfFileIsAbsent() {
            doThrow(new ResourceNotFoundException(RESOURCE_NOT_FOUND)).when(dataStorageService)
                            .move(1L, "texts/test.txt", "texts/test2.txt");

            assertThat(mockMvc.post().uri("/api/resource/move")
                    .with(user(appUserDetails))
                    .param("from", "texts/test.txt")
                    .param("to", "texts/test2.txt"))
                    .hasStatus(404)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(RESOURCE_NOT_FOUND);
            verify(dataStorageService).move(1L, "texts/test.txt", "texts/test2.txt");
        }

        @Test
        void error409IfPathToIsAlreadyExists() {
            String message = "Ресурс, лежащий по пути texts/test2.txt уже существует";
            when(dataStorageService.move(1L, "texts/test.txt", "texts/test2.txt"))
                    .thenThrow(new ResourceAlreadyExistsException(message));

            assertThat(mockMvc.post().uri("/api/resource/move")
                    .with(user(appUserDetails))
                    .param("from", "texts/test.txt")
                    .param("to", "texts/test2.txt"))
                    .hasStatus(409)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo("Ресурс, лежащий по пути texts/test2.txt уже существует");
            verify(dataStorageService).move(1L, "texts/test.txt", "texts/test2.txt");
        }

    }

    @Nested
    @DisplayName("GET /resource/search?query=$query")
    class SearchResources {
        @Test
        void searchResourcesSuccessfully() {
            doReturn(List.of(new FileResponseDto("test/","test.txt",4L)))
                    .when(dataStorageService)
                    .search(1L,"es");

            AbstractJsonContentAssert<?> json = assertThat(mockMvc.get().uri("/api/resource/search")
                    .with(user(appUserDetails))
                    .param("query", "es"))
                    .hasStatus(200)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson();

            json.extractingPath("$[0].path").isEqualTo("test/");
            json.extractingPath("$[0].name").isEqualTo("test.txt");
            json.extractingPath("$[0].size").isEqualTo(4);
            json.extractingPath("$[0].type").isEqualTo("FILE");

            verify(dataStorageService).search(1L,"es");
        }

        @Test
        void error400IfQueryAbsent(){
            assertThat(mockMvc.get().uri("/api/resource/search")
                    .with(user(appUserDetails))
            )
                    .hasStatus(400)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(INVALID_OR_MISSING_QUERY);
            verifyNoInteractions(dataStorageService);
        }

        @Test
        void error401IfUserIsAbsent() {
            assertThat(mockMvc.post().uri("/api/resource/search")
                    .param("query", "es"))
                    .hasStatus(401)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(USER_NOT_AUTHORIZED);
            verifyNoInteractions(dataStorageService);
        }
    }

    @Nested
    @DisplayName("POST resource?path=$path")
    class UploadResources {
        @Test
        void uploadSuccessfully() {
            MockMultipartFile dummy1 = new MockMultipartFile("object", "test.txt",
                    MediaType.TEXT_PLAIN.toString(), "test".getBytes());

            doReturn(List.of(new FileResponseDto("test/","test.txt",4L)))
                    .when(dataStorageService)
                    .upload(1L,"test/", List.of(dummy1));

            AbstractJsonContentAssert<?> json = assertThat(mockMvc.post()
                    .uri("/api/resource")
                    .with(user(appUserDetails))
                    .multipart().file(dummy1)
                    .param("path", "test/"))
                    .hasStatus(201)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson();
            json.extractingPath("$[0].path").isEqualTo("test/");
            json.extractingPath("$[0].name").isEqualTo("test.txt");
            json.extractingPath("$[0].size").isEqualTo(4);
            json.extractingPath("$[0].type").isEqualTo("FILE");

            verify(dataStorageService).upload(1L,"test/", List.of(dummy1));
        }

        @Test
        void error400IfBodyIsInvalid() {
            assertThat(mockMvc.post().uri("/api/resource")
                    .with(user(appUserDetails))
                    .param("path", "texts/")
                    .multipart()
            )
                    .hasStatus(400)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(INVALID_REQUEST_BODY);
            verifyNoInteractions(dataStorageService);
        }

        @Test
        void error409IfFileAlreadyExists() {
            MockMultipartFile dummy = new MockMultipartFile("object", "test.txt",
                    MediaType.TEXT_PLAIN.toString(), "test".getBytes());

            doThrow(new ResourceAlreadyExistsException(FILE_ALREADY_EXISTS))
                    .when(dataStorageService)
                    .upload(1, "texts/", List.of(dummy));

            assertThat(mockMvc.post().uri("/api/resource")
                    .with(user(appUserDetails))
                    .param("path", "texts/")
                    .multipart().file(dummy))
                    .hasStatus(409)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(FILE_ALREADY_EXISTS);
            verify(dataStorageService).upload(1, "texts/", List.of(dummy));
        }
        @Test
        void error401IfUserIsAbsent() {
            assertThat(mockMvc.post().uri("/api/resource")
                    .param("path", "texts/"))
                    .hasStatus(401)
                    .hasContentType(MediaType.APPLICATION_JSON)
                    .bodyJson()
                    .extractingPath("$.message").isEqualTo(USER_NOT_AUTHORIZED);
        }
    }

}
