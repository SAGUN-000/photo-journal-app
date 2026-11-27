
package io.virinchi.photojournalapp.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

@Entity
@Table(
        name = "tags",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_tag_normalized_name",
                        columnNames = "normalized_name"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class Tag {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(name = "normalized_name", nullable = false, length = 50)
    private String normalizedName;

    // Inverse side of the many-to-many relationship
    @ManyToMany(mappedBy = "tags")
    private Set<Photo> photos = new HashSet<>();

    @PrePersist
    @PreUpdate
    protected void normalizeName() {

        if (name != null) {
            name = name.trim();
            normalizedName = name.toLowerCase(Locale.ROOT);
        }
    }
}
