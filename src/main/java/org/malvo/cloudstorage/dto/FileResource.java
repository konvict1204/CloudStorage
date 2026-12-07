package org.malvo.cloudstorage.dto;

import org.springframework.http.MediaType;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

public record FileResource(MediaType mediaType, String contentDisposition,
                    long size, StreamingResponseBody stream) {

    public static final long UNKNOWN_SIZE = -1;
}
