package com.transcoder.service;

import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class MinioService {

    private final MinioClient minioClient;

    @Value("${minio.bucket}")
    private String bucketName;

    public void downloadVideo(String minioPath, String localPath) {
        log.info("Downloading from MinIO: {} to {}", minioPath, localPath);
        try (InputStream stream = minioClient.getObject(
                GetObjectArgs.builder()
                        .bucket(bucketName)
                        .object(minioPath)
                        .build())) {

            Files.createDirectories(Paths.get(localPath).getParent());

            // Copy the stream to local file
            Files.copy(stream, Paths.get(localPath), StandardCopyOption.REPLACE_EXISTING);
            log.info("Download complete: {}", localPath);
        } catch (Exception e) {
            throw new RuntimeException("Failed to download video from MinIO", e);
        }
    }

    public void uploadHlsDirectory(String localDirectoryPath, String minioPrefix) {
        log.info("Uploading HLS directory {} to MinIO prefix {}", localDirectoryPath, minioPrefix);
        try (Stream<Path> paths = Files.walk(Paths.get(localDirectoryPath))) {
            paths.filter(Files::isRegularFile).forEach(file -> {
                try {

                    String relativePath = Paths.get(localDirectoryPath).relativize(file).toString();

                    relativePath = relativePath.replace("\\", "/");

                    String minioObjectPath = minioPrefix + "/" + relativePath;

                    String contentType = "application/octet-stream";
                    if (file.toString().endsWith(".m3u8")) {
                        contentType = "application/vnd.apple.mpegurl";
                    } else if (file.toString().endsWith(".ts")) {
                        contentType = "video/MP2T";
                    }

                    try (InputStream is = Files.newInputStream(file)) {
                        minioClient.putObject(
                                PutObjectArgs.builder()
                                        .bucket(bucketName)
                                        .object(minioObjectPath)
                                        .stream(is, Files.size(file), -1)
                                        .contentType(contentType)
                                        .build());
                    }
                    log.debug("Uploaded: {}", minioObjectPath);
                } catch (Exception e) {
                    log.error("Failed to upload file: {}", file, e);
                    throw new RuntimeException("Failed to upload HLS files", e);
                }
            });
            log.info("Finished uploading entire HLS directory");
        } catch (Exception e) {
            throw new RuntimeException("Failed to walk local directory: " + localDirectoryPath, e);
        }
    }
}
