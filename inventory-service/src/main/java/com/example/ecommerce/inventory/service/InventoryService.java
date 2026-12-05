package com.example.ecommerce.inventory.service;

import com.example.ecommerce.inventory.dto.StockItem;
import com.example.ecommerce.inventory.dto.StockLevel;
import com.example.ecommerce.inventory.exception.InsufficientStockException;
import com.example.ecommerce.inventory.exception.SkuNotFoundException;
import com.example.ecommerce.inventory.model.InventoryItem;
import com.example.ecommerce.inventory.repository.InventoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class InventoryService {

    private final InventoryRepository repository;

    public InventoryService(InventoryRepository repository) {
        this.repository = repository;
    }

    public List<StockLevel> findAll() {
        return repository.findAll().stream().map(StockLevel::from).toList();
    }

    public StockLevel findBySku(String skuCode) {
        return repository.findBySkuCode(skuCode)
                .map(StockLevel::from)
                .orElseThrow(() -> new SkuNotFoundException(skuCode));
    }

    /** Sets the absolute stock level for a SKU, creating the record if needed. */
    @Transactional
    public StockLevel setStock(String skuCode, int quantity) {
        InventoryItem item = repository.findBySkuCode(skuCode)
                .orElseGet(() -> new InventoryItem(skuCode, 0));
        item.setQuantity(quantity);
        return StockLevel.from(repository.save(item));
    }

    /**
     * All-or-nothing: either every line is reserved, or nothing changes and
     * an {@link InsufficientStockException} lists every line that fell short.
     */
    @Transactional
    public void reserve(List<StockItem> items) {
        Map<String, Integer> wanted = merge(items);
        Map<String, InventoryItem> stock = lockAll(wanted);

        List<String> problems = new ArrayList<>();
        wanted.forEach((sku, qty) -> {
            InventoryItem item = stock.get(sku);
            if (item == null) {
                problems.add(sku + " (not stocked)");
            } else if (!item.canReserve(qty)) {
                problems.add(sku + " (requested " + qty + ", available " + item.getQuantity() + ")");
            }
        });
        if (!problems.isEmpty()) {
            throw new InsufficientStockException("Insufficient stock: " + String.join(", ", problems));
        }

        wanted.forEach((sku, qty) -> stock.get(sku).reserve(qty));
    }

    /** Puts stock back, e.g. when an order is cancelled. Unknown SKUs are rejected. */
    @Transactional
    public void release(List<StockItem> items) {
        Map<String, Integer> returned = merge(items);
        Map<String, InventoryItem> stock = lockAll(returned);
        returned.keySet().stream()
                .filter(sku -> !stock.containsKey(sku))
                .findFirst()
                .ifPresent(sku -> { throw new SkuNotFoundException(sku); });
        returned.forEach((sku, qty) -> stock.get(sku).release(qty));
    }

    /** Combines repeated SKUs in one request so "2 x A" and "3 x A" are checked as "5 x A". */
    private static Map<String, Integer> merge(List<StockItem> items) {
        return items.stream().collect(Collectors.toMap(
                StockItem::skuCode, StockItem::quantity, Integer::sum, TreeMap::new));
    }

    private Map<String, InventoryItem> lockAll(Map<String, Integer> bySku) {
        return repository.findBySkuCodeInOrderBySkuCode(bySku.keySet()).stream()
                .collect(Collectors.toMap(InventoryItem::getSkuCode, Function.identity()));
    }
}
