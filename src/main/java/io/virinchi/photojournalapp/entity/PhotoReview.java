
package io.virinchi.photojournalapp.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(
        name = "photo_reviews",
        indexes = {
                @Index(
                        name = "idx_photo_review_presented",
                        columnList = "photo_id, presented_at"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class PhotoReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // When the photograph was presented to the user
    @Column(nullable = false, updatable = false)
    private Instant presentedAt;

    // When the user completed the re-evaluation
    // Null means the review has not been completed
    private Instant completedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "photo_id", nullable = false)
    private Photo photo;

    @PrePersist
    protected void onCreate() {
        presentedAt = Instant.now();
    }
}
