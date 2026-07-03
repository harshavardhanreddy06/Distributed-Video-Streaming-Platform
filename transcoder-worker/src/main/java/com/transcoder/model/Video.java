package com.transcoder.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "videos")
@Getter
@Setter
public class Video {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VideoStatus status;

    @Column(name = "manifest_url", length = 500)
    private String manifestUrl;

    @Column(name = "duration_seconds")
    private Integer durationSeconds;

    @Column(name = "uploader_id", nullable = false)
    private Long uploaderId;
}
