package org.malvo.cloudstorage.dto;

public record DirectoryResponseDto(String path, String name) implements ResourceResponseDto {
    @Override
    public Type getType() {
        return Type.DIRECTORY;
    }
}
