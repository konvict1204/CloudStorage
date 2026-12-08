package org.malvo.cloudstorage.controller;

import lombok.AllArgsConstructor;
import org.malvo.cloudstorage.dto.ResourceResponseDto;
import org.malvo.cloudstorage.entity.AppUserDetails;
import org.malvo.cloudstorage.service.DataStorageService;
import org.malvo.cloudstorage.validator.ValidDirectory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@AllArgsConstructor
@RestController
@RequestMapping("/directory")
public class DirectoryController {
    DataStorageService dataStorageService;

    @GetMapping
    public ResponseEntity<?> getDirectoryInfo(@RequestParam String path,
                                              @AuthenticationPrincipal AppUserDetails user) {
        List<ResourceResponseDto> list =  dataStorageService.getDirectoryContent(user.getId(), path);
        return ResponseEntity.status(HttpStatus.OK)
                .contentType(MediaType.APPLICATION_JSON)
                .body(list);
    }

    @PostMapping
    public ResponseEntity<?> createEmptyDirectory(@RequestParam @ValidDirectory String path,
                                                 @AuthenticationPrincipal AppUserDetails user){

        ResourceResponseDto dto = dataStorageService.createEmptyDirectory(user.getId(), path);

        return ResponseEntity.status(HttpStatus.CREATED)
                .contentType(MediaType.APPLICATION_JSON)
                .body(dto);
    }
}
