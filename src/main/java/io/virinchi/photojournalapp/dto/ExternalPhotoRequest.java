package io.virinchi.photojournalapp.dto;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class ExternalPhotoRequest {
    private String title;
    private String description;
    private String imageUrl;
    private List<String> tags;
    private String location;
    private LocalDateTime dateTimeTaken;
    private String reason;
    private String goodPoints;
    private String badPoints;
    private String futureImprovements;
    private Integer rating;
}
