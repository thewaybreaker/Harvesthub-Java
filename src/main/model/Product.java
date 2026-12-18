package model;

public class Product {
    private int productId;
    private int farmerId;
    private String productName;
    private String category;
    private double price;
    private int stock;
    private double averageRating;
    private String farmerName;

    public Product(int productId, int farmerId, String productName,
                   String category, double price, int stock) {
        this(productId, farmerId, productName, category, price, stock, 0, "Unknown farmer");
    }

    public Product(int productId, int farmerId, String productName,
                   String category, double price, int stock, double averageRating) {
        this(productId, farmerId, productName, category, price, stock, averageRating, "Unknown farmer");
    }

    public Product(int productId, int farmerId, String productName,
                   String category, double price, int stock,
                   double averageRating, String farmerName) {
        this.productId = productId;
        this.farmerId = farmerId;
        this.productName = productName;
        this.category = category;
        this.price = price;
        this.stock = stock;
        this.averageRating = averageRating;
        this.farmerName = (farmerName == null) ? "Unknown farmer" : farmerName;
    }

    public int getProductId() { return productId; }
    public int getFarmerId() { return farmerId; }
    public String getProductName() { return productName; }
    public String getCategory() { return category; }
    public double getPrice() { return price; }
    public int getStock() { return stock; }
    public double getAverageRating() { return averageRating; }
    public String getFarmerName() { return farmerName; }

    @Override
    public String toString() {
        return String.format("%-5d %-20s %-15s Rs.%-10.2f %-7d %s",
                productId, productName, category, price, stock, farmerName);
    }
}
