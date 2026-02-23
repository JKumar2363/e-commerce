package com.example.product.controller;

import com.example.product.dto.*;
import com.example.product.entity.Product;
import com.example.product.service.ProductService;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/products")
public class ProductController {

    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<?> create(
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody CreateProductRequest request)
    {
        return ResponseEntity.ok(service.create(request, userId));
    }

    @GetMapping
    public List<Product> getAll() {
        return service.getAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getOne(@PathVariable Long id) {
        Product product = service.getById(id);
        if (product == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(product);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long id,
            @Valid @RequestBody UpdateProductRequest request
    )
    {
        Product updated = service.update(id, request);
        if (updated == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(updated);
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(
            @RequestHeader("X-User-Role") String role,
            @PathVariable Long id
    ) {
        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(403).body("Only ADMIN can delete products");
        }

        boolean deleted = service.delete(id);
        if (!deleted) return ResponseEntity.notFound().build();

        return ResponseEntity.noContent().build(); // 204
    }
}
