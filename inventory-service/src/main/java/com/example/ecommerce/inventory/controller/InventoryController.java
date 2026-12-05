package com.example.ecommerce.inventory.controller;

import com.example.ecommerce.inventory.dto.StockLevel;
import com.example.ecommerce.inventory.dto.StockRequest;
import com.example.ecommerce.inventory.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    public List<StockLevel> findAll() {
        return inventoryService.findAll();
    }

    @GetMapping("/{skuCode}")
    public StockLevel findBySku(@PathVariable String skuCode) {
        return inventoryService.findBySku(skuCode);
    }

    @PutMapping("/{skuCode}")
    public StockLevel setStock(@PathVariable String skuCode, @Valid @RequestBody StockLevel body) {
        return inventoryService.setStock(skuCode, body.quantity());
    }

    /** 204 when every line was reserved; 409 (nothing reserved) when any line is short. */
    @PostMapping("/reserve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reserve(@Valid @RequestBody StockRequest request) {
        inventoryService.reserve(request.items());
    }

    @PostMapping("/release")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void release(@Valid @RequestBody StockRequest request) {
        inventoryService.release(request.items());
    }
}
