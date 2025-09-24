package com.patwal.ecommerce.product_service.repo;

import com.patwal.ecommerce.product_service.model.Product;
import feign.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductRepo extends JpaRepository<Product, Integer> {

    @Query("SELECT p FROM Product p WHERE " +
            "LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "LOWER(p.description) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "LOWER(p.brand) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "LOWER(p.category) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    List<Product> searchProducts(String keyword);

    List<Product> findBySellerId(int sellerid);

    List<Product> findByCategory(String category);

    @Modifying
    @Query("update Product p set p.stockQuantity = p.stockQuantity - :qty " +
            "where p.id = :productId and p.stockQuantity >= :qty")
    int decrementStockIfEnough(@Param("productId") int productId, @Param("qty") int qty);
}
