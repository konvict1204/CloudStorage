package org.malvo.cloudstorage.controller;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import org.malvo.cloudstorage.dto.FileResource;
import org.malvo.cloudstorage.dto.ResourceResponseDto;
import org.malvo.cloudstorage.entity.AppUserDetails;
import org.malvo.cloudstorage.service.DataStorageService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.util.List;

@AllArgsConstructor
@RestController
@RequestMapping("/resource")
public class ResourceController {

    DataStorageService dataStorageService;

    @GetMapping
    public ResponseEntity<?> resource(@RequestParam("path") @NotBlank String path,
                                      @AuthenticationPrincipal AppUserDetails user) {
        ResourceResponseDto dto = dataStorageService.getRecourseInfo(user.getId(), path);
        return ResponseEntity.ok(dto);
    }

    @DeleteMapping
    public ResponseEntity<?> deleteResource(@RequestParam("path") @NotBlank String path,
                                            @AuthenticationPrincipal AppUserDetails user) {
        dataStorageService.delete(user.getId(), path);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/download")
    public ResponseEntity<StreamingResponseBody> downloadResource(@RequestParam("path") @NotBlank String path,
                                                                  @AuthenticationPrincipal AppUserDetails user) {

        FileResource fileResource = dataStorageService.download(user.getId(), path);

        ResponseEntity.BodyBuilder bodyBuilder = ResponseEntity.ok()
                .contentType(fileResource.mediaType());

        if (fileResource.size() > 0) bodyBuilder.contentLength(fileResource.size());

        return bodyBuilder
                .header(HttpHeaders.CONTENT_DISPOSITION, fileResource.contentDisposition())
                .body(fileResource.stream());
    }

    @PostMapping("/move")
    public ResponseEntity<?> move(
            @RequestParam("from") @NotBlank String from,
            @RequestParam("to") @NotBlank String to,
            @AuthenticationPrincipal AppUserDetails user) {
        ResourceResponseDto dto = dataStorageService.move(user.getId(), from, to);
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/search")
    public ResponseEntity<?> query(@RequestParam("query") @NotBlank String query,
                                   @AuthenticationPrincipal AppUserDetails user) {

        List<ResourceResponseDto> list = dataStorageService.search(user.getId(), query);

        return ResponseEntity.ok(list);
    }

    @PostMapping
    public ResponseEntity<?> upload(@RequestParam("object") List<MultipartFile> files,
                                    @RequestParam String path,
                                    @AuthenticationPrincipal AppUserDetails user) {
        List<ResourceResponseDto> uploaded = dataStorageService.upload(user.getId(), path, files);

        return ResponseEntity.status(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body(uploaded);
    }


}
