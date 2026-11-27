package io.virinchi.photojournalapp.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import java.util.List;

@Getter @AllArgsConstructor
public class StartupReviewResponse {
    private String type; // INCOMPLETE_ANNOTATIONS or MONTHLY_REASSESSMENT
    private List<ReviewItem> items;

    @Getter @AllArgsConstructor
    public static class ReviewItem {
        private Long reviewId; // null for incomplete annotation prompts
        private PhotoResponseDto photo;
    }
}
