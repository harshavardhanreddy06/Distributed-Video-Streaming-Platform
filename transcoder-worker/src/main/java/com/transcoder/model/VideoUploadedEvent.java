package com.transcoder.model;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder

public class VideoUploadedEvent {

    private Long videoId;

    private String rawFilePath;

    private String title;

}
