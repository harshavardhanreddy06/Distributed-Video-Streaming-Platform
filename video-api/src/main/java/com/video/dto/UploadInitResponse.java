package com.video.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UploadInitResponse {

    private Long videoId;

    private String presignedUrl;

}
