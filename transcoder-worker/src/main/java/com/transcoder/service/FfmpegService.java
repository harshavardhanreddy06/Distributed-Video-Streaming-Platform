package com.transcoder.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Slf4j
@Service
public class FfmpegService {

    public int transcodeToHls(String inputFilePath, String outputDir) {
        log.info("Starting FFmpeg transcoding for: {}", inputFilePath);

        try {

            Files.createDirectories(Paths.get(outputDir));

            Files.createDirectories(Paths.get(outputDir, "360p"));
            Files.createDirectories(Paths.get(outputDir, "720p"));
            Files.createDirectories(Paths.get(outputDir, "1080p"));

            String[] command = {
                    "ffmpeg",
                    "-y",
                    "-i", inputFilePath,

                    "-filter_complex",
                    "[0:v]split=3[v1][v2][v3];" +
                            "[v1]scale=w=640:h=360[v1out];" + // 360p
                            "[v2]scale=w=1280:h=720[v2out];" + // 720p
                            "[v3]scale=w=1920:h=1080[v3out]", // 1080p

                    // Map the video streams and audio stream (map audio 3 times for 3 variants)
                    "-map", "[v1out]", "-c:v:0", "libx264", "-b:v:0", "800k",
                    "-map", "[v2out]", "-c:v:1", "libx264", "-b:v:1", "2800k",
                    "-map", "[v3out]", "-c:v:2", "libx264", "-b:v:2", "5000k",
                    "-map", "a:0", "-map", "a:0", "-map", "a:0", "-c:a", "aac", "-b:a", "128k",

                    // HLS settings
                    "-f", "hls",
                    "-hls_time", "4", // 4-second segments
                    "-hls_playlist_type", "vod", // Video on Demand
                    "-hls_flags", "independent_segments",
                    "-hls_segment_type", "mpegts",

                    // Naming pattern for the segment files
                    "-hls_segment_filename", outputDir + "/%v/segment_%03d.ts",

                    // Map the streams to specific output folders/playlists
                    "-master_pl_name", "master.m3u8",
                    "-var_stream_map", "v:0,a:0,name:360p v:1,a:1,name:720p v:2,a:2,name:1080p",

                    // Output playlists
                    outputDir + "/%v/playlist.m3u8"
            };

            // Run the command using ProcessBuilder
            ProcessBuilder pb = new ProcessBuilder(command);
            pb.redirectErrorStream(true); // Combine stdout and stderr
            Process process = pb.start();

            int durationSeconds = 0;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {

                    if (line.contains("Duration: ")) {
                        durationSeconds = parseDuration(line);
                        log.info("Detected video duration: {} seconds", durationSeconds);
                    }
                }
            }

            int exitCode = process.waitFor();
            if (exitCode != 0) {
                throw new RuntimeException("FFmpeg failed with exit code: " + exitCode);
            }

            log.info("Transcoding finished successfully!");
            return durationSeconds;

        } catch (Exception e) {
            log.error("Transcoding failed", e);
            throw new RuntimeException("Failed to transcode video", e);
        }
    }

    private int parseDuration(String line) {
        try {

            String timeStr = line.split("Duration: ")[1].split(",")[0].trim();
            String[] parts = timeStr.split(":");
            int hours = Integer.parseInt(parts[0]);
            int minutes = Integer.parseInt(parts[1]);
            int seconds = (int) Double.parseDouble(parts[2]);
            return (hours * 3600) + (minutes * 60) + seconds;
        } catch (Exception e) {
            log.warn("Failed to parse duration from line: {}", line);
            return 0;
        }
    }
}
