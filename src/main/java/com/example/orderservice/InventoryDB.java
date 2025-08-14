package com.example.orderservice;

import lombok.Data;

@Data
public class InventoryDB {
    private Long id;
    private String product;
    private Integer stock;
}
