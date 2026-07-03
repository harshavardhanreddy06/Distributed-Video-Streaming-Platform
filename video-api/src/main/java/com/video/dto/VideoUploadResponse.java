package com.video.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class VideoUploadResponse {

    private Long videoId;

    private String title;

    private String status;
    private String message;

}
