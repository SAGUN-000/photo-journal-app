package io.virinchi.photojournalapp.repository;

import io.virinchi.photojournalapp.entity.PhotoReview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface PhotoReviewRepo extends JpaRepository<PhotoReview, Long> {
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"photo", "photo.owner", "photo.annotation"})
    List<PhotoReview> findByPhoto_Owner_IdAndPresentedAtGreaterThanEqual(Long ownerId, Instant startOfDay);
    @Query("select r.photo.id from PhotoReview r where r.photo.owner.id = :ownerId and r.presentedAt >= :cutoff")
    List<Long> findRecentlyPresentedPhotoIds(@Param("ownerId") Long ownerId, @Param("cutoff") Instant cutoff);

    Optional<PhotoReview> findByIdAndPhoto_Owner_Id(Long id, Long ownerId);
}
