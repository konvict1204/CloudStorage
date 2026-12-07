package org.malvo.cloudstorage.dto;

public record FileResponseDto(String path, String name, long size) implements ResourceResponseDto {
    @Override
    public Type getType() {
        return Type.FILE;
    }
}
