package com.jodysv.backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.UriComponentsBuilder;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Paths;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class ImageService {

    private static final long MAX_IMAGE_SIZE = 10 * 1024 * 1024;
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp"
    );
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            ".jpg",
            ".jpeg",
            ".png",
            ".webp"
    );

    private final JdbcTemplate jdbcTemplate;
    private final String publicApiUrl;

    public ImageService(
            JdbcTemplate jdbcTemplate,
            @Value("${app.public-api-url:https://jodysv1.onrender.com}") String publicApiUrl
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.publicApiUrl = publicApiUrl.replaceAll("/+$", "");
    }

    public String saveImage(MultipartFile file, String category) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select an image.");
        }

        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new IllegalArgumentException(
                    "Image is too large. Maximum size is 10 MB."
            );
        }

        String contentType = file.getContentType();
        if (contentType == null ||
                !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new IllegalArgumentException(
                    "Only JPG, PNG, and WEBP images are allowed."
            );
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new IllegalArgumentException("Invalid filename.");
        }

        String extension = getExtension(originalFilename);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Invalid image extension.");
        }

        if (!isRealImage(file)) {
            throw new IllegalArgumentException(
                    "The uploaded file is not a valid image."
            );
        }

        String safeCategory = sanitizeCategory(category);
        String filename = UUID.randomUUID() + extension;
        jdbcTemplate.update(
                """
                        INSERT INTO uploaded_images
                            (category, filename, content_type, image_data)
                        VALUES (?, ?, ?, ?)
                        """,
                safeCategory,
                filename,
                contentType.toLowerCase(),
                file.getBytes()
        );
        return filename;
    }

    public List<ImageInfo> getImages(String category) {
        String safeCategory = sanitizeCategory(category);
        return jdbcTemplate.query(
                """
                        SELECT filename
                        FROM uploaded_images
                        WHERE category = ?
                        ORDER BY created_at DESC, filename DESC
                        """,
                (resultSet, rowNumber) -> new ImageInfo(
                        resultSet.getString("filename"),
                        getImageUrl(safeCategory, resultSet.getString("filename"))
                ),
                safeCategory
        );
    }

    public ImageData getImage(String category, String filename) {
        String safeCategory = sanitizeCategory(category);
        String safeFilename = sanitizeFilename(filename);
        List<ImageData> results = jdbcTemplate.query(
                """
                        SELECT content_type, image_data
                        FROM uploaded_images
                        WHERE category = ? AND filename = ?
                        """,
                (resultSet, rowNumber) -> new ImageData(
                        resultSet.getString("content_type"),
                        resultSet.getBytes("image_data")
                ),
                safeCategory,
                safeFilename
        );
        return results.isEmpty() ? null : results.get(0);
    }

    public void deleteImage(String category, String filename) {
        jdbcTemplate.update(
                """
                        DELETE FROM uploaded_images
                        WHERE category = ? AND filename = ?
                        """,
                sanitizeCategory(category),
                sanitizeFilename(filename)
        );
    }

    public String getImageUrl(String category, String filename) {
        return UriComponentsBuilder.fromUriString(publicApiUrl)
                .pathSegment(
                        "api",
                        "images",
                        sanitizeCategory(category),
                        sanitizeFilename(filename)
                )
                .build()
                .encode()
                .toUriString();
    }

    private boolean isRealImage(MultipartFile file) throws IOException {
        try (InputStream inputStream = file.getInputStream()) {
            BufferedImage image = ImageIO.read(inputStream);
            return image != null;
        }
    }

    private String getExtension(String filename) {
        int lastDot = filename.lastIndexOf('.');
        if (lastDot == -1) {
            return "";
        }
        return filename.substring(lastDot).toLowerCase();
    }

    private String sanitizeCategory(String category) {
        if (category == null || category.isBlank()) {
            return "other";
        }

        String cleaned = category
                .toLowerCase()
                .trim()
                .replaceAll("[^a-z0-9-]", "");
        return switch (cleaned) {
            case "wedding" -> "wedding";
            case "birthday" -> "birthday";
            case "christening" -> "christening";
            case "other" -> "other";
            default -> throw new IllegalArgumentException("Invalid category.");
        };
    }

    private String sanitizeFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            throw new IllegalArgumentException("Invalid filename.");
        }

        String safeFilename = Paths.get(filename).getFileName().toString();
        if (!safeFilename.equals(filename) ||
                !safeFilename.matches("[a-f0-9-]+\\.(jpg|jpeg|png|webp)")) {
            throw new IllegalArgumentException("Invalid filename.");
        }
        return safeFilename;
    }

    public record ImageInfo(String filename, String url) {
    }

    public record ImageData(String contentType, byte[] bytes) {
    }
}
