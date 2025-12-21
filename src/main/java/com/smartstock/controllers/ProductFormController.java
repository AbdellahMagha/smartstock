package com.smartstock.controllers;

import com.smartstock.dao.ProductDAO;
import com.smartstock.dao.StockHistoryDAO;
import com.smartstock.dao.SupplierDAO;
import com.smartstock.entities.Product;
import com.smartstock.entities.StockHistory;
import com.smartstock.entities.Supplier;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import java.util.List;

public class ProductFormController {

    @FXML private TextField nameField;
    @FXML private TextField categoryField;
    @FXML private TextField priceField;
    @FXML private TextField stockField;
    @FXML private TextField alertThresholdField;
    @FXML private ComboBox<Supplier> supplierComboBox;
    @FXML private Button saveButton;
    @FXML private Button cancelButton;
    @FXML private Button addSupplierButton;

    private Product product;
    private ObservableList<Supplier> supplierList;
    private ProductController productController;
    private ProductDAO productDAO;
    private StockHistoryDAO stockHistoryDAO;

    @FXML
    public void initialize() {
        productDAO = new ProductDAO();
        stockHistoryDAO = new StockHistoryDAO();
        setupButtons();
    }

    public void setProduct(Product product) {
        this.product = product;
        if (product != null) {
            // Mode modification
            nameField.setText(product.getName());
            categoryField.setText(product.getCategory());
            priceField.setText(String.valueOf(product.getPrice()));
            stockField.setText(String.valueOf(product.getStock()));
            alertThresholdField.setText(String.valueOf(product.getAlertThreshold()));
            supplierComboBox.setValue(product.getSupplier());
        }
    }

    public void setSupplierList(ObservableList<Supplier> supplierList) {
        if (supplierList == null) {
            System.err.println("WARNING: supplierList est null dans setSupplierList");
            this.supplierList = FXCollections.observableArrayList();
        } else {
            this.supplierList = supplierList;
        }
        
        System.out.println("DEBUG: setSupplierList appelé avec " + this.supplierList.size() + " fournisseurs");
        
        // S'assurer que le ComboBox existe avant de définir les items
        if (supplierComboBox != null) {
            supplierComboBox.setItems(this.supplierList);
            
            // Configurer le converter pour afficher les noms des fournisseurs
            supplierComboBox.setConverter(new StringConverter<Supplier>() {
                @Override
                public String toString(Supplier supplier) {
                    return supplier == null ? "" : supplier.getName();
                }

                @Override
                public Supplier fromString(String string) {
                    if (ProductFormController.this.supplierList == null) {
                        return null;
                    }
                    return ProductFormController.this.supplierList.stream()
                        .filter(s -> s != null && s.getName() != null && s.getName().equals(string))
                        .findFirst()
                        .orElse(null);
                }
            });
            
            System.out.println("DEBUG: ComboBox configuré avec " + supplierComboBox.getItems().size() + " items");
        } else {
            System.err.println("WARNING: supplierComboBox est null");
        }
    }

    public void setProductController(ProductController productController) {
        this.productController = productController;
    }

    private void setupButtons() {
        saveButton.setOnAction(e -> saveProduct());
        cancelButton.setOnAction(e -> closeWindow());
        addSupplierButton.setOnAction(e -> openSupplierForm());
    }

    private void saveProduct() {
        if (!validateInput()) {
            return;
        }

        try {
            if (product == null) {
                // Mode création
                product = new Product();
            }

            // Vérifier l'unicité du nom
            String name = nameField.getText().trim();
            if (product.getId() == null) {
                // Nouveau produit
                if (productDAO.existsByName(name)) {
                    showAlert("Erreur", "Un produit avec ce nom existe déjà.", Alert.AlertType.ERROR);
                    return;
                }
            } else {
                // Modification
                if (productDAO.existsByNameExcludingId(name, product.getId())) {
                    showAlert("Erreur", "Un produit avec ce nom existe déjà.", Alert.AlertType.ERROR);
                    return;
                }
            }

            product.setName(name);
            product.setCategory(categoryField.getText().trim());
            product.setPrice(Double.parseDouble(priceField.getText().trim()));
            
            // Détecter les changements de stock pour l'historique
            int nouveauStock = Integer.parseInt(stockField.getText().trim());
            
            if (product.getId() == null) {
                // Nouveau produit - pas d'historique à créer
                product.setStock(nouveauStock);
                product.setAlertThreshold(Integer.parseInt(alertThresholdField.getText().trim()));
                product.setSupplier(supplierComboBox.getValue());
                productDAO.save(product);
                showAlert("Succès", "Produit ajouté avec succès.", Alert.AlertType.INFORMATION);
            } else {
                // Modification - récupérer le produit actuel pour comparer le stock
                Product productActuel = productDAO.findById(product.getId());
                int ancienStock = (productActuel != null) ? productActuel.getStock() : product.getStock();
                boolean stockChanged = (nouveauStock != ancienStock);
                
                product.setStock(nouveauStock);
                product.setAlertThreshold(Integer.parseInt(alertThresholdField.getText().trim()));
                product.setSupplier(supplierComboBox.getValue());
                productDAO.update(product);
                
                // Enregistrer l'historique si le stock a changé
                if (stockChanged) {
                    int quantite = nouveauStock - ancienStock;
                    StockHistory history = new StockHistory(
                        product,
                        StockHistory.OperationType.MODIFICATION_MANUELLE,
                        ancienStock,
                        quantite,
                        nouveauStock,
                        "Correction de stock manuelle"
                    );
                    stockHistoryDAO.save(history);
                }
                
                showAlert("Succès", "Produit modifié avec succès.", Alert.AlertType.INFORMATION);
            }

            // Rafraîchir les données dans le controller principal
            if (productController != null) {
                productController.refreshData();
            }

            closeWindow();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Erreur", "Erreur lors de la sauvegarde : " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private boolean validateInput() {
        // Nom
        if (nameField.getText().trim().isEmpty()) {
            showAlert("Validation", "Le nom du produit est obligatoire.", Alert.AlertType.WARNING);
            nameField.requestFocus();
            return false;
        }

        // Prix
        try {
            double price = Double.parseDouble(priceField.getText().trim());
            if (price <= 0) {
                showAlert("Validation", "Le prix doit être positif.", Alert.AlertType.WARNING);
                priceField.requestFocus();
                return false;
            }
        } catch (NumberFormatException e) {
            showAlert("Validation", "Le prix doit être un nombre valide.", Alert.AlertType.WARNING);
            priceField.requestFocus();
            return false;
        }

        // Stock
        try {
            int stock = Integer.parseInt(stockField.getText().trim());
            if (stock < 0) {
                showAlert("Validation", "Le stock ne peut pas être négatif.", Alert.AlertType.WARNING);
                stockField.requestFocus();
                return false;
            }
        } catch (NumberFormatException e) {
            showAlert("Validation", "Le stock doit être un nombre entier valide.", Alert.AlertType.WARNING);
            stockField.requestFocus();
            return false;
        }

        // Seuil d'alerte
        try {
            int threshold = Integer.parseInt(alertThresholdField.getText().trim());
            if (threshold <= 0) {
                showAlert("Validation", "Le seuil d'alerte doit être positif.", Alert.AlertType.WARNING);
                alertThresholdField.requestFocus();
                return false;
            }
        } catch (NumberFormatException e) {
            showAlert("Validation", "Le seuil d'alerte doit être un nombre entier valide.", Alert.AlertType.WARNING);
            alertThresholdField.requestFocus();
            return false;
        }

        // Fournisseur
        if (supplierComboBox.getValue() == null) {
            showAlert("Validation", "Le fournisseur est obligatoire.", Alert.AlertType.WARNING);
            supplierComboBox.requestFocus();
            return false;
        }

        return true;
    }

    private void openSupplierForm() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/smartstock/supplier-form.fxml"));
            Stage supplierStage = new Stage();
            supplierStage.setTitle("Ajouter un fournisseur");
            supplierStage.initModality(Modality.WINDOW_MODAL);
            supplierStage.initOwner(supplierComboBox.getScene().getWindow());

            Scene scene = new Scene(loader.load());
            supplierStage.setScene(scene);

            // Passer les références nécessaires au formulaire fournisseur
            Object ctrl = loader.getController();
            if (ctrl != null) {
                try {
                    var form = (SupplierFormController) ctrl;
                    form.setProductFormController(this);
                    // Rafraîchir la liste des fournisseurs après fermeture
                    supplierStage.setOnHidden(e -> {
                        refreshSupplierList();
                    });
                } catch (ClassCastException ex) {
                    System.err.println("SupplierFormController not found.");
                }
            }

            supplierStage.showAndWait();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Erreur", "Impossible d'ouvrir le formulaire fournisseur.", Alert.AlertType.ERROR);
        }
    }

    public void refreshSupplierList() {
        try {
            SupplierDAO supplierDAO = new SupplierDAO();
            List<Supplier> suppliers = supplierDAO.findAll();
            System.out.println("DEBUG: refreshSupplierList - " + suppliers.size() + " fournisseurs trouvés");
            
            if (supplierList == null) {
                supplierList = FXCollections.observableArrayList();
            }
            
            supplierList.setAll(suppliers);
            
            // Mettre à jour le ComboBox
            if (supplierComboBox != null) {
                supplierComboBox.setItems(supplierList);
                System.out.println("DEBUG: ComboBox mis à jour avec " + supplierComboBox.getItems().size() + " items");
            }
        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("ERREUR lors du rafraîchissement de la liste des fournisseurs: " + e.getMessage());
        }
    }

    /**
     * Sélectionne un fournisseur dans le ComboBox
     */
    public void selectSupplier(Supplier supplier) {
        if (supplier != null && supplierList != null) {
            // Trouver le fournisseur dans la liste (par ID pour être sûr)
            Supplier found = supplierList.stream()
                    .filter(s -> s.getId() != null && s.getId().equals(supplier.getId()))
                    .findFirst()
                    .orElse(null);
            if (found != null) {
                supplierComboBox.setValue(found);
            }
        }
    }

    private void closeWindow() {
        Stage stage = (Stage) cancelButton.getScene().getWindow();
        stage.close();
    }

    private void showAlert(String title, String message, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}

