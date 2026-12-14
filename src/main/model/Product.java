package com.harvesthub.model;

public class Product {
    private int productId;
    private int farmerId;
    private String productName;
    private String category;
    private double price;
    private int stock;

    public Product(int productId, int farmerId, String productName,
                   String category, double price, int stock) {
        this.productId = productId;
        this.farmerId = farmerId;
        this.productName = productName;
        this.category = category;
        this.price = price;
        this.stock = stock;
    }

    public int getProductId() { return productId; }
    public int getFarmerId() { return farmerId; }
    public String getProductName() { return productName; }
    public String getCategory() { return category; }
    public double getPrice() { return price; }
    public int getStock() { return stock; }

    @Override
    public String toString() {
        return String.format("%-5d %-20s %-15s Rs.%-10.2f %d",
                productId, productName, category, price, stock);
    }
}
