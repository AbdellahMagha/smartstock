package com.smartstock.util;

import com.smartstock.dao.ProductDAO;
import com.smartstock.dao.SupplierDAO;
import com.smartstock.entities.Product;
import com.smartstock.entities.Supplier;

/**
 * Utility class to initialize test data in the database
 */
public class TestDataInitializer {

    private final SupplierDAO supplierDAO;
    private final ProductDAO productDAO;

    public TestDataInitializer() {
        this.supplierDAO = new SupplierDAO();
        this.productDAO = new ProductDAO();
    }

    /**
     * Initialize test data: 5 suppliers and 10 products
     */
    public void initializeTestData() {
        System.out.println("🔄 Initializing test data...");

        try {
            // Create suppliers first
            Supplier techCorp = createSupplier("TechCorp", "01 23 45 67 89", "123 Rue de la Technologie, Paris");
            Supplier electroMax = createSupplier("ElectroMax", "02 34 56 78 90", "456 Avenue des Électroniques, Lyon");
            Supplier foodDistrib = createSupplier("FoodDistrib", "03 45 67 89 01", "789 Boulevard de l'Alimentation, Marseille");
            Supplier fashionStyle = createSupplier("FashionStyle", "04 56 78 90 12", "321 Rue de la Mode, Toulouse");
            Supplier homeDecor = createSupplier("HomeDecor", "05 67 89 01 23", "654 Place du Mobilier, Bordeaux");

            // Create products
            createProduct("Ordinateur Portable HP", "Informatique", 899.99, 15, 5, techCorp);
            createProduct("Smartphone Samsung Galaxy", "Électronique", 699.99, 8, 3, electroMax);
            createProduct("Tablette iPad", "Électronique", 499.99, 12, 4, electroMax);
            createProduct("Café Arabica 1kg", "Alimentation", 12.99, 50, 10, foodDistrib);
            createProduct("Pâtes Spaghetti 500g", "Alimentation", 1.99, 200, 50, foodDistrib);
            createProduct("T-Shirt Coton Blanc", "Vêtements", 19.99, 30, 10, fashionStyle);
            createProduct("Jean Slim Fit", "Vêtements", 49.99, 20, 5, fashionStyle);
            createProduct("Canapé 3 places", "Mobilier", 799.99, 5, 2, homeDecor);
            createProduct("Table Basse Moderne", "Mobilier", 299.99, 8, 3, homeDecor);
            createProduct("Souris Sans Fil Logitech", "Informatique", 29.99, 25, 8, techCorp);

            System.out.println("✅ Test data initialized successfully!");
            System.out.println("   - 5 Suppliers created");
            System.out.println("   - 10 Products created");

        } catch (Exception e) {
            System.err.println("❌ Error initializing test data: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Clear all existing data (suppliers and products)
     */
    public void clearAllData() {
        System.out.println("🗑️  Clearing all data...");
        try {
            // Note: This is a simple approach. In production, you might want to add deleteAll methods to DAOs
            // For now, we'll just inform that manual deletion might be needed
            System.out.println("⚠️  To clear data, you can use the delete functionality in the UI or run SQL: DELETE FROM product; DELETE FROM supplier;");
        } catch (Exception e) {
            System.err.println("❌ Error clearing data: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private Supplier createSupplier(String name, String phone, String address) {
        // Check if supplier already exists
        Supplier existing = supplierDAO.findByName(name);
        if (existing != null) {
            System.out.println("   ⚠️  Supplier '" + name + "' already exists, skipping...");
            return existing;
        }

        Supplier supplier = new Supplier();
        supplier.setName(name);
        supplier.setPhone(phone);
        supplier.setAddress(address);
        supplierDAO.save(supplier);
        System.out.println("   ✓ Created supplier: " + name);
        return supplier;
    }

    private Product createProduct(String name, String category, double price, int stock, int alertThreshold, Supplier supplier) {
        // Check if product already exists
        if (productDAO.existsByName(name)) {
            System.out.println("   ⚠️  Product '" + name + "' already exists, skipping...");
            return null;
        }

        Product product = new Product();
        product.setName(name);
        product.setCategory(category);
        product.setPrice(price);
        product.setStock(stock);
        product.setAlertThreshold(alertThreshold);
        product.setSupplier(supplier);
        productDAO.save(product);
        System.out.println("   ✓ Created product: " + name);
        return product;
    }

    /**
     * Main method to run this class independently for testing
     * Usage: Run this class directly to initialize test data
     */
    public static void main(String[] args) {
        System.out.println("========================================");
        System.out.println("   SmartStock - Test Data Initializer");
        System.out.println("========================================\n");

        TestDataInitializer initializer = new TestDataInitializer();
        initializer.initializeTestData();

        System.out.println("\n========================================");
        System.out.println("✅ Test data initialization complete!");
        System.out.println("   You can now run the main application.");
        System.out.println("========================================");
    }
}

