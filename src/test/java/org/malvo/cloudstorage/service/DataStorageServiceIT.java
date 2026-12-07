package org.malvo.cloudstorage.service;

import io.minio.*;
import io.minio.messages.Item;
import lombok.SneakyThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.malvo.cloudstorage.dto.DirectoryResponseDto;
import org.malvo.cloudstorage.dto.FileResource;
import org.malvo.cloudstorage.dto.FileResponseDto;
import org.malvo.cloudstorage.dto.ResourceResponseDto;
import org.malvo.cloudstorage.testcontainers.MinioTestContainer;
import org.malvo.cloudstorage.config.MinioConfig;
import org.malvo.cloudstorage.exception.ResourceAlreadyExistsException;
import org.malvo.cloudstorage.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.web.multipart.MultipartFile;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.malvo.cloudstorage.exception.ErrorMessages.*;


@SpringJUnitConfig({MinioTestContainer.class, MinioConfig.class, DataStorageServiceImpl.class})
public class DataStorageServiceIT {
    private final String bucket = "user-files";
    MockMultipartFile dummy1 = new MockMultipartFile("file", "test.txt",
            MediaType.TEXT_PLAIN.toString(), "test".getBytes());
    MockMultipartFile dummy2 = new MockMultipartFile("file", "test2.txt",
            MediaType.TEXT_PLAIN.toString(), "test".getBytes());
    String path = "user-1-files/texts/";

    @Autowired
    MinioClient minioClient;
    @Autowired
    DataStorageService dataStorageService;

    @BeforeEach
    void clean() throws Exception {
        Iterable<Result<Item>> results = minioClient.listObjects(
                ListObjectsArgs.builder()
                        .bucket(bucket)
                        .prefix("")
                        .recursive(true)
                        .build()
        );

        for (Result<Item> result : results)
            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(bucket)
                            .object(result.get().objectName())
                            .build()
            );
    }

    @Nested
    class GetResourceInfo {
        @Test
        public void getFileInfoSuccessfully() {
            ResourceResponseDto expected = new FileResponseDto("texts/", "test.txt", 4L);
            uploadFile(dummy1);

            ResourceResponseDto actual = dataStorageService.getRecourseInfo(1, "texts/test.txt");

            assertNotNull(actual);
            assertEquals(expected, actual);
        }

        @Test
        public void getDirectoryWithFileInfoSuccessfully() {
            ResourceResponseDto expected = new DirectoryResponseDto("", "texts/");
            uploadFile(dummy1);

            ResourceResponseDto actual = dataStorageService.getRecourseInfo(1, "texts/");

            assertNotNull(actual);
            assertEquals(expected, actual);
        }

        @Test
        public void getMarkedDirectoryInfoSuccessfully() throws Exception {
            ResourceResponseDto expected = new DirectoryResponseDto("texts/", "texts2/");

            String url = "user-1-files/texts/texts2/";
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucket)
                            .object(url)
                            .stream(new ByteArrayInputStream(new byte[0]), 0L, -1L)
                            .build()
            );

            ResourceResponseDto actual = dataStorageService.getRecourseInfo(1, "texts/texts2/");
            assertNotNull(actual);
            assertEquals(expected, actual);

        }

        @Test
        public void throwsResourceNotFoundExceptionIfDoesntExist() {

            ResourceNotFoundException resourceNotFoundException = assertThrows(
                    ResourceNotFoundException.class,
                    () -> dataStorageService.getRecourseInfo(1, "texts/test.txt"));
            assertEquals(RESOURCE_NOT_FOUND, resourceNotFoundException.getMessage());
        }
    }

    @Nested
    class DeleteResource {
        @Test
        public void deleteFileSuccessfully() {
            String fullPath = "user-1-files/texts/test.txt";

            uploadFile(dummy1);
            assertTrue(fileExists(fullPath));

            dataStorageService.delete(1L, "texts/test.txt");
            assertFalse(fileExists(fullPath));
        }

        @Test
        public void deleteDirectorySuccessfully() {
            String file1 = "user-1-files/texts/test.txt";
            String file2 = "user-1-files/texts/test2.txt";

            uploadFile(dummy1);
            uploadFile(dummy2);
            assertTrue(fileExists(file1));
            assertTrue(fileExists(file2));

            dataStorageService.delete(1L, "texts/");
            assertFalse(fileExists(file1));
            assertFalse(fileExists(file2));
        }

        @Test
        public void throwsResourceNotFoundExceptionIfFileDoesntExist() {

            ResourceNotFoundException resourceNotFoundException = assertThrows(
                    ResourceNotFoundException.class,
                    () -> dataStorageService.delete(1L, "texts/test.txt"));
            assertEquals(RESOURCE_NOT_FOUND, resourceNotFoundException.getMessage());

        }

        @Test
        public void throwsResourceNotFoundExceptionIfDirectoryDoesntExist() {
            ResourceNotFoundException resourceNotFoundException = assertThrows(
                    ResourceNotFoundException.class,
                    () -> dataStorageService.delete(1L, "texts/"));
            assertEquals(RESOURCE_NOT_FOUND, resourceNotFoundException.getMessage());
        }
    }

    @Nested
    class DownloadResource {
        @Test
        public void downloadFileSuccessfully() throws Exception {
            uploadFile(dummy1);
            byte[] expected = "test".getBytes(StandardCharsets.UTF_8);

            FileResource downloaded = dataStorageService.download(1L, "texts/test.txt");

            assertNotNull(downloaded);
            assertThat(downloaded.mediaType()).isEqualTo(MediaType.APPLICATION_OCTET_STREAM);
            assertThat(downloaded.size()).isEqualTo(4L);

            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            downloaded.stream().writeTo(bos);
            byte[] actual = bos.toByteArray();
            assertArrayEquals(expected, actual);
        }

        @Test
        public void downloadDirectorySuccessfully() throws Exception {
            uploadFile(dummy1);
            uploadFile(dummy2);

            FileResource downloaded = dataStorageService.download(1L, "texts/");

            assertNotNull(downloaded);
            assertThat(downloaded.mediaType()).isEqualTo(MediaType.APPLICATION_OCTET_STREAM);
            assertThat(downloaded.size()).isEqualTo(-1);

            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            downloaded.stream().writeTo(bos);
            byte[] actual = bos.toByteArray();

            assertThat(actual.length).isGreaterThan(0);

        }

        @Test
        public void throwsResourceNotFoundExceptionIfDoesntExist() {
            ResourceNotFoundException resourceNotFoundException = assertThrows(
                    ResourceNotFoundException.class,
                    () -> dataStorageService.download(1L, "texts/test.txt"));
            assertEquals(RESOURCE_NOT_FOUND, resourceNotFoundException.getMessage());
        }
    }

    @Nested
    class CopyFile {
        @Test
        public void copyFileSuccessfully() {
            ResourceResponseDto expected = new FileResponseDto("texts/test/", "test2.txt", 4L);
            uploadFile(dummy1);

            ResourceResponseDto actual = dataStorageService.move(1L, "texts/test.txt",
                    "texts/test/test2.txt");

            assertNotNull(actual);
            assertEquals(actual, expected);
        }

        @Test
        public void throwsResourceNotFoundExceptionIfDoesntExist() {
            ResourceNotFoundException resourceNotFoundException = assertThrows(
                    ResourceNotFoundException.class,
                    () -> dataStorageService.move(1L, "texts/test.txt", "texts/test2.txt"));
            assertEquals(RESOURCE_NOT_FOUND, resourceNotFoundException.getMessage());
        }

        @Test
        public void throwsFileAlreadyExistsExceptionIfFileAlreadyExists() {
            uploadFile(dummy1);
            uploadFile(dummy2);

            ResourceAlreadyExistsException resourceAlreadyExistsException = assertThrows(
                    ResourceAlreadyExistsException.class,
                    () -> dataStorageService.move(1L, "texts/test.txt", "texts/test2.txt"));

            assertEquals(RESOURCE_TO_ALREADY_EXISTS.formatted("texts/test2.txt"),
                    resourceAlreadyExistsException.getMessage());
        }
    }

    @Nested
    class SearchFiles {
        @Test
        public void searchFilesSuccessfully() {
            List<ResourceResponseDto> expected = List.of(new FileResponseDto("texts/", "test.txt", 4L),
                    new FileResponseDto("texts/", "test2.txt", 4L));
            uploadFile(dummy1);
            uploadFile(dummy2);
            List<ResourceResponseDto> actual = dataStorageService.search(1L, "es");
            assertNotNull(actual);
            assertEquals(actual, expected);
        }

        @Test
        public void emptyListIfThereIsNoFiles() {
            List<ResourceResponseDto> expected = List.of();

            List<ResourceResponseDto> actual = dataStorageService.search(1L, "es");
            assertNotNull(actual);
            assertEquals(actual, expected);
        }
    }

    @Nested
    class UploadFile {
        @Test
        public void uploadFileSuccessfully() {
            List<FileResponseDto> expected = List.of(new FileResponseDto("texts/", "test.txt", 4));

            List<ResourceResponseDto> actual = dataStorageService.upload(1, "texts/", List.of(dummy1));

            assertNotNull(actual);
            assertEquals(actual, expected);
        }

        @Test
        public void exceptionWhileUploadingExistingFile() {
            MockMultipartFile file = new MockMultipartFile("file", "test.txt", MediaType.TEXT_PLAIN.toString(), "test".getBytes());

            dataStorageService.upload(1, "texts/", List.of(file));

            ResourceAlreadyExistsException resourceAlreadyExistsException = assertThrows(
                    ResourceAlreadyExistsException.class,
                    () -> dataStorageService.upload(1, "texts/", List.of(file)));

            assertEquals(FILE_ALREADY_EXISTS, resourceAlreadyExistsException.getMessage());
        }
    }

    @Nested
    class GetDirectoryInformation {
        @Test
        public void getDirectoryInformationSuccessfully() {
            List<ResourceResponseDto> expected = List.of(
                    new FileResponseDto("texts/", "test.txt", 4L),
                    new FileResponseDto("texts/", "test2.txt", 4L)
            );
            uploadFile(dummy1);
            uploadFile(dummy2);

            List<ResourceResponseDto> actual = dataStorageService.getDirectoryContent(1L, "texts/");
            assertNotNull(actual);
            assertEquals(actual, expected);
        }

        @Test
        public void throwsResourceNotFoundExceptionIfDoesntExist() {
            ResourceNotFoundException resourceNotFoundException = assertThrows(
                    ResourceNotFoundException.class,
                    () -> dataStorageService.getDirectoryContent(1L, "texts/"));

            assertEquals(DIRECTORY_DOESNT_EXIST, resourceNotFoundException.getMessage());
        }

    }

    @Nested
    class CreateEmptyDirectory {
        @Test
        public void createEmptyDirectorySuccessfully() {
            dataStorageService.createEmptyDirectory(1L, "texts/");
            assertTrue(fileExists(path));
        }

        @Test
        public void throwsResourceNotFoundExceptionIfParentDirectoryDoesntExist() {
            ResourceNotFoundException resourceNotFoundException = assertThrows(
                    ResourceNotFoundException.class,
                    () -> dataStorageService.createEmptyDirectory(1L, "texts/text2/"));

            assertEquals(PARENT_DIRECTORY_DOESNT_EXIST, resourceNotFoundException.getMessage());

        }

        @Test
        void throwsFileAlreadyExistsExceptionIfDirectoryAlreadyExists() {
            uploadFile(dummy1);

            ResourceAlreadyExistsException resourceAlreadyExistsException = assertThrows(
                    ResourceAlreadyExistsException.class,
                    () -> dataStorageService.createEmptyDirectory(1L, "texts/"));

            assertEquals(DIRECTORY_ALREADY_EXISTS, resourceAlreadyExistsException.getMessage());
        }
    }

    @SneakyThrows
    private void uploadFile(MultipartFile file) {
        String url = path + file.getOriginalFilename();
        try (InputStream is = file.getInputStream()) {
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucket)
                            .object(url)
                            .stream(is, file.getSize(), -1L)
                            .contentType(file.getContentType())
                            .build()
            );
        }
    }

    private boolean fileExists(String path) {
        Iterable<Result<Item>> results = minioClient.listObjects(
                ListObjectsArgs.builder()
                        .bucket(bucket)
                        .prefix(path)
                        .maxKeys(1)
                        .recursive(false)
                        .build()
        );

        return results.iterator().hasNext();
    }


}
