package org.malvo.cloudstorage.service;

import jakarta.validation.constraints.NotBlank;
import org.malvo.cloudstorage.dto.FileResource;
import org.malvo.cloudstorage.dto.ResourceResponseDto;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface DataStorageService {

    ResourceResponseDto getRecourseInfo(long id, String path);

    void delete(long id, String path);

    FileResource download(long id, String path);

    List<ResourceResponseDto> upload(long id, String path, List<MultipartFile> files);

    ResourceResponseDto move(long id, @NotBlank String from, @NotBlank String to);

    List<ResourceResponseDto> search(long id, @NotBlank String query);

    List<ResourceResponseDto> getDirectoryContent(long id, @NotBlank String path);

    ResourceResponseDto createEmptyDirectory(long id, @NotBlank String path);
}
