package com.julio.inventoryservice.service.impl;

import com.julio.inventoryservice.domain.Product;
import com.julio.inventoryservice.dto.AvailabilityResponse;
import com.julio.inventoryservice.dto.ProductResponse;
import com.julio.inventoryservice.exception.InvalidQuantityException;
import com.julio.inventoryservice.exception.ProductNotFoundException;
import com.julio.inventoryservice.mapper.ProductMapper;
import com.julio.inventoryservice.repository.ProductRepository;
import com.julio.inventoryservice.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {
    private final ProductRepository productRepository;
    private final ProductMapper productMapper;

    @Override
    public Flux<ProductResponse> findAll() {
        return productRepository.findAll()
                .map(productMapper::toProductResponse);
    }

    @Override
    public Mono<ProductResponse> findById(Long id) {
        return findProduct(id)
                .map(productMapper::toProductResponse);
    }

    @Override
    public Mono<AvailabilityResponse> checkAvailability(Long productId, int quantity) {
        if (quantity <= 0) {
            return Mono.error(new InvalidQuantityException(quantity));
        }
        return findProduct(productId)
                .map(product -> new AvailabilityResponse(
                        productId,
                        quantity,
                        product.getStock(),
                        product.getStock() >= quantity
                ));
    }


    private Mono<Product> findProduct(Long id) {
        return productRepository.findById(id)
                .switchIfEmpty(Mono.error(() -> new ProductNotFoundException(id)));
    }
}
