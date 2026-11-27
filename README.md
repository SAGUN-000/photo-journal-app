# PhotoJournal App

Spring Boot 4 / Java 21 backend for a multi-user photo journal.

## Before running

The archive originally contained database credentials and a JWT signing secret in `application.properties`. Those values have been removed from the project configuration. **Rotate both credentials in Neon and generate a new JWT secret before running this version.** Any previously issued JWTs signed with the old key should be treated as compromised.

1. Use `.env.example` as a template for the required variables. Spring Boot does **not** automatically load a plain `.env` file; export the variables in your shell or enter them in your IDE run configuration.
2. Set `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` to the rotated database credentials.
3. Generate a new secret with `openssl rand -base64 32` and set it as `JWT_SECRET`.
4. Set `FRONTEND_ORIGIN` to the exact frontend origin.
5. Run `./mvnw spring-boot:run` on macOS/Linux or `mvnw.cmd spring-boot:run` on Windows.

The application expects PostgreSQL. `spring.jpa.hibernate.ddl-auto=update` is retained for development; use versioned migrations before production.

## Main API

All `/api/**` routes require `Authorization: Bearer <JWT>` except signup and login.

### Authentication

- `POST /api/auth/signup` — create a USER account.
- `POST /api/auth/login` — authenticate with email/password; returns a JWT and user ID.
- `DELETE /api/auth/me` — delete the authenticated account, its photos, annotations, and review history.

### Photos

- `POST /api/photos/upload` — multipart upload. Required: `image`, `title`. Optional: `description`, repeated `tags`, `location`, `dateTimeTaken` (ISO local date-time), `reason`, `goodPoints`, `badPoints`, `futureImprovements`, `rating`.
- `POST /api/photos/external` — JSON body to add an externally hosted HTTP(S) image URL with optional tags and annotation fields.
- `GET /api/photos/mine` — current user's paginated photos.
- `GET /api/photos/feed` — newest photos from other users whose collections are public.
- `GET /api/photos/{photoId}` — view a photo and its annotation; private collections are owner-only.
- `GET /api/photos/{photoId}/image` — retrieve an uploaded image. This route enforces the same collection visibility rules.
- `DELETE /api/photos/{photoId}` — delete an owned photo and its stored file.
- `PUT /api/photos/{photoId}/annotation` — replace the annotation fields (omitted fields become null).
- `PUT /api/photos/{photoId}/tags` — replace the photo's tag list.
- `PATCH /api/photos/collection-visibility?isPublic=true|false` — change collection visibility.

### Search

`GET /api/photos/search` supports:

- `scope=mine` (default): search the authenticated user's own collection.
- `scope=public`: search the user's own photos plus photos in public collections.
- Optional `tag`, `location`, `fromDate`, `toDate`, `minRating`, and `maxRating` filters.
- Standard Spring pagination parameters: `page`, `size`, and `sort`.

Date parameters use ISO-8601 local date-time, for example `fromDate=2026-01-01T00:00:00`.

### Startup reflection prompts

The frontend should call `GET /api/reviews/startup` once when an authenticated user opens the app:

- If incomplete annotations exist, the API returns a random sample sized `ceil(sqrt(incompleteCount + 1))`, capped at the number of incomplete photos.
- If all annotations are complete, it returns a random sample of photos not presented during the previous 30 days. A photo is marked as presented when selected.
- Repeated requests on the same day return the still-pending monthly batch rather than creating another batch.
- `POST /api/reviews/{reviewId}/complete` marks a monthly reassessment as completed.
- Incomplete-annotation prompts are not monthly reviews; they remain eligible until their annotation is complete.

The backend cannot display a dialog in a user's browser merely because the Spring server process starts. The frontend triggers this per-user startup endpoint after login/app initialization.

## Uploaded image rendering

Uploaded images are deliberately not exposed as public static files. `imageUrl` for an uploaded photo points to `/api/photos/{id}/image`, which requires a JWT and checks collection visibility. A browser `<img>` element does not attach a Bearer token automatically; the frontend should fetch the image with its Authorization header and render the returned Blob via an object URL. External image URLs remain direct URLs.

## Implementation notes

- `PhotoRepo` uses entity graphs for `owner` and `annotation`, avoiding per-photo selects for those relationships in paginated retrieval.
- `Photo.tags` uses Hibernate batch fetching (`@BatchSize(50)`) to avoid one tag query per photo. Do not add a collection `JOIN FETCH` to a pageable query; that can break pagination.
- Tags are globally shared by normalized name; deleting a photo does not delete shared tags.
- Uploaded files are stored locally under `PHOTO_STORAGE_DIR`; use persistent storage in deployment. External image URLs remain hosted by the third party, so collection privacy cannot revoke access to an external URL that someone already knows.
- The current project has no Flyway/Liquibase migrations, automated integration coverage, or cloud object-storage adapter yet.
