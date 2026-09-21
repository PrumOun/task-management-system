package com.odev.task_management_system.attachment.service;

import org.springframework.core.io.Resource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
public class FileStorageService {
    private final Path storageRoot;

    public FileStorageService(@Value("${app.upload.dir}") String uploadDir) {
        this.storageRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(storageRoot);
        } catch (IOException e) {
            throw new IllegalStateException("Could not create upload directory: " + storageRoot, e);
        }
    }

    public String store(MultipartFile file){
        String originalFilename = file.getOriginalFilename();
        String extension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf('.'));
        }

        // Generated name, never the client-supplied filename — see explanation below
        String storedFilename = UUID.randomUUID() + extension;

        try {
            Path target = storageRoot.resolve(storedFilename).normalize();
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            return storedFilename;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to store file", e);
        }
    }

    public Resource load(String storedFilename) {
        try {
            Path filePath = storageRoot.resolve(storedFilename).normalize();

            // Defense against path traversal
            if (!filePath.startsWith(storageRoot)) {
                throw new IllegalStateException("Invalid file path");
            }

            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new IllegalStateException("File not found: " + storedFilename);
            }
            return resource;
        } catch (MalformedURLException e) {
            throw new IllegalStateException("Failed to load file", e);
        }
    }

    public void delete(String storedFilename) {
        try {
            Path filePath = storageRoot.resolve(storedFilename).normalize();

            // Defense against path traversal
            if (!filePath.startsWith(storageRoot)) {
                throw new IllegalStateException("Invalid file path");
            }

            Files.deleteIfExists(filePath);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to delete file", e);
        }
    }
}
