package com.video.service;

import com.video.dto.UploadInitRequest;
import com.video.dto.UploadInitResponse;
import com.video.dto.VideoResponse;
import com.video.kafka.VideoUploadedEvent;
import com.video.model.User;
import com.video.model.Video;
import com.video.model.VideoStatus;
import com.video.repository.VideoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;

@Slf4j
@Service
@RequiredArgsConstructor
public class VideoService {

    private final VideoRepository videoRepository;
    private final MinioService minioService;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String TOPIC_VIDEO_UPLOADED = "video-uploaded";

    @Transactional
    public UploadInitResponse initUpload(UploadInitRequest request, User uploader) {
        log.info("Init upload requested by user: {}", uploader.getEmail());

        Video video = Video.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .uploader(uploader)
                .status(VideoStatus.UPLOADING)
                .build();

        video = videoRepository.save(video);

        String minioPath = "raw/" + video.getId() + "/source.mp4";
        String presignedUrl = minioService.generatePresignedUploadUrl(minioPath);

        return UploadInitResponse.builder()
                .videoId(video.getId())
                .presignedUrl(presignedUrl)
                .build();
    }

    @Transactional
    public void completeUpload(Long videoId, User uploader) {
        log.info("Client marked upload complete for video ID: {}", videoId);

        Video video = videoRepository.findById(videoId)
                .orElseThrow(() -> new IllegalArgumentException("Video not found: " + videoId));

        if (!video.getUploader().getId().equals(uploader.getId())) {
            throw new IllegalArgumentException("You don't have permission to complete this upload");
        }

        video.setStatus(VideoStatus.PROCESSING);
        videoRepository.save(video);

        String minioPath = "raw/" + video.getId() + "/source.mp4";

        VideoUploadedEvent event = VideoUploadedEvent.builder()
                .videoId(video.getId())
                .rawFilePath(minioPath)
                .build();

        kafkaTemplate.send(TOPIC_VIDEO_UPLOADED, video.getId().toString(), event);
        log.info("Kafka event sent for video ID {}. Transcoder should pick it up.", video.getId());
    }

    @Transactional(readOnly = true)
    public VideoResponse getVideo(Long videoId) {
        log.info("Fetching details for video ID: {}", videoId);
        String cacheKey = "video:" + videoId;

        try {

            String cachedJson = redisTemplate.opsForValue().get(cacheKey);
            if (cachedJson != null) {
                log.info("🚀 CACHE HIT: Returning video {} from Redis (0 DB cost)", videoId);
                return objectMapper.readValue(cachedJson, VideoResponse.class);
            }
        } catch (Exception e) {
            log.warn("Redis read failed for video {}, falling back to PostgreSQL", videoId, e);

        }

        log.info("🐢 CACHE MISS: Fetching video {} from PostgreSQL", videoId);

        Video video = videoRepository.findById(videoId)
                .orElseThrow(() -> new IllegalArgumentException("Video not found: " + videoId));

        VideoResponse response = VideoResponse.builder()
                .id(video.getId())
                .title(video.getTitle())
                .description(video.getDescription())
                .status(video.getStatus())
                .manifestUrl(video.getManifestUrl())
                .durationSeconds(video.getDurationSeconds())
                .uploaderName(video.getUploader().getName())
                .createdAt(video.getCreatedAt())
                .build();

        if (video.getStatus() == VideoStatus.READY || video.getStatus() == VideoStatus.FAILED) {
            try {
                String json = objectMapper.writeValueAsString(response);

                redisTemplate.opsForValue().set(cacheKey, json, Duration.ofDays(1));
                log.info("💾 Saved video {} to Redis cache", videoId);
            } catch (Exception e) {
                log.warn("Failed to save video {} to Redis", videoId, e);
            }
        }

        return response;
    }
}
