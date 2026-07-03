package com.video.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "videos", indexes = {
        @Index(name = "idx_videos_status", columnList = "status"),
        @Index(name = "idx_videos_uploader", columnList = "uploader_id")
})

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Video {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;
    @Enumerated(EnumType.STRING)

    @Column(nullable = false, length = 20)
    @Builder.Default

    private VideoStatus status = VideoStatus.UPLOADING;

    @Column(name = "manifest_url", length = 500)
    private String manifestUrl;

    @Column(name = "duration_seconds")
    private Integer durationSeconds;
    @ManyToOne(fetch = FetchType.LAZY)

    @JoinColumn(name = "uploader_id", nullable = false)
    private User uploader;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist

    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();

    }

    @PreUpdate

    protected void onUpdate() {
        updatedAt = LocalDateTime.now();

    }
}
