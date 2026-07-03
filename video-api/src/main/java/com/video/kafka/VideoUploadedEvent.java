package com.video.kafka;

import lombok.*;

// ================================================================
// VideoUploadedEvent.java (in video-api — the PRODUCER side)
// ================================================================
// The producer creates this object, serializes to JSON, sends to Kafka.
// Identical field names as transcoder-worker's copy → compatible.
// ================================================================

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VideoUploadedEvent {

    private Long videoId;
    // The ID from the videos table after the record was created.
    // Used by consumer to find which video to update in DB.

    private String rawFilePath;
    // Path in MinIO where the raw .mp4 was uploaded.
    // Consumer downloads from this path for FFmpeg processing.

    private String title;
    // Video title for logging purposes.
}
