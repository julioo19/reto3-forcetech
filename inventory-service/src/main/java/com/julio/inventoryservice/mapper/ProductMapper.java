package com.julio.inventoryservice.mapper;


import com.julio.inventoryservice.domain.Product;
import com.julio.inventoryservice.dto.ProductResponse;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ProductMapper {
    ProductResponse toProductResponse(Product product);
}
