
package io.virinchi.photojournalapp.entity;

import io.virinchi.photojournalapp.enums.PhotoSource;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "photos", indexes = {
        @Index(name = "idx_photo_owner_created", columnList = "owner_id, created_at")
})
@Getter
@Setter
@NoArgsConstructor
public class Photo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 150)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    // Image URL for externally hosted photographs
    @Column(length = 2048)
    private String imageUrl;

    // File storage path for uploaded photographs
    @Column(length = 500)
    private String storagePath;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PhotoSource source;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    // Many photos belong to one user
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    // One photo has one annotation
    @OneToOne(
            mappedBy = "photo",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    private PhotoAnnotation annotation;

    // Many-to-many relationship with tags
    @BatchSize(size = 50)
    @ManyToMany
    @JoinTable(
            name = "photo_tags",
            joinColumns = @JoinColumn(name = "photo_id"),
            inverseJoinColumns = @JoinColumn(name = "tag_id"),
            uniqueConstraints = @UniqueConstraint(
                    columnNames = {"photo_id", "tag_id"}
            )
    )
    private Set<Tag> tags = new HashSet<>();

    // A photo can have multiple review records
    @OneToMany(
            mappedBy = "photo",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private Set<PhotoReview> reviews = new HashSet<>();

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }
}
