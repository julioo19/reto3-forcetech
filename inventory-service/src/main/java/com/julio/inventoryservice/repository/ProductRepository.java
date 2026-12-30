package com.julio.inventoryservice.repository;

import com.julio.inventoryservice.domain.Product;
import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface ProductRepository extends ReactiveCrudRepository<Product, Long> {

    @Modifying
    @Query("UPDATE products SET stock = stock - :quantity, updated_at = NOW() " +
            "WHERE id_product = :id AND :quantity > 0 AND stock >= :quantity")
    Mono<Integer> decreaseStock(Long id, int quantity);

    @Modifying
    @Query("UPDATE products SET stock = stock + :quantity, updated_at = NOW() " +
            "WHERE id_product = :id AND :quantity > 0")
    Mono<Integer> increaseStock(Long id, int quantity);

}
