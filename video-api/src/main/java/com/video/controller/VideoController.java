package com.video.controller;

import com.video.dto.UploadCompleteRequest;
import com.video.dto.UploadInitRequest;
import com.video.dto.UploadInitResponse;
import com.video.dto.VideoResponse;
import com.video.model.User;
import com.video.service.VideoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/videos")
@RequiredArgsConstructor
public class VideoController {

    private final VideoService videoService;

    @PostMapping("/upload/init")
    public ResponseEntity<UploadInitResponse> initUpload(
            @Valid @RequestBody UploadInitRequest request,
            @AuthenticationPrincipal User user) {
        log.info("Received init upload request from {}", user.getEmail());
        UploadInitResponse response = videoService.initUpload(request, user);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/upload/complete")
    public ResponseEntity<String> completeUpload(
            @Valid @RequestBody UploadCompleteRequest request,
            @AuthenticationPrincipal User user) {
        log.info("Received complete upload request for video {}", request.getVideoId());
        videoService.completeUpload(request.getVideoId(), user);
        return ResponseEntity.accepted().body("Upload complete. Processing started.");
    }

    @GetMapping("/{id}")
    public ResponseEntity<VideoResponse> getVideo(@PathVariable Long id) {
        log.info("Received request to fetch video details for ID: {}", id);
        VideoResponse response = videoService.getVideo(id);
        return ResponseEntity.ok(response);
    }
}
