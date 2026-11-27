package io.virinchi.photojournalapp.controller;

import io.virinchi.photojournalapp.dto.StartupReviewResponse;
import io.virinchi.photojournalapp.service.PhotoReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class PhotoReviewController {
    private final PhotoReviewService reviewService;

    @GetMapping("/startup")
    public ResponseEntity<StartupReviewResponse> getStartupPrompts(Authentication authentication) {
        return ResponseEntity.ok(reviewService.getStartupPrompts(authentication.getName()));
    }

    @PostMapping("/{reviewId}/complete")
    public ResponseEntity<Void> completeReview(@PathVariable Long reviewId, Authentication authentication) {
        reviewService.completeReview(reviewId, authentication.getName());
        return ResponseEntity.noContent().build();
    }
}
