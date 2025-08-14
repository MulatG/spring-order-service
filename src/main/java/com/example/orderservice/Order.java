package com.example.orderservice;

public class Order {
    private Long id;
    private Long customerId;
    private String product;
    private double amount;

    public Order() {}
    public Order(Long id, Long customerId, String product, double amount) {
        this.id = id;
        this.customerId = customerId;
        this.product = product;
        this.amount = amount;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }
    public String getProduct() { return product; }
    public void setProduct(String product) { this.product = product; }
    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }
}
