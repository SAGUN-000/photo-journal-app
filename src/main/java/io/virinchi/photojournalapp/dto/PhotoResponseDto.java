package io.virinchi.photojournalapp.dto;

import io.virinchi.photojournalapp.enums.PhotoSource;
import lombok.Builder;
import lombok.Getter;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

@Getter @Builder
public class PhotoResponseDto {
    private Long id;
    private String title;
    private String description;
    private String imageUrl;
    private String username;
    private PhotoSource source;
    private List<String> tags;
    private String location;
    private LocalDateTime dateTimeTaken;
    private String reason;
    private String goodPoints;
    private String badPoints;
    private String futureImprovements;
    private Integer rating;
    private boolean annotationComplete;
    private Instant createdAt;
}
