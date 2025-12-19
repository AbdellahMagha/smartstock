package com.smartstock;

import com.smartstock.config.HibernateUtil;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.hibernate.SessionFactory;

public class Main extends Application {

    @Override
    public void start(Stage stage) {

        // 🔹 Test de connexion Hibernate (schema auto-update via hibernate.hbm2ddl.auto=update)
        try {
            SessionFactory sessionFactory = HibernateUtil.getSessionFactory();
            System.out.println("✅ Hibernate connected successfully!");
            // Note: Schema is automatically managed by hibernate.hbm2ddl.auto=update in hibernate.cfg.xml
            // No need to call SchemaExport.create() - it's redundant and can cause issues
        } catch (Exception e) {
            System.err.println("❌ Hibernate connection failed: " + e.getMessage());
            e.printStackTrace();
        }

        // 🔹 OPTIONAL: Initialize test data (uncomment to enable)
        // Uncomment the following lines to automatically load test data on startup:
        /*
        try {
            com.smartstock.util.TestDataInitializer initializer = new com.smartstock.util.TestDataInitializer();
            initializer.initializeTestData();
        } catch (Exception e) {
            System.err.println("⚠️  Could not initialize test data: " + e.getMessage());
        }
        */

        // 🔹 Chargement de l'interface JavaFX
        try {
            FXMLLoader loader = new FXMLLoader(
                    Main.class.getResource("/com/smartstock/main.fxml")
            );

            if (loader.getLocation() == null) {
                throw new RuntimeException("FXML file not found: /com/smartstock/main.fxml");
            }

            Scene scene = new Scene(loader.load(), 1200, 800);
            stage.setTitle("SmartStock - Gestion de Stock");
            stage.setScene(scene);
            stage.setMinWidth(1000);
            stage.setMinHeight(700);
            stage.show();

        } catch (Exception e) {
            System.err.println("❌ Failed to load FXML: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
