package com.shopping.service;

import com.shopping.model.Product;
import com.shopping.model.ProductImage;
import com.shopping.repository.ProductImageRepository;
import com.shopping.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

@Service
public class ProductImageService {
    private final ProductImageRepository imageRepository;
    private final ProductRepository productRepository;
    private final ImageStorageService storageService;

    public ProductImageService(ProductImageRepository imageRepository, ProductRepository productRepository,
                               ImageStorageService storageService) {
        this.imageRepository = imageRepository;
        this.productRepository = productRepository;
        this.storageService = storageService;
    }

    @Transactional
    public ProductImage upload(Integer productId, MultipartFile file, boolean primary) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found: " + productId));
        ImageStorageService.UploadedImage uploaded = storageService.store(file);
        List<ProductImage> existing = imageRepository.findByProductIdOrderBySortOrderAscIdAsc(productId);

        ProductImage image = new ProductImage();
        image.setProduct(product);
        image.setUrl(uploaded.url());
        image.setPublicId(uploaded.publicId());
        image.setSortOrder(existing.isEmpty() ? 0 : existing.get(existing.size() - 1).getSortOrder() + 1);
        image.setPrimaryImage(existing.isEmpty() || primary);
        imageRepository.save(image);

        if (image.isPrimaryImage()) {
            existing.stream().filter(ProductImage::isPrimaryImage).forEach(other -> other.setPrimaryImage(false));
            product.setImageUrl(image.getUrl());
            productRepository.save(product);
        }
        return image;
    }

    @Transactional
    public List<ProductImage> uploadMany(Integer productId, MultipartFile[] files) {
        if (files == null || files.length == 0) throw new IllegalArgumentException("At least one image is required");
        List<ProductImage> uploaded = new ArrayList<>();
        for (int i = 0; i < files.length; i++) uploaded.add(upload(productId, files[i], i == 0));
        return uploaded;
    }

    @Transactional
    public void delete(Integer productId, Integer imageId) {
        ProductImage image = imageRepository.findById(imageId)
                .orElseThrow(() -> new RuntimeException("Image not found: " + imageId));
        if (image.getProduct() == null || !image.getProduct().getId().equals(productId)) {
            throw new RuntimeException("Image does not belong to product " + productId);
        }
        boolean wasPrimary = image.isPrimaryImage();
        String publicId = image.getPublicId();
        imageRepository.delete(image);
        storageService.deleteByPublicId(publicId);

        Product product = productRepository.findById(productId).orElse(null);
        if (product != null && wasPrimary) {
            List<ProductImage> remaining = imageRepository.findByProductIdOrderBySortOrderAscIdAsc(productId);
            if (remaining.isEmpty()) product.setImageUrl(null);
            else {
                ProductImage next = remaining.get(0);
                next.setPrimaryImage(true);
                product.setImageUrl(next.getUrl());
            }
            productRepository.save(product);
        }
    }

    @Transactional
    public ProductImage setPrimary(Integer productId, Integer imageId) {
        ProductImage selected = imageRepository.findById(imageId)
                .orElseThrow(() -> new RuntimeException("Image not found: " + imageId));
        if (selected.getProduct() == null || !selected.getProduct().getId().equals(productId)) {
            throw new RuntimeException("Image does not belong to product " + productId);
        }
        List<ProductImage> images = imageRepository.findByProductIdOrderBySortOrderAscIdAsc(productId);
        for (ProductImage image : images) image.setPrimaryImage(image.getId().equals(imageId));
        Product product = productRepository.findById(productId).orElseThrow();
        product.setImageUrl(selected.getUrl());
        productRepository.save(product);
        return selected;
    }

    @Transactional
    public List<ProductImage> reorder(Integer productId, List<Integer> orderedIds) {
        List<ProductImage> images = imageRepository.findByProductIdOrderBySortOrderAscIdAsc(productId);
        for (int i = 0; i < orderedIds.size(); i++) {
            Integer imageId = orderedIds.get(i);
            images.stream().filter(image -> image.getId().equals(imageId)).findFirst()
                    .ifPresent(image -> image.setSortOrder(i));
        }
        return imageRepository.findByProductIdOrderBySortOrderAscIdAsc(productId);
    }
}
