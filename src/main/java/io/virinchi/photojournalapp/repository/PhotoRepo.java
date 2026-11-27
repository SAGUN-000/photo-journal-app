
package io.virinchi.photojournalapp.repository;

import io.virinchi.photojournalapp.entity.Photo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PhotoRepo extends JpaRepository<Photo, Long> {

    // --------------------------------------------------
    // PHOTO FEED
    // --------------------------------------------------

    @EntityGraph(attributePaths = {"owner", "annotation"})
    Page<Photo> findByOwner_IdOrderByCreatedAtDesc(
            Long ownerId,
            Pageable pageable
    );

    @Query(
            value = """
                    SELECT p
                    FROM Photo p
                    JOIN p.owner o
                    WHERE o.collectionPublic = true
                      AND o.id <> :userId
                    """,
            countQuery = """
                    SELECT COUNT(p)
                    FROM Photo p
                    JOIN p.owner o
                    WHERE o.collectionPublic = true
                      AND o.id <> :userId
                    """
    )
    @EntityGraph(attributePaths = {"owner", "annotation"})
    Page<Photo> findPublicPhotosFromOtherUsers(
            @Param("userId") Long userId,
            Pageable pageable
    );

    // --------------------------------------------------
    // SEARCH MY PHOTOS
    // --------------------------------------------------

    @Query(
            value = """
                    SELECT DISTINCT p
                    FROM Photo p
                    JOIN p.owner o
                    LEFT JOIN p.tags t
                    LEFT JOIN p.annotation a
                    WHERE p.owner.id = :userId
                      AND (:hasTag = false OR t.normalizedName = :tag)
                      AND (:location = '' OR
                           LOWER(a.location) LIKE LOWER(CONCAT('%', :location, '%')))
                      AND (:hasFromDate = false OR a.dateTimeTaken >= :fromDate)
                      AND (:hasToDate = false OR a.dateTimeTaken <= :toDate)
                      AND (:hasMinRating = false OR a.rating >= :minRating)
                      AND (:hasMaxRating = false OR a.rating <= :maxRating)
                    """,
            countQuery = """
                    SELECT COUNT(DISTINCT p)
                    FROM Photo p
                    JOIN p.owner o
                    LEFT JOIN p.tags t
                    LEFT JOIN p.annotation a
                    WHERE p.owner.id = :userId
                      AND (:hasTag = false OR t.normalizedName = :tag)
                      AND (:location = '' OR
                           LOWER(a.location) LIKE LOWER(CONCAT('%', :location, '%')))
                      AND (:hasFromDate = false OR a.dateTimeTaken >= :fromDate)
                      AND (:hasToDate = false OR a.dateTimeTaken <= :toDate)
                      AND (:hasMinRating = false OR a.rating >= :minRating)
                      AND (:hasMaxRating = false OR a.rating <= :maxRating)
                    """
    )
    @EntityGraph(attributePaths = {"owner", "annotation"})
    Page<Photo> searchMine(
            @Param("userId") Long userId,
            @Param("tag") String tag,
            @Param("hasTag") boolean hasTag,
            @Param("location") String location,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("hasFromDate") boolean hasFromDate,
            @Param("toDate") LocalDateTime toDate,
            @Param("hasToDate") boolean hasToDate,
            @Param("minRating") Integer minRating,
            @Param("hasMinRating") boolean hasMinRating,
            @Param("maxRating") Integer maxRating,
            @Param("hasMaxRating") boolean hasMaxRating,
            Pageable pageable
    );

    // --------------------------------------------------
    // SEARCH VISIBLE PHOTOS
    // --------------------------------------------------

    @Query(
            value = """
                    SELECT DISTINCT p
                    FROM Photo p
                    JOIN p.owner o
                    LEFT JOIN p.tags t
                    LEFT JOIN p.annotation a
                    WHERE (o.collectionPublic = true OR o.id = :userId)
                      AND (:hasTag = false OR t.normalizedName = :tag)
                      AND (:location = '' OR
                           LOWER(a.location) LIKE LOWER(CONCAT('%', :location, '%')))
                      AND (:hasFromDate = false OR a.dateTimeTaken >= :fromDate)
                      AND (:hasToDate = false OR a.dateTimeTaken <= :toDate)
                      AND (:hasMinRating = false OR a.rating >= :minRating)
                      AND (:hasMaxRating = false OR a.rating <= :maxRating)
                    """,
            countQuery = """
                    SELECT COUNT(DISTINCT p)
                    FROM Photo p
                    JOIN p.owner o
                    LEFT JOIN p.tags t
                    LEFT JOIN p.annotation a
                    WHERE (o.collectionPublic = true OR o.id = :userId)
                      AND (:hasTag = false OR t.normalizedName = :tag)
                      AND (:location = '' OR
                           LOWER(a.location) LIKE LOWER(CONCAT('%', :location, '%')))
                      AND (:hasFromDate = false OR a.dateTimeTaken >= :fromDate)
                      AND (:hasToDate = false OR a.dateTimeTaken <= :toDate)
                      AND (:hasMinRating = false OR a.rating >= :minRating)
                      AND (:hasMaxRating = false OR a.rating <= :maxRating)
                    """
    )
    @EntityGraph(attributePaths = {"owner", "annotation"})
    Page<Photo> searchVisible(
            @Param("userId") Long userId,
            @Param("tag") String tag,
            @Param("hasTag") boolean hasTag,
            @Param("location") String location,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("hasFromDate") boolean hasFromDate,
            @Param("toDate") LocalDateTime toDate,
            @Param("hasToDate") boolean hasToDate,
            @Param("minRating") Integer minRating,
            @Param("hasMinRating") boolean hasMinRating,
            @Param("maxRating") Integer maxRating,
            @Param("hasMaxRating") boolean hasMaxRating,
            Pageable pageable
    );

    // --------------------------------------------------
    // BULK FETCH TAGS
    // --------------------------------------------------

    @Query("""
            SELECT DISTINCT p
            FROM Photo p
            LEFT JOIN FETCH p.tags
            WHERE p.id IN :photoIds
            """)
    List<Photo> findAllWithTagsByIdIn(
            @Param("photoIds") List<Long> photoIds
    );

    // --------------------------------------------------
    // SINGLE PHOTO LOOKUPS
    // --------------------------------------------------

    List<Photo> findByOwner_Id(Long ownerId);

    @EntityGraph(attributePaths = {"owner", "annotation", "tags"})
    Optional<Photo> findByIdAndOwner_Id(
            Long photoId,
            Long ownerId
    );

    @EntityGraph(attributePaths = {"owner", "annotation", "tags"})
    @Query("""
            SELECT p
            FROM Photo p
            WHERE p.id = :id
            """)
    Optional<Photo> findWithOwnerAndAnnotationById(
            @Param("id") Long id
    );
}
