package com.example.ecommerce.inventory.repository;

import com.example.ecommerce.inventory.model.InventoryItem;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface InventoryRepository extends JpaRepository<InventoryItem, Long> {

    Optional<InventoryItem> findBySkuCode(String skuCode);

    /**
     * Row-locks the requested SKUs for the rest of the transaction so two concurrent orders
     * cannot both take the last unit. Sorted by SKU so concurrent callers lock in the same order (no deadlock).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<InventoryItem> findBySkuCodeInOrderBySkuCode(Collection<String> skuCodes);
}
