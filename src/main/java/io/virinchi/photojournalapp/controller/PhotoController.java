package io.virinchi.photojournalapp.controller;

import io.virinchi.photojournalapp.dto.ExternalPhotoRequest;
import io.virinchi.photojournalapp.dto.PhotoResponseDto;
import io.virinchi.photojournalapp.dto.PhotoAnnotationRequest;
import io.virinchi.photojournalapp.entity.PhotoAnnotation;
import io.virinchi.photojournalapp.service.PhotoService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaTypeFactory;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/photos")
@RequiredArgsConstructor
public class PhotoController {
    private final PhotoService photoService;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PhotoResponseDto> uploadPhoto(
            @RequestParam("image") MultipartFile image,
            @RequestParam String title,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) List<String> tags,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) LocalDateTime dateTimeTaken,
            @RequestParam(required = false) String reason,
            @RequestParam(required = false) String goodPoints,
            @RequestParam(required = false) String badPoints,
            @RequestParam(required = false) String futureImprovements,
            @RequestParam(required = false) Integer rating,
            Authentication authentication) {
        PhotoAnnotation annotation = annotation(location, dateTimeTaken, reason, goodPoints, badPoints, futureImprovements, rating);
        return ResponseEntity.status(HttpStatus.CREATED).body(photoService.uploadPhoto(
                image, title, description, tags, annotation, authentication.getName()));
    }

    @PostMapping("/external")
    public ResponseEntity<PhotoResponseDto> addExternalPhoto(@RequestBody ExternalPhotoRequest request, Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(photoService.addExternalPhoto(request, authentication.getName()));
    }

    @GetMapping("/mine")
    public Page<PhotoResponseDto> getMine(Authentication authentication, Pageable pageable) {
        return photoService.getMyPhotos(authentication.getName(), pageable);
    }

    @GetMapping("/feed")
    public Page<PhotoResponseDto> getFeed(Authentication authentication, Pageable pageable) {
        return photoService.getPhotosFromOtherUsers(authentication.getName(), pageable);
    }

    @GetMapping("/search")
    public Page<PhotoResponseDto> search(
            @RequestParam(defaultValue = "mine") String scope,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) LocalDateTime fromDate,
            @RequestParam(required = false) LocalDateTime toDate,
            @RequestParam(required = false) Integer minRating,
            @RequestParam(required = false) Integer maxRating,
            Authentication authentication, Pageable pageable) {
        if (!scope.equalsIgnoreCase("mine") && !scope.equalsIgnoreCase("public"))
            throw new IllegalArgumentException("scope must be 'mine' or 'public'");
        return photoService.search(authentication.getName(), scope.equalsIgnoreCase("public"),
                tag, location, fromDate, toDate, minRating, maxRating, pageable);
    }

    @GetMapping("/{photoId}/image")
    public ResponseEntity<Resource> getImage(@PathVariable Long photoId, Authentication authentication) {
        Resource image = photoService.getImage(photoId, authentication.getName());
        MediaType contentType = MediaTypeFactory.getMediaType(image).orElse(MediaType.APPLICATION_OCTET_STREAM);
        return ResponseEntity.ok().contentType(contentType).body(image);
    }

    @GetMapping("/{photoId}")
    public PhotoResponseDto getPhoto(@PathVariable Long photoId, Authentication authentication) {
        return photoService.getPhoto(photoId, authentication.getName());
    }

    @PutMapping("/{photoId}/annotation")
    public PhotoResponseDto updateAnnotation(@PathVariable Long photoId,
            @RequestBody PhotoAnnotationRequest request, Authentication authentication) {
        PhotoAnnotation updated = annotation(request.getLocation(), request.getDateTimeTaken(), request.getReason(),
                request.getGoodPoints(), request.getBadPoints(), request.getFutureImprovements(), request.getRating());
        return photoService.updateAnnotation(photoId, updated, authentication.getName());
    }

    @PutMapping("/{photoId}/tags")
    public ResponseEntity<Void> updateTags(@PathVariable Long photoId, @RequestBody List<String> tags,
            Authentication authentication) {
        photoService.updateTags(photoId, tags, authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{photoId}")
    public ResponseEntity<Void> deletePhoto(@PathVariable Long photoId, Authentication authentication) {
        photoService.deletePhoto(photoId, authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/collection-visibility")
    public ResponseEntity<Void> setCollectionVisibility(@RequestParam boolean isPublic, Authentication authentication) {
        photoService.updateCollectionVisibility(isPublic, authentication.getName());
        return ResponseEntity.noContent().build();
    }

    private PhotoAnnotation annotation(String location, LocalDateTime dateTimeTaken, String reason,
            String goodPoints, String badPoints, String futureImprovements, Integer rating) {
        PhotoAnnotation a = new PhotoAnnotation();
        a.setLocation(location); a.setDateTimeTaken(dateTimeTaken); a.setReason(reason);
        a.setGoodPoints(goodPoints); a.setBadPoints(badPoints); a.setFutureImprovements(futureImprovements);
        a.setRating(rating); return a;
    }
}
