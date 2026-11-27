package io.virinchi.photojournalapp.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface PhotoStorageService {
    String store(MultipartFile image);
    Resource load(String storagePath);
    void delete(String storagePath);
}
