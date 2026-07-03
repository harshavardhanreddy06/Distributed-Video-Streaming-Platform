package com.transcoder.kafka;

import com.transcoder.model.Video;
import com.transcoder.model.VideoStatus;
import com.transcoder.model.VideoUploadedEvent;
import com.transcoder.repository.VideoRepository;
import com.transcoder.service.FfmpegService;
import com.transcoder.service.MinioService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;

@Slf4j
@Service
@RequiredArgsConstructor
public class VideoEventListener {

    private final MinioService minioService;
    private final FfmpegService ffmpegService;
    private final VideoRepository videoRepository;

    @Value("${transcoder.temp-dir}")
    private String tempDir;

    @KafkaListener(topics = "video-uploaded", groupId = "transcoder-group")
    public void onVideoUploaded(VideoUploadedEvent event) {
        log.info("Received Kafka Event! Starting to process Video ID: {}", event.getVideoId());

        Long videoId = event.getVideoId();
        String rawMinioPath = event.getRawFilePath();

        String localRawFilePath = tempDir + "/" + videoId + "/source.mp4";
        String localHlsDir = tempDir + "/" + videoId + "/hls";

        try {

            log.info("[Step 1/4] Downloading raw video...");
            minioService.downloadVideo(rawMinioPath, localRawFilePath);

            log.info("[Step 2/4] Transcoding to HLS...");
            int duration = ffmpegService.transcodeToHls(localRawFilePath, localHlsDir);

            log.info("[Step 3/4] Uploading HLS files...");
            String hlsMinioPrefix = "processed/" + videoId;
            minioService.uploadHlsDirectory(localHlsDir, hlsMinioPrefix);

            log.info("[Step 4/4] Updating database...");
            Video video = videoRepository.findById(videoId)
                    .orElseThrow(() -> new RuntimeException("Video not found in DB: " + videoId));

            video.setStatus(VideoStatus.READY);
            video.setDurationSeconds(duration);
            // The master playlist is always named master.m3u8
            video.setManifestUrl(hlsMinioPrefix + "/master.m3u8");

            videoRepository.save(video);

            log.info("Successfully finished processing Video ID: {}", videoId);

        } catch (Exception e) {
            log.error("Failed to process Video ID: {}. Marking as FAILED.", videoId, e);

            // Try to mark it as FAILED in DB
            try {
                Video video = videoRepository.findById(videoId).orElse(null);
                if (video != null) {
                    video.setStatus(VideoStatus.FAILED);
                    videoRepository.save(video);
                }
            } catch (Exception dbError) {
                log.error("Also failed to update DB status to FAILED", dbError);
            }

        } finally {

            log.info("Cleaning up temporary files...");
            deleteDirectory(new File(tempDir + "/" + videoId));
        }
    }

    private void deleteDirectory(File dir) {
        if (dir.exists()) {
            try {
                Files.walk(dir.toPath())
                        .sorted(Comparator.reverseOrder())
                        .map(Path::toFile)
                        .forEach(File::delete);
            } catch (Exception e) {
                log.warn("Failed to delete temp directory: {}", dir.getAbsolutePath());
            }
        }
    }
}
