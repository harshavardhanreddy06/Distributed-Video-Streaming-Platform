package com.video.dto;

import com.video.model.VideoStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VideoResponse {
    private Long id;
    private String title;
    private String description;
    private VideoStatus status;
    private String manifestUrl;
    private Integer durationSeconds;
    private String uploaderName;
    private LocalDateTime createdAt;
}
