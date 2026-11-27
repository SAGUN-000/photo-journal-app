package io.virinchi.photojournalapp.repository;

import io.virinchi.photojournalapp.entity.Tag;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface TagRepo extends JpaRepository<Tag, Long> {
    Optional<Tag> findByNormalizedName(String normalizedName);
}
