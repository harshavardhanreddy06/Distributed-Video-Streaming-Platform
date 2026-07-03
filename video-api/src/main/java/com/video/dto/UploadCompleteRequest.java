package com.video.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UploadCompleteRequest {

    @NotNull(message = "Video ID is required")
    private Long videoId;

}
