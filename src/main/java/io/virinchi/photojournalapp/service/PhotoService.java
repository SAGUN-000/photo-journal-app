
package io.virinchi.photojournalapp.service;

import io.virinchi.photojournalapp.dto.ExternalPhotoRequest;
import io.virinchi.photojournalapp.dto.PhotoResponseDto;
import io.virinchi.photojournalapp.entity.Photo;
import io.virinchi.photojournalapp.entity.PhotoAnnotation;
import io.virinchi.photojournalapp.entity.Tag;
import io.virinchi.photojournalapp.entity.User;
import io.virinchi.photojournalapp.enums.PhotoSource;
import io.virinchi.photojournalapp.repository.PhotoRepo;
import io.virinchi.photojournalapp.repository.TagRepo;
import io.virinchi.photojournalapp.repository.UserRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PhotoService {

    private final PhotoRepo photoRepo;
    private final UserRepo userRepo;
    private final TagRepo tagRepo;
    private final PhotoStorageService storage;

    // --------------------------------------------------
    // UPLOAD PHOTO
    // --------------------------------------------------

    @Transactional
    public PhotoResponseDto uploadPhoto(
            MultipartFile image,
            String title,
            String description,
            List<String> tagNames,
            PhotoAnnotation annotation,
            String email) {

        User owner = getUser(email);
        validateTitle(title);

        String path = storage.store(image);
        deleteOnRollback(path);

        Photo photo = new Photo();
        photo.setTitle(title.trim());
        photo.setDescription(description);
        photo.setStoragePath(path);
        photo.setSource(PhotoSource.UPLOAD);
        photo.setOwner(owner);
        photo.setTags(resolveTags(tagNames));

        attachAnnotation(photo, annotation);

        return map(photoRepo.save(photo));
    }

    // --------------------------------------------------
    // ADD EXTERNAL PHOTO
    // --------------------------------------------------

    @Transactional
    public PhotoResponseDto addExternalPhoto(
            ExternalPhotoRequest request,
            String email) {

        User owner = getUser(email);
        validateTitle(request.getTitle());

        String url = validateExternalUrl(request.getImageUrl());

        Photo photo = new Photo();
        photo.setTitle(request.getTitle().trim());
        photo.setDescription(request.getDescription());
        photo.setImageUrl(url);
        photo.setSource(PhotoSource.EXTERNAL_URL);
        photo.setOwner(owner);
        photo.setTags(resolveTags(request.getTags()));

        attachAnnotation(photo, annotationFrom(request));

        return map(photoRepo.save(photo));
    }

    // --------------------------------------------------
    // GET MY PHOTOS
    // --------------------------------------------------

    @Transactional(readOnly = true)
    public Page<PhotoResponseDto> getMyPhotos(
            String email,
            Pageable pageable) {

        User user = getUser(email);

        Page<Photo> photos =
                photoRepo.findByOwner_IdOrderByCreatedAtDesc(
                        user.getId(),
                        pageable
                );

        return mapPageWithTags(photos);
    }

    // --------------------------------------------------
    // GET PUBLIC PHOTOS FROM OTHER USERS
    // --------------------------------------------------

    @Transactional(readOnly = true)
    public Page<PhotoResponseDto> getPhotosFromOtherUsers(
            String email,
            Pageable pageable) {

        User user = getUser(email);

        Page<Photo> photos =
                photoRepo.findPublicPhotosFromOtherUsers(
                        user.getId(),
                        pageable
                );

        return mapPageWithTags(photos);
    }

    // --------------------------------------------------
    // SEARCH PHOTOS
    // --------------------------------------------------

    @Transactional(readOnly = true)
    public Page<PhotoResponseDto> search(
            String email,
            boolean publicScope,
            String tag,
            String location,
            LocalDateTime fromDate,
            LocalDateTime toDate,
            Integer minRating,
            Integer maxRating,
            Pageable pageable) {

        User user = getUser(email);

        if (fromDate != null && toDate != null
                && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException(
                    "fromDate must be before toDate"
            );
        }

        if ((minRating != null && (minRating < 1 || minRating > 10))
                || (maxRating != null && (maxRating < 1 || maxRating > 10))) {
            throw new IllegalArgumentException(
                    "Ratings must be between 1 and 10"
            );
        }

        if (minRating != null && maxRating != null
                && minRating > maxRating) {
            throw new IllegalArgumentException(
                    "minRating cannot exceed maxRating"
            );
        }

        String normalizedTag =
                tag == null || tag.isBlank()
                        ? null
                        : normalize(tag);

        String normalizedLocation =
                location == null || location.isBlank()
                        ? ""
                        : location.trim();

        boolean hasTag = normalizedTag != null;
        boolean hasFromDate = fromDate != null;
        boolean hasToDate = toDate != null;
        boolean hasMinRating = minRating != null;
        boolean hasMaxRating = maxRating != null;

        Page<Photo> photos;

        if (publicScope) {

            photos = photoRepo.searchVisible(
                    user.getId(),
                    normalizedTag,
                    hasTag,
                    normalizedLocation,
                    fromDate,
                    hasFromDate,
                    toDate,
                    hasToDate,
                    minRating,
                    hasMinRating,
                    maxRating,
                    hasMaxRating,
                    pageable
            );

        } else {

            photos = photoRepo.searchMine(
                    user.getId(),
                    normalizedTag,
                    hasTag,
                    normalizedLocation,
                    fromDate,
                    hasFromDate,
                    toDate,
                    hasToDate,
                    minRating,
                    hasMinRating,
                    maxRating,
                    hasMaxRating,
                    pageable
            );
        }

        return mapPageWithTags(photos);
    }

    // --------------------------------------------------
    // GET SINGLE PHOTO
    // --------------------------------------------------

    @Transactional(readOnly = true)
    public PhotoResponseDto getPhoto(
            Long photoId,
            String email) {

        User user = getUser(email);

        Photo photo = photoRepo.findWithOwnerAndAnnotationById(photoId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Photo not found"));

        checkPhotoAccess(photo, user);

        return map(photo);
    }

    // --------------------------------------------------
    // GET IMAGE
    // --------------------------------------------------

    @Transactional(readOnly = true)
    public Resource getImage(
            Long photoId,
            String email) {

        User user = getUser(email);

        Photo photo = photoRepo.findWithOwnerAndAnnotationById(photoId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Photo not found"));

        checkPhotoAccess(photo, user);

        if (photo.getSource() != PhotoSource.UPLOAD
                || photo.getStoragePath() == null) {
            throw new IllegalArgumentException(
                    "This photo is externally hosted"
            );
        }

        return storage.load(photo.getStoragePath());
    }

    // --------------------------------------------------
    // ACCESS VALIDATION
    // --------------------------------------------------

    private void checkPhotoAccess(Photo photo, User user) {

        if (!photo.getOwner().getId().equals(user.getId())
                && !Boolean.TRUE.equals(
                photo.getOwner().getCollectionPublic())) {

            throw new AccessDeniedException(
                    "This photo belongs to a private collection"
            );
        }
    }

    // --------------------------------------------------
    // DELETE PHOTO
    // --------------------------------------------------

    @Transactional
    public void deletePhoto(
            Long photoId,
            String email) {

        User user = getUser(email);

        Photo photo = photoRepo.findByIdAndOwner_Id(
                        photoId,
                        user.getId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Photo not found"));

        String path = photo.getStoragePath();

        photoRepo.delete(photo);

        afterCommitDelete(path);
    }

    // --------------------------------------------------
    // UPDATE ANNOTATION
    // --------------------------------------------------

    @Transactional
    public PhotoResponseDto updateAnnotation(
            Long photoId,
            PhotoAnnotation updated,
            String email) {

        User user = getUser(email);

        Photo photo = photoRepo.findByIdAndOwner_Id(
                        photoId,
                        user.getId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Photo not found"));

        if (updated.getRating() != null
                && (updated.getRating() < 1 || updated.getRating() > 10)) {
            throw new IllegalArgumentException(
                    "Rating must be between 1 and 10"
            );
        }

        PhotoAnnotation annotation = photo.getAnnotation();

        if (annotation == null) {
            annotation = new PhotoAnnotation();
            photo.setAnnotation(annotation);
            annotation.setPhoto(photo);
        }

        annotation.setLocation(updated.getLocation());
        annotation.setDateTimeTaken(updated.getDateTimeTaken());
        annotation.setReason(updated.getReason());
        annotation.setGoodPoints(updated.getGoodPoints());
        annotation.setBadPoints(updated.getBadPoints());
        annotation.setFutureImprovements(
                updated.getFutureImprovements());
        annotation.setRating(updated.getRating());

        return map(photoRepo.save(photo));
    }

    // --------------------------------------------------
    // UPDATE TAGS
    // --------------------------------------------------

    @Transactional
    public void updateTags(
            Long photoId,
            List<String> tagNames,
            String email) {

        User user = getUser(email);

        Photo photo = photoRepo.findByIdAndOwner_Id(
                        photoId,
                        user.getId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Photo not found"));

        photo.setTags(resolveTags(tagNames));
    }

    // --------------------------------------------------
    // UPDATE COLLECTION VISIBILITY
    // --------------------------------------------------

    @Transactional
    public void updateCollectionVisibility(
            boolean isPublic,
            String email) {

        User user = getUser(email);

        user.setCollectionPublic(isPublic);
        userRepo.save(user);
    }

    // --------------------------------------------------
    // DELETE ACCOUNT
    // --------------------------------------------------

    @Transactional
    public void deleteAccount(String email) {

        User user = getUser(email);

        List<String> paths = user.getPhotos()
                .stream()
                .map(Photo::getStoragePath)
                .filter(path -> path != null)
                .toList();

        userRepo.delete(user);

        paths.forEach(this::afterCommitDelete);
    }

    // --------------------------------------------------
    // BULK FETCH TAGS AND MAP PAGE
    // --------------------------------------------------

    private Page<PhotoResponseDto> mapPageWithTags(
            Page<Photo> photos) {

        List<Long> photoIds = photos.getContent()
                .stream()
                .map(Photo::getId)
                .toList();

        if (photoIds.isEmpty()) {
            return photos.map(this::map);
        }

        Map<Long, Photo> photosWithTags =
                photoRepo.findAllWithTagsByIdIn(photoIds)
                        .stream()
                        .collect(Collectors.toMap(
                                Photo::getId,
                                Function.identity()
                        ));

        return photos.map(photo ->
                map(photosWithTags.getOrDefault(
                        photo.getId(),
                        photo
                ))
        );
    }

    // --------------------------------------------------
    // USER LOOKUP
    // --------------------------------------------------

    private User getUser(String email) {

        return userRepo.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));
    }

    // --------------------------------------------------
    // TITLE VALIDATION
    // --------------------------------------------------

    private void validateTitle(String title) {

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                    "Photo title is required"
            );
        }
    }

    // --------------------------------------------------
    // EXTERNAL URL VALIDATION
    // --------------------------------------------------

    private String validateExternalUrl(String value) {

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Image URL is required"
            );
        }

        URI uri;

        try {
            uri = URI.create(value.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Invalid image URL", e
            );
        }

        String scheme = uri.getScheme();

        if (uri.getHost() == null
                || scheme == null
                || !(scheme.equalsIgnoreCase("http")
                || scheme.equalsIgnoreCase("https"))) {

            throw new IllegalArgumentException(
                    "Image URL must be an absolute HTTP or HTTPS URL"
            );
        }

        return uri.toString();
    }

    // --------------------------------------------------
    // TAG RESOLUTION
    // --------------------------------------------------

    private Set<Tag> resolveTags(List<String> names) {

        Set<Tag> tags = new HashSet<>();

        if (names == null) {
            return tags;
        }

        for (String value : names) {

            if (value == null || value.isBlank()) {
                continue;
            }

            String name = value.trim();

            if (name.length() > 50) {
                throw new IllegalArgumentException(
                        "Tag names must be 50 characters or fewer"
                );
            }

            String normalized = normalize(name);

            Tag tag = tagRepo.findByNormalizedName(normalized)
                    .orElseGet(() -> {
                        Tag created = new Tag();
                        created.setName(name);
                        created.setNormalizedName(normalized);
                        return tagRepo.save(created);
                    });

            tags.add(tag);
        }

        return tags;
    }

    private String normalize(String value) {

        return value.trim().toLowerCase(Locale.ROOT);
    }

    // --------------------------------------------------
    // EXTERNAL PHOTO ANNOTATION
    // --------------------------------------------------

    private PhotoAnnotation annotationFrom(
            ExternalPhotoRequest request) {

        PhotoAnnotation annotation = new PhotoAnnotation();

        annotation.setLocation(request.getLocation());
        annotation.setDateTimeTaken(request.getDateTimeTaken());
        annotation.setReason(request.getReason());
        annotation.setGoodPoints(request.getGoodPoints());
        annotation.setBadPoints(request.getBadPoints());
        annotation.setFutureImprovements(
                request.getFutureImprovements());
        annotation.setRating(request.getRating());

        return annotation;
    }

    // --------------------------------------------------
    // ATTACH ANNOTATION
    // --------------------------------------------------

    private void attachAnnotation(
            Photo photo,
            PhotoAnnotation annotation) {

        if (annotation == null) {
            return;
        }

        if (annotation.getRating() != null
                && (annotation.getRating() < 1
                || annotation.getRating() > 10)) {

            throw new IllegalArgumentException(
                    "Rating must be between 1 and 10"
            );
        }

        annotation.setPhoto(photo);
        photo.setAnnotation(annotation);
    }

    // --------------------------------------------------
    // DTO MAPPING
    // --------------------------------------------------

    public PhotoResponseDto map(Photo photo) {

        List<String> tags = photo.getTags()
                .stream()
                .map(Tag::getName)
                .sorted()
                .toList();

        PhotoAnnotation annotation = photo.getAnnotation();

        return PhotoResponseDto.builder()
                .id(photo.getId())
                .title(photo.getTitle())
                .description(photo.getDescription())
                .imageUrl(
                        photo.getSource() == PhotoSource.UPLOAD
                                ? "/api/photos/" + photo.getId() + "/image"
                                : photo.getImageUrl()
                )
                .username(photo.getOwner().getDisplayName())
                .source(photo.getSource())
                .tags(tags)
                .location(annotation == null
                        ? null : annotation.getLocation())
                .dateTimeTaken(annotation == null
                        ? null : annotation.getDateTimeTaken())
                .reason(annotation == null
                        ? null : annotation.getReason())
                .goodPoints(annotation == null
                        ? null : annotation.getGoodPoints())
                .badPoints(annotation == null
                        ? null : annotation.getBadPoints())
                .futureImprovements(annotation == null
                        ? null : annotation.getFutureImprovements())
                .rating(annotation == null
                        ? null : annotation.getRating())
                .annotationComplete(
                        annotation != null && annotation.isComplete()
                )
                .createdAt(photo.getCreatedAt())
                .build();
    }

    // --------------------------------------------------
    // DELETE UPLOADED FILE ON TRANSACTION ROLLBACK
    // --------------------------------------------------

    private void deleteOnRollback(String path) {

        if (!TransactionSynchronizationManager
                .isSynchronizationActive()) {
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCompletion(int status) {

                        if (status != STATUS_COMMITTED) {
                            storage.delete(path);
                        }
                    }
                }
        );
    }

    // --------------------------------------------------
    // DELETE FILE AFTER DATABASE COMMIT
    // --------------------------------------------------

    private void afterCommitDelete(String path) {

        if (path == null || path.isBlank()) {
            return;
        }

        if (TransactionSynchronizationManager
                .isSynchronizationActive()) {

            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {

                        @Override
                        public void afterCommit() {
                            storage.delete(path);
                        }
                    }
            );

        } else {
            storage.delete(path);
        }
    }
}
