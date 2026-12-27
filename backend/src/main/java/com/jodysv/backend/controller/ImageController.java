package com.jodysv.backend.controller;

import com.jodysv.backend.service.ImageService;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/images")

public class ImageController {

    private final ImageService imageService;

    public ImageController(ImageService imageService) {
        this.imageService = imageService;
    }


    // ==========================================
    // UPLOAD
    // ==========================================

    @PostMapping("/upload")
    public ResponseEntity<?> uploadImage(
            @RequestParam("image") MultipartFile image,
            @RequestParam(defaultValue = "other") String category) {

        try {

            String filename =
                    imageService.saveImage(
                            image,
                            category
                    );

            String url =
                    imageService.getImageUrl(
                            category,
                            filename
                    );

            return ResponseEntity.ok(
                    Map.of(
                            "success", true,
                            "message",
                            "Image uploaded successfully.",
                            "filename",
                            filename,
                            "category",
                            category,
                            "url",
                            url
                    )
            );

        } catch (IllegalArgumentException e) {

            return ResponseEntity
                    .badRequest()
                    .body(
                            Map.of(
                                    "success", false,
                                    "message",
                                    e.getMessage()
                            )
                    );

        } catch (IOException | IllegalStateException e) {

            return ResponseEntity
                    .internalServerError()
                    .body(
                            Map.of(
                                    "success", false,
                                    "message",
                                    e.getMessage()
                            )
                    );
        }
    }


    // ==========================================
    // GET IMAGES
    // ==========================================

    @GetMapping
    public ResponseEntity<?> getImages(
            @RequestParam(defaultValue = "other")
            String category) {

        try {

            List<ImageService.ImageInfo> images =
                    imageService.getImages(
                            category
                    );

            return ResponseEntity.ok(
                    Map.of(
                            "success", true,
                            "category", category,
                            "images", images
                    )
            );

        } catch (IllegalArgumentException e) {

            return ResponseEntity
                    .badRequest()
                    .body(
                            Map.of(
                                    "success", false,
                                    "message",
                                    e.getMessage()
                            )
                    );

        } catch (IllegalStateException e) {

            return ResponseEntity
                    .internalServerError()
                    .body(
                            Map.of(
                                    "success", false,
                                    "message",
                                    e.getMessage()
                            )
                    );
        }
    }

    @GetMapping("/{category}/{filename}")
    public ResponseEntity<byte[]> getImage(
            @PathVariable String category,
            @PathVariable String filename) {
        try {
            ImageService.ImageData image =
                    imageService.getImage(category, filename);
            if (image == null) {
                return ResponseEntity.notFound().build();
            }

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(image.contentType()))
                    .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePublic())
                    .body(image.bytes());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }


    // ==========================================
    // DELETE
    // ==========================================

    @DeleteMapping
    public ResponseEntity<?> deleteImage(
            @RequestParam String category,
            @RequestParam String filename) {

        try {

            imageService.deleteImage(
                    category,
                    filename
            );

            return ResponseEntity.ok(
                    Map.of(
                            "success", true,
                            "message",
                            "Image deleted successfully."
                    )
            );

        } catch (IllegalArgumentException e) {

            return ResponseEntity
                    .badRequest()
                    .body(
                            Map.of(
                                    "success", false,
                                    "message",
                                    e.getMessage()
                            )
                    );

        } catch (IllegalStateException e) {

            return ResponseEntity
                    .internalServerError()
                    .body(
                            Map.of(
                                    "success", false,
                                    "message",
                                    e.getMessage()
                            )
                    );
        }
    }
}
