package com.apigateway.product_service;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    // search products by name
    List<Product> findByNameContaining(String name);

    // get products within price range
    List<Product> findByPriceLessThanEqual(Double price);
}