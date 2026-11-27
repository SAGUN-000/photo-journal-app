package io.virinchi.photojournalapp.service;

import io.virinchi.photojournalapp.exception.StorageException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.UUID;

@Service
public class LocalPhotoStorageService implements PhotoStorageService {
    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png", "image/webp", "image/gif");
    private final Path uploadRoot;

    public LocalPhotoStorageService(@Value("${photo.storage-dir:./uploads}") String storageDir) {
        this.uploadRoot = Paths.get(storageDir).toAbsolutePath().normalize();
        try { Files.createDirectories(uploadRoot); }
        catch (IOException e) { throw new StorageException("Could not initialize photo storage", e); }
    }

    @Override
    public String store(MultipartFile image) {
        if (image == null || image.isEmpty()) throw new IllegalArgumentException("Image file is required");
        if (image.getContentType() == null || !ALLOWED_TYPES.contains(image.getContentType().toLowerCase()))
            throw new IllegalArgumentException("Only JPEG, PNG, WEBP, and GIF images are supported");
        String extension = StringUtils.getFilenameExtension(image.getOriginalFilename());
        String filename = UUID.randomUUID() + (extension == null ? "" : "." + extension.replaceAll("[^A-Za-z0-9]", ""));
        Path destination = uploadRoot.resolve(filename).normalize();
        if (!destination.startsWith(uploadRoot)) throw new IllegalArgumentException("Invalid filename");
        try { image.transferTo(destination); return filename; }
        catch (IOException e) { throw new StorageException("Could not store uploaded image", e); }
    }

    @Override
    public Resource load(String storagePath) {
        if (storagePath == null || storagePath.isBlank()) throw new IllegalArgumentException("Photo storage path is missing");
        Path file = uploadRoot.resolve(storagePath).normalize();
        if (!file.startsWith(uploadRoot)) throw new IllegalArgumentException("Invalid storage path");
        try {
            Resource resource = new UrlResource(file.toUri());
            if (!resource.exists() || !resource.isReadable()) throw new StorageException("Stored image was not found", null);
            return resource;
        } catch (IOException e) { throw new StorageException("Could not read stored image", e); }
    }

    @Override
    public void delete(String storagePath) {
        if (storagePath == null || storagePath.isBlank()) return;
        Path file = uploadRoot.resolve(storagePath).normalize();
        if (!file.startsWith(uploadRoot)) throw new IllegalArgumentException("Invalid storage path");
        try { Files.deleteIfExists(file); }
        catch (IOException e) { throw new StorageException("Could not delete stored image", e); }
    }
}
