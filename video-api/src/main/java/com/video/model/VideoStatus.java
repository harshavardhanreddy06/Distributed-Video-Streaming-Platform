package com.video.model;

// ================================================================
// VideoStatus.java — The Video State Machine
// ================================================================
// An ENUM (enumeration) is a fixed set of named constants.
// It's a type that can only hold one of these exact values.
//
// WHY enum instead of String?
//
//   With String (BAD):
//     String status = "REEDY";   ← typo! Java won't catch this at compile time.
//     video.setStatus("ready");  ← lowercase! Inconsistent. Will fail DB check.
//
//   With Enum (GOOD):
//     VideoStatus status = VideoStatus.READY;   ← compiler validates this!
//     video.setStatus(VideoStatus.RAEDY);       ← COMPILE ERROR: no such constant
//     The compiler catches errors before the app even runs.
//
// The state machine (valid transitions):
//
//   UPLOADING ──────────────────────────► PROCESSING
//       │                                      │
//       │ (if MinIO upload fails)               │ (if FFmpeg succeeds)
//       ▼                                      ▼
//     FAILED ◄────────────────────── READY
//       ▲
//       │ (if FFmpeg crashes)
//   PROCESSING
//
// Interviewer question: "Why a state machine?"
// Answer: A video goes through distinct phases. The state tells us:
//   - UPLOADING: "don't show this video to anyone yet"
//   - PROCESSING: "transcoder is working, show a spinner"
//   - READY: "safe to stream"
//   - FAILED: "show error, allow re-upload"
//   The state prevents serving a half-transcoded video to users.
// ================================================================

public enum VideoStatus {

    UPLOADING,
    // State: Video record created in DB.
    //        Client is currently uploading the raw .mp4 to MinIO.
    //        The video is NOT yet in MinIO (or partially uploaded).
    //
    // Who sets this?  VideoService.createUploadRecord() on initial POST request.
    // Next state?     PROCESSING (when client calls /confirm after upload finishes)
    //                 FAILED (if client never calls confirm / upload times out)

    PROCESSING,
    // State: Raw .mp4 is fully in MinIO.
    //        Kafka message "video-uploaded" was sent.
    //        Transcoder-worker picked up the message and started FFmpeg.
    //        FFmpeg is currently running (may take 1-10 minutes).
    //
    // Who sets this?  VideoService.confirmUpload() when client confirms.
    // Next state?     READY (FFmpeg succeeds)
    //                 FAILED (FFmpeg crashes, MinIO upload fails, etc.)

    READY,
    // State: Transcoding complete.
    //        HLS files (master.m3u8, 360p/, 720p/) are in MinIO.
    //        manifest_url is set in the videos table.
    //        Users can now request a playback URL and stream.
    //
    // Who sets this?  TranscoderService after successful upload to MinIO.
    // Next state?     Terminal state — stays READY forever (unless re-transcoded).

    FAILED
    // State: Something went wrong.
    //        Could be: FFmpeg error, MinIO timeout, disk full, etc.
    //        The error is logged. User sees "Processing failed" in UI.
    //
    // Who sets this?  TranscoderService in the catch block.
    // Next state?     Terminal state — stays FAILED.
    //                 Future: allow user to trigger re-upload/re-transcode.

    // WHY NO SEMICOLON after last value?
    // Java enums don't need a semicolon after the last constant
    // UNLESS you add fields, constructors, or methods below.
    // This is a simple enum with no extra members → no semicolon needed.
}
