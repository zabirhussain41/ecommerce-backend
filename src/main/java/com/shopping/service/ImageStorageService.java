package com.shopping.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class ImageStorageService {
    private static final Set<String> ALLOWED_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp", "image/gif", "image/avif");
    private static final long MAX_SIZE = 10L * 1024 * 1024;
    private final Cloudinary cloudinary;

    public ImageStorageService(Cloudinary cloudinary) {
        this.cloudinary = cloudinary;
    }

    public UploadedImage store(MultipartFile file) {
        validate(file);
        try {
            Map<?, ?> result = cloudinary.uploader().upload(file.getBytes(), ObjectUtils.asMap(
                    "folder", "peter-store/products",
                    "resource_type", "image",
                    "overwrite", false));
            Object url = result.get("secure_url");
            Object publicId = result.get("public_id");
            if (url == null || publicId == null) {
                throw new IllegalStateException("Cloudinary returned an incomplete upload response");
            }
            return new UploadedImage(url.toString(), publicId.toString());
        } catch (Exception e) {
            throw new IllegalStateException("Cloudinary image upload failed", e);
        }
    }

    public void deleteByPublicId(String publicId) {
        if (publicId == null || publicId.isBlank()) return;
        try {
            cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
        } catch (Exception e) {
            throw new IllegalStateException("Cloudinary image deletion failed", e);
        }
    }

    private void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("Image file is required");
        if (file.getSize() > MAX_SIZE) throw new IllegalArgumentException("Image exceeds 10 MB limit");
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Unsupported image type: " + contentType);
        }
    }

    public record UploadedImage(String url, String publicId) { }
}
