
package io.virinchi.photojournalapp.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "photo_annotations", indexes = {
        @Index(name = "idx_annotation_location", columnList = "location"),
        @Index(name = "idx_annotation_taken", columnList = "date_time_taken"),
        @Index(name = "idx_annotation_rating", columnList = "rating")
})
@Getter
@Setter
@NoArgsConstructor
public class PhotoAnnotation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Where the photograph was taken
    @Column(length = 255)
    private String location;

    // When the photograph was taken
    private LocalDateTime dateTimeTaken;

    // Why the photograph was taken
    @Column(columnDefinition = "TEXT")
    private String reason;

    // Positive aspects of the photograph
    @Column(columnDefinition = "TEXT")
    private String goodPoints;

    // Negative aspects of the photograph
    @Column(columnDefinition = "TEXT")
    private String badPoints;

    // Improvements for future photographs
    @Column(columnDefinition = "TEXT")
    private String futureImprovements;

    // Rating from 1 to 10
    private Integer rating;

    // The owning side of the one-to-one relationship
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "photo_id",
            nullable = false,
            unique = true
    )
    private Photo photo;

    // Determines whether all annotations are complete
    @Transient
    public boolean isComplete() {

        return location != null && !location.isBlank()
                && dateTimeTaken != null
                && reason != null && !reason.isBlank()
                && goodPoints != null && !goodPoints.isBlank()
                && badPoints != null && !badPoints.isBlank()
                && futureImprovements != null
                && !futureImprovements.isBlank()
                && rating != null
                && rating >= 1 && rating <= 10;
    }
}
