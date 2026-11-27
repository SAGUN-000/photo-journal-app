package io.virinchi.photojournalapp.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class PhotoAnnotationRequest {
    private String location;
    private LocalDateTime dateTimeTaken;
    private String reason;
    private String goodPoints;
    private String badPoints;
    private String futureImprovements;
    private Integer rating;
}
