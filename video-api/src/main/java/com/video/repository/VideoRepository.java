package com.video.repository;

import com.video.model.Video;
import com.video.model.VideoStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface VideoRepository extends JpaRepository<Video, Long> {

        List<Video> findByStatus(VideoStatus status);

        Page<Video> findByStatus(VideoStatus status, Pageable pageable);

        List<Video> findByUploaderIdOrderByCreatedAtDesc(Long uploaderId);

        boolean existsByIdAndUploaderId(Long videoId, Long uploaderId);

        long countByStatus(VideoStatus status);

        @Query("SELECT v FROM Video v WHERE v.uploader.id = :uploaderId AND v.status = :status ORDER BY v.createdAt DESC")

        List<Video> findByUploaderAndStatus(
                        @Param("uploaderId") Long uploaderId,
                        @Param("status") VideoStatus status);

        @Modifying

        @Query("UPDATE Video v SET v.status = :status, v.manifestUrl = :manifestUrl WHERE v.id = :videoId")

        int updateVideoStatus(
                        @Param("videoId") Long videoId,
                        @Param("status") VideoStatus status,
                        @Param("manifestUrl") String manifestUrl);

}
