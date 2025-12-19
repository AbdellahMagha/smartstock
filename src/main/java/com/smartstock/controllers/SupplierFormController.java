package com.smartstock.controllers;

import com.smartstock.dao.SupplierDAO;
import com.smartstock.entities.Supplier;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class SupplierFormController {

    @FXML private TextField nameField;
    @FXML private TextField phoneField;
    @FXML private TextField addressField;
    @FXML private Button saveButton;
    @FXML private Button cancelButton;

    private Supplier supplier;
    private SupplierController supplierController;
    private SupplierDAO supplierDAO;
    private ProductFormController productFormController; // Pour retour après ajout depuis produit

    @FXML
    public void initialize() {
        supplierDAO = new SupplierDAO();
        setupButtons();
    }

    public void setSupplier(Supplier supplier) {
        this.supplier = supplier;
        if (supplier != null) {
            // Mode modification
            nameField.setText(supplier.getName());
            phoneField.setText(supplier.getPhone());
            addressField.setText(supplier.getAddress());
        }
    }

    public void setSupplierController(SupplierController supplierController) {
        this.supplierController = supplierController;
    }

    /**
     * Définit le ProductFormController pour permettre le retour après ajout
     * depuis le formulaire de produit
     */
    public void setProductFormController(ProductFormController productFormController) {
        this.productFormController = productFormController;
    }

    private void setupButtons() {
        saveButton.setOnAction(e -> saveSupplier());
        cancelButton.setOnAction(e -> closeWindow());
    }

    private void saveSupplier() {
        if (!validateInput()) {
            return;
        }

        try {
            if (supplier == null) {
                // Mode création
                supplier = new Supplier();
            }

            // Vérifier l'unicité du nom
            String name = nameField.getText().trim();
            if (supplier.getId() == null) {
                // Nouveau fournisseur
                if (supplierDAO.existsByName(name)) {
                    showAlert("Erreur", "Un fournisseur avec ce nom existe déjà.", Alert.AlertType.ERROR);
                    return;
                }
            } else {
                // Modification
                if (supplierDAO.existsByNameExcludingId(name, supplier.getId())) {
                    showAlert("Erreur", "Un fournisseur avec ce nom existe déjà.", Alert.AlertType.ERROR);
                    return;
                }
            }

            supplier.setName(name);
            supplier.setPhone(phoneField.getText().trim());
            supplier.setAddress(addressField.getText().trim());

            boolean isNewSupplier = supplier.getId() == null;
            
            if (isNewSupplier) {
                supplierDAO.save(supplier);
                showAlert("Succès", "Fournisseur ajouté avec succès.", Alert.AlertType.INFORMATION);
            } else {
                supplierDAO.update(supplier);
                showAlert("Succès", "Fournisseur modifié avec succès.", Alert.AlertType.INFORMATION);
            }

            // Si ouvert depuis ProductFormController, rafraîchir immédiatement la liste des fournisseurs
            if (productFormController != null) {
                // Rafraîchir la liste des fournisseurs dans le formulaire produit
                productFormController.refreshSupplierList();
                // Si c'est un nouveau fournisseur, le sélectionner automatiquement
                if (isNewSupplier) {
                    productFormController.selectSupplier(supplier);
                }
            }

            // Rafraîchir les données dans le controller principal (si ouvert depuis onglet Fournisseurs)
            if (supplierController != null) {
                supplierController.refreshData();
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
            showAlert("Validation", "Le nom du fournisseur est obligatoire.", Alert.AlertType.WARNING);
            nameField.requestFocus();
            return false;
        }

        return true;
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

