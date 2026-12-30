package com.julio.inventoryservice.domain;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "products")
public class Product {

    @Id
    @Column("id_product")
    private Long idProduct;

    private String sku;

    @Column("name")
    private String productName;

    @Column("price")
    private BigDecimal productPrice;

    private Integer stock;

    private Instant createdAt;

    private Instant updatedAt;
}
