package io.virinchi.photojournalapp.service;

import io.virinchi.photojournalapp.dto.PhotoResponseDto;
import io.virinchi.photojournalapp.dto.StartupReviewResponse;
import io.virinchi.photojournalapp.entity.Photo;
import io.virinchi.photojournalapp.entity.PhotoAnnotation;
import io.virinchi.photojournalapp.entity.PhotoReview;
import io.virinchi.photojournalapp.entity.User;
import io.virinchi.photojournalapp.repository.PhotoRepo;
import io.virinchi.photojournalapp.repository.PhotoReviewRepo;
import io.virinchi.photojournalapp.repository.UserRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class PhotoReviewService {
    private final UserRepo userRepo;
    private final PhotoRepo photoRepo;
    private final PhotoReviewRepo reviewRepo;
    private final PhotoService photoService;

    /** Called once by the frontend when an authenticated user opens the application. */
    @Transactional
    public StartupReviewResponse getStartupPrompts(String email) {
        User user = userRepo.findByEmail(email).orElseThrow(() -> new IllegalArgumentException("User not found"));
        List<Photo> allPhotos = photoRepo.findByOwner_Id(user.getId());
        List<Photo> incomplete = allPhotos.stream().filter(p -> {
            PhotoAnnotation a = p.getAnnotation();
            return a == null || !a.isComplete();
        }).toList();

        if (!incomplete.isEmpty()) {
            List<Photo> selected = randomSample(incomplete, sampleSize(incomplete.size()));
            List<StartupReviewResponse.ReviewItem> items = selected.stream()
                    .map(p -> new StartupReviewResponse.ReviewItem(null, photoService.map(p))).toList();
            return new StartupReviewResponse("INCOMPLETE_ANNOTATIONS", items);
        }

        if (allPhotos.isEmpty()) return new StartupReviewResponse("NO_PHOTOS", List.of());
        Instant startOfToday = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant();
        List<PhotoReview> todaysBatch = reviewRepo.findByPhoto_Owner_IdAndPresentedAtGreaterThanEqual(user.getId(), startOfToday);
        if (!todaysBatch.isEmpty()) {
            List<StartupReviewResponse.ReviewItem> pending = todaysBatch.stream()
                    .filter(r -> r.getCompletedAt() == null)
                    .map(r -> new StartupReviewResponse.ReviewItem(r.getId(), photoService.map(r.getPhoto())))
                    .toList();
            return new StartupReviewResponse("MONTHLY_REASSESSMENT", pending);
        }

        Instant cutoff = Instant.now().minus(30, ChronoUnit.DAYS);
        Set<Long> recentlyPresented = new HashSet<>(reviewRepo.findRecentlyPresentedPhotoIds(user.getId(), cutoff));
        List<Photo> eligible = allPhotos.stream().filter(p -> !recentlyPresented.contains(p.getId())).toList();
        if (eligible.isEmpty()) return new StartupReviewResponse("MONTHLY_REASSESSMENT", List.of());

        List<Photo> selected = randomSample(eligible, sampleSize(allPhotos.size()));
        List<StartupReviewResponse.ReviewItem> items = new ArrayList<>();
        for (Photo photo : selected) {
            PhotoReview review = new PhotoReview();
            review.setPhoto(photo);
            review = reviewRepo.save(review);
            items.add(new StartupReviewResponse.ReviewItem(review.getId(), photoService.map(photo)));
        }
        return new StartupReviewResponse("MONTHLY_REASSESSMENT", items);
    }

    @Transactional
    public void completeReview(Long reviewId, String email) {
        User user = userRepo.findByEmail(email).orElseThrow(() -> new IllegalArgumentException("User not found"));
        PhotoReview review = reviewRepo.findByIdAndPhoto_Owner_Id(reviewId, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Review not found"));
        if (review.getCompletedAt() == null) review.setCompletedAt(Instant.now());
    }

    private int sampleSize(int total) {
        return Math.min(total, (int) Math.ceil(Math.sqrt(total + 1.0)));
    }

    private List<Photo> randomSample(List<Photo> source, int count) {
        List<Photo> copy = new ArrayList<>(source);
        Collections.shuffle(copy);
        return copy.subList(0, Math.min(count, copy.size()));
    }
}
