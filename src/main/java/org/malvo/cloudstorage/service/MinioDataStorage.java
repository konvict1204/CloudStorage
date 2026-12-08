package org.malvo.cloudstorage.service;

import io.minio.*;
import io.minio.errors.*;
import io.minio.messages.Item;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.malvo.cloudstorage.dto.DirectoryResponseDto;
import org.malvo.cloudstorage.dto.FileResource;
import org.malvo.cloudstorage.dto.FileResponseDto;
import org.malvo.cloudstorage.dto.ResourceResponseDto;
import org.malvo.cloudstorage.exception.ErrorMessages;
import org.malvo.cloudstorage.exception.ResourceAlreadyExistsException;
import org.malvo.cloudstorage.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ContentDisposition;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.malvo.cloudstorage.exception.ErrorMessages.*;
import static org.malvo.cloudstorage.util.DirectoryUtil.*;


@Slf4j
@Service
@RequiredArgsConstructor
public class MinioDataStorage implements DataStorageService {
    @Value("${minio.bucket}")
    private String bucket;

    private final MinioClient minioClient;

    public ResourceResponseDto getRecourseInfo(long id, String path) {
        path = normalize(path);
        log.info("Get recourse {} for id {}", path, id);
        String fullPath = getFullPath(id, path);

        return isDirectory(fullPath) ? getDirectoryInfo(fullPath) : getFileInfo(fullPath);
    }

    @Override
    public void delete(long id, String path) {
        path = normalize(path);
        log.info("Delete recourse {} for id {}", path, id);
        String fullPath = getFullPath(id, path);

        if (resourceDoesntExist(fullPath)) throw new ResourceNotFoundException(RESOURCE_NOT_FOUND);

        if (isDirectory(fullPath)) {
            List<String> toDelete = getAllFileFullPathsWithPrefix(fullPath);
            for (String s : toDelete) {
                removeFile(s);
            }
        } else {
            removeFile(fullPath);
        }

    }

    public FileResource download(long id, String path) {
        path = normalize(path);
        log.info("Downloading resource {} for id {}", path, id);
        String fullPath = getFullPath(id, normalize(path));

        if (isDirectory(fullPath)) {
            StreamingResponseBody allFiles = getAllFiles(fullPath);
            String contentDisposition = getContentDisposition(parsZipFileName(path));

            return new FileResource(
                    MediaType.APPLICATION_OCTET_STREAM,
                    contentDisposition,
                    FileResource.UNKNOWN_SIZE,
                    allFiles);
        } else {
            long size = getFileSize(fullPath);
            String contentDisposition = getContentDisposition(path);
            StreamingResponseBody file = getFile(fullPath);

            return new FileResource(
                    MediaType.APPLICATION_OCTET_STREAM,
                    contentDisposition,
                    size,
                    file
            );
        }

    }

    @Override
    public ResourceResponseDto move(long id, String from, String to) {
        from = normalize(from);
        to = normalize(to);
        log.info("Move recourse from {} to {} for id {}", from, to, id);
        String fullFrom = getFullPath(id, from);
        String fullTo = getFullPath(id, to);

        if(resourceDoesntExist(fullFrom)) throw new ResourceNotFoundException(RESOURCE_NOT_FOUND);
        if (resourceExists(fullTo)) throw new ResourceAlreadyExistsException(RESOURCE_TO_ALREADY_EXISTS.formatted(to));

        if (isDirectory(fullFrom)) {
            if(isNotDirectory(fullTo)) throw new RuntimeException("Копирование папки не в папку");

            List<String> toMove = getAllFileFullPathsWithPrefix(fullFrom);
            for (String path : toMove) {
                cutObject(path, path.replace(fullFrom, fullTo));
            }
            return getDirectoryInfo(fullTo);
        } else {
            cutObject(fullFrom, fullTo);
            return getFileInfo(fullTo);
        }
    }

    @Override
    public List<ResourceResponseDto> search(long id, String query) {
        String normalizedQuery = normalize(query);
        log.info("Searching query {} for id {}", normalizedQuery, id);

        return getAllFileFullPathsWithPrefix("").stream()
                .filter(x -> x.contains(normalizedQuery))
                .map(file -> isDirectory(file)
                        ? getDirectoryInfo(file)
                        : getFileInfo(file))
                .collect(Collectors.toList());
    }

    @Override
    public List<ResourceResponseDto> upload(long id, String path, List<MultipartFile> file) {
        path = normalize(path);
        log.info("Uploading resources to {} for id {}", path, id);
        String fullPathPrefix = getFullPath(id, path);

        List<String> uploadedFiles = new ArrayList<>();
        for (MultipartFile multipartFile : file) {
            String fullPath = fullPathPrefix + multipartFile.getOriginalFilename();
            uploadFile(fullPath, multipartFile);
            uploadedFiles.add(fullPath);
        }

        return uploadedFiles.stream()
                .map(this::getFileInfo)
                .toList();

    }

    @Override
    public List<ResourceResponseDto> getDirectoryContent(long id, String path) {
        path = normalize(path);
        log.info("Getting directory content for {} for id {}", path, id);
        String fullPath = getFullPath(id, path);

        if (resourceDoesntExist(fullPath)) throw new ResourceNotFoundException(DIRECTORY_DOESNT_EXIST);

        return getFullPathListWithPrefix(fullPath, false)
                .stream()
                .filter(p -> !p.equals(fullPath))
                .map(p -> isDirectory(p) ? getDirectoryInfo(p) : getFileInfo(p))
                .toList();
    }

    @Override
    public ResourceResponseDto createEmptyDirectory(long id, String path) {
        path = normalize(path);
        log.info("Creating empty directory {} for id {}", path, id);
        ParsedPath parsedPath = parsedPath(path);
        String fullPath = getFullPath(id, path);

        if (!parsedPath.getPath().isEmpty() && resourceDoesntExist(getFullPath(id, parsedPath.getPath()))) {
            throw new ResourceNotFoundException(ErrorMessages.PARENT_DIRECTORY_DOESNT_EXIST);
        } else if (resourceExists(fullPath)) {
            throw new ResourceAlreadyExistsException(DIRECTORY_ALREADY_EXISTS);
        }


        try {
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucket)
                            .object(fullPath)
                            .stream(new ByteArrayInputStream(new byte[]{}), 0L, -1L)
                            .build()
            );
        } catch (MinioException e) {
            throw new RuntimeException(e);
        }

        return new DirectoryResponseDto(parsedPath.getPath(), parsedPath.getFileName());
    }

    private void uploadFile(String fullPath, MultipartFile file) {
        try (InputStream is = file.getInputStream()) {
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucket)
                            .object(fullPath)
                            .stream(is, file.getSize(), -1L)
                            .contentType(file.getContentType())
                            .headers(Map.of("If-None-Match", "*"))
                            .build()
            );
        } catch (ErrorResponseException e) {
            throw new ResourceAlreadyExistsException(FILE_ALREADY_EXISTS);
        } catch (MinioException | IOException e) {
            throw new RuntimeException(e);
        }
    }
    private StreamingResponseBody getFile(String fullPath) {
        return getFileInputStream(fullPath)::transferTo;
    }
    private StreamingResponseBody getAllFiles(String fullPath) {

        List<String> fullPathList = getAllFileFullPathsWithPrefix(fullPath);
        return out -> {
            try (ZipOutputStream zos = new ZipOutputStream(out)) {
                for (String s : fullPathList) {
                    String normalizedPath = removeUserPrefix(s);
                    if (isDirectory(s)) {
                        zos.putNextEntry(new ZipEntry(normalizedPath));
                        zos.closeEntry();
                    } else {
                        try (InputStream is = getFileInputStream(s)) {
                            zos.putNextEntry(new ZipEntry(normalizedPath));
                            is.transferTo(zos);
                            zos.closeEntry();
                        }
                    }
                }
            }
        };
    }
    private String removeUserPrefix(String path) {
        int i = path.indexOf("/");
        return path.substring(i + 1);
    }
    private List<String> getAllFileFullPathsWithPrefix(String fullPath) {
        return getFullPathListWithPrefix(fullPath, true);
    }
    private List<String> getFullPathListWithPrefix(String fullPath, boolean recursive) {
        List<String> list = new ArrayList<>();

        Iterable<Result<Item>> results = minioClient.listObjects(
                ListObjectsArgs.builder()
                        .bucket(bucket)
                        .prefix(fullPath)
                        .recursive(recursive)
                        .build()
        );

        for (Result<Item> result : results) {
            try {
                list.add(result.get().objectName());
            } catch (MinioException e) {
                throw new RuntimeException(e);
            }
        }
        return list;
    }
    private void copyObject(String fullFrom, String fullTo) {
        try {
            minioClient.copyObject(
                    CopyObjectArgs.builder()
                            .bucket(bucket)
                            .object(fullTo)
                            .source(SourceObject.builder()
                                    .bucket(bucket)
                                    .object(fullFrom)
                                    .build())
                            .build()
            );
        } catch (ErrorResponseException e) {
            throw new ResourceNotFoundException(RESOURCE_NOT_FOUND, e);
        } catch (MinioException e) {
            throw new RuntimeException(e);
        }
    }
    private void cutObject(String fullFrom, String fullTo) {
        copyObject(fullFrom, fullTo);
        removeFile(fullFrom);
    }
    private InputStream getFileInputStream(String fullPath) {
        try {
            return minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(bucket)
                            .object(fullPath)
                            .build()
            );
        } catch (ErrorResponseException e) {
            throw new ResourceNotFoundException(RESOURCE_NOT_FOUND, e);
        } catch (MinioException e) {
            throw new RuntimeException(e);
        }

    }
    private ResourceResponseDto getDirectoryInfo(String fullPath) {
        String path = removeUserPrefix(fullPath);
        ParsedPath parsedPath = parsedPath(path);

        if (resourceDoesntExist(fullPath)) throw new ResourceNotFoundException(RESOURCE_NOT_FOUND);
        return new DirectoryResponseDto(
                parsedPath.getPath(),
                parsedPath.getFileName()
        );
    }
    private ResourceResponseDto getFileInfo(String fullPath) {
        String path = removeUserPrefix(fullPath);
        ParsedPath parsedPath = parsedPath(path);

        return new FileResponseDto(
                parsedPath.getPath(),
                parsedPath.getFileName(),
                getFileSize(fullPath)
        );
    }
    private String getContentDisposition(String name) {
        return ContentDisposition.attachment()
                .filename(name, StandardCharsets.UTF_8)
                .build()
                .toString();
    }
    private void removeFile(String fullPath) {
        try {
            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(bucket)
                            .object(fullPath)
                            .build()
            );
        } catch (ErrorResponseException e) {
            throw new ResourceNotFoundException(RESOURCE_NOT_FOUND, e);
        } catch (MinioException e) {
            throw new RuntimeException(e);
        }
    }
    private long getFileSize(String fullPath) {
        try {
            StatObjectResponse stat = minioClient.statObject(
                    StatObjectArgs.builder()
                            .bucket(bucket)
                            .object(fullPath)
                            .build()
            );
            return stat.size();
        } catch (ErrorResponseException e) {
            throw new ResourceNotFoundException(RESOURCE_NOT_FOUND, e);
        } catch (MinioException e) {
            throw new RuntimeException(e);
        }

    }
    private boolean resourceDoesntExist(String fullPath) {
        return !resourceExists(fullPath);
    }
    private boolean resourceExists(String fullPath) {
        Iterable<Result<Item>> results = minioClient.listObjects(
                ListObjectsArgs.builder()
                        .bucket(bucket)
                        .prefix(fullPath)
                        .maxKeys(1)
                        .recursive(false)
                        .build()
        );

        return results.iterator().hasNext();
    }
    private String parsZipFileName(String path) {
        String p = path.substring(0, path.length() - 1);
        int i = p.lastIndexOf("/");

        return p.substring(i + 1) + ".zip";
    }
    private String getFullPath(long id, String path) {
        String pathTemplate = "user-%s-files/";
        return pathTemplate.formatted(id) + path;
    }
    private String normalize(String path) {
        return path.trim();
    }
}

