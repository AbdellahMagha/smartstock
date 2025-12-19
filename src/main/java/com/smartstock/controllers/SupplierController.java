package com.smartstock.controllers;

import com.smartstock.dao.ProductDAO;
import com.smartstock.dao.SupplierDAO;
import com.smartstock.entities.Product;
import com.smartstock.entities.Supplier;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.util.List;

public class SupplierController {

    @FXML private TextField searchField;
    @FXML private TableView<Supplier> supplierTable;
    @FXML private TableColumn<Supplier, String> nameColumn;
    @FXML private TableColumn<Supplier, String> phoneColumn;
    @FXML private TableColumn<Supplier, String> addressColumn;
    @FXML private TableColumn<Supplier, Long> productsCountColumn;
    @FXML private Button addButton;
    @FXML private Button editButton;
    @FXML private Button deleteButton;
    @FXML private Label totalSuppliersLabel;
    @FXML private Pagination pagination;

    private SupplierDAO supplierDAO;
    private ProductDAO productDAO;
    private ObservableList<Supplier> supplierList = FXCollections.observableArrayList();
    private FilteredList<Supplier> filteredSuppliers;
    private static final int ITEMS_PER_PAGE = 10;

    @FXML
    public void initialize() {
        supplierDAO = new SupplierDAO();
        productDAO = new ProductDAO();

        loadSuppliers();
        filteredSuppliers = new FilteredList<>(supplierList, s -> true);

        setupTableColumns();
        setupFilters();
        setupButtons();

        updatePagination();

        if (!supplierList.isEmpty()) {
            supplierTable.getSelectionModel().selectFirst();
        }
    }

    private void setupTableColumns() {
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        phoneColumn.setCellValueFactory(new PropertyValueFactory<>("phone"));
        addressColumn.setCellValueFactory(new PropertyValueFactory<>("address"));
        productsCountColumn.setCellValueFactory(cell -> {
            Supplier supplier = cell.getValue();
            Long count = supplierDAO.countProducts(supplier.getId());
            return new javafx.beans.property.SimpleLongProperty(count).asObject();
        });
    }

    private void setupFilters() {
        searchField.textProperty().addListener((obs, oldV, newV) -> applyFilters());
    }

    private void applyFilters() {
        String text = searchField.getText();

        filteredSuppliers.setPredicate(supplier -> {
            if (text == null || text.isBlank()) {
                return true;
            }

            String lower = text.toLowerCase();
            return (supplier.getName() != null && supplier.getName().toLowerCase().contains(lower))
                    || (supplier.getPhone() != null && supplier.getPhone().contains(lower))
                    || (supplier.getAddress() != null && supplier.getAddress().toLowerCase().contains(lower));
        });

        updatePagination();
    }

    private void setupButtons() {
        addButton.setOnAction(e -> openSupplierForm(null));
        editButton.setOnAction(e -> {
            Supplier selected = supplierTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                openSupplierForm(selected);
            } else {
                showAlert("Sélection requise", "Veuillez sélectionner un fournisseur.", Alert.AlertType.WARNING);
            }
        });
        deleteButton.setOnAction(e -> deleteSupplier());
    }

    private void updatePagination() {
        if (filteredSuppliers == null) return;

        int totalItems = filteredSuppliers.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) totalItems / ITEMS_PER_PAGE));
        pagination.setPageCount(totalPages);

        pagination.setPageFactory(pageIndex -> {
            int from = pageIndex * ITEMS_PER_PAGE;
            int to = Math.min(from + ITEMS_PER_PAGE, filteredSuppliers.size());

            if (from >= to) {
                supplierTable.setItems(FXCollections.observableArrayList());
                return supplierTable;
            }

            ObservableList<Supplier> pageItems = FXCollections.observableArrayList(
                    filteredSuppliers.subList(from, to));
            SortedList<Supplier> sorted = new SortedList<>(pageItems);
            sorted.comparatorProperty().bind(supplierTable.comparatorProperty());
            supplierTable.setItems(sorted);
            return supplierTable;
        });

        if (pagination.getCurrentPageIndex() >= pagination.getPageCount()) {
            pagination.setCurrentPageIndex(0);
        }
    }

    private void loadSuppliers() {
        try {
            List<Supplier> suppliers = supplierDAO.findAll();
            System.out.println("DEBUG: fournisseurs chargés = " + suppliers.size());
            supplierList.setAll(suppliers);

            if (filteredSuppliers == null) {
                filteredSuppliers = new FilteredList<>(supplierList, s -> true);
            } else {
                filteredSuppliers = new FilteredList<>(supplierList, filteredSuppliers.getPredicate());
            }
        } catch (Exception e) {
            e.printStackTrace();
            supplierList.clear();
        }

        updatePagination();
        updateStatistics();
    }

    private void updateStatistics() {
        try {
            long total = supplierList.size();
            totalSuppliersLabel.setText("Total: " + total);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void openSupplierForm(Supplier supplier) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/smartstock/supplier-form.fxml")
            );

            Stage stage = new Stage();
            stage.initModality(Modality.WINDOW_MODAL);
            stage.initOwner(supplierTable.getScene() != null ? supplierTable.getScene().getWindow() : null);
            Scene scene = new Scene(loader.load());
            stage.setScene(scene);

            Object ctrl = loader.getController();
            if (ctrl != null) {
                try {
                    var form = (SupplierFormController) ctrl;
                    form.setSupplier(supplier);
                    form.setSupplierController(this);
                } catch (ClassCastException ex) {
                    System.err.println("SupplierFormController not found or signature mismatch.");
                }
            }

            stage.setTitle(supplier == null ? "Ajouter fournisseur" : "Modifier fournisseur");
            stage.showAndWait();

            refreshData();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Erreur", "Impossible d'ouvrir le formulaire", Alert.AlertType.ERROR);
        }
    }

    private void deleteSupplier() {
        Supplier selected = supplierTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Sélection requise", "Sélectionnez un fournisseur.", Alert.AlertType.WARNING);
            return;
        }

        // Vérifier si le fournisseur a des produits
        boolean hasProducts = supplierDAO.hasProducts(selected.getId());
        Long productCount = supplierDAO.countProducts(selected.getId());

        if (hasProducts) {
            // Proposer le transfert des produits
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Fournisseur avec produits");
            confirm.setHeaderText("Ce fournisseur possède " + productCount + " produit(s).");
            confirm.setContentText("Voulez-vous transférer ces produits vers un autre fournisseur ?");

            ButtonType transferButton = new ButtonType("Transférer");
            ButtonType cancelButton = new ButtonType("Annuler", ButtonBar.ButtonData.CANCEL_CLOSE);
            confirm.getButtonTypes().setAll(transferButton, cancelButton);

            confirm.showAndWait().ifPresent(response -> {
                if (response == transferButton) {
                    openTransferDialog(selected);
                }
            });
        } else {
            // Suppression directe
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Confirmer suppression");
            confirm.setHeaderText(null);
            confirm.setContentText("Supprimer '" + selected.getName() + "' ?");
            confirm.showAndWait().ifPresent(resp -> {
                if (resp == ButtonType.OK) {
                    try {
                        supplierDAO.delete(selected);
                        supplierList.remove(selected);
                        updateStatistics();
                        updatePagination();
                        showAlert("Succès", "Fournisseur supprimé.", Alert.AlertType.INFORMATION);
                    } catch (Exception e) {
                        e.printStackTrace();
                        showAlert("Erreur", "Suppression échouée.", Alert.AlertType.ERROR);
                    }
                }
            });
        }
    }

    private void openTransferDialog(Supplier fromSupplier) {
        try {
            // Créer une boîte de dialogue pour sélectionner le fournisseur de destination
            List<Supplier> allSuppliers = supplierDAO.findAll();
            allSuppliers.remove(fromSupplier); // Exclure le fournisseur à supprimer

            if (allSuppliers.isEmpty()) {
                showAlert("Erreur", "Aucun autre fournisseur disponible pour le transfert.", Alert.AlertType.ERROR);
                return;
            }

            ChoiceDialog<Supplier> dialog = new ChoiceDialog<>(allSuppliers.get(0), allSuppliers);
            dialog.setTitle("Transférer les produits");
            dialog.setHeaderText("Sélectionnez le fournisseur de destination");
            dialog.setContentText("Fournisseur:");

            dialog.showAndWait().ifPresent(toSupplier -> {
                if (toSupplier != null) {
                    try {
                        // Transférer les produits
                        int transferred = productDAO.transferProducts(fromSupplier, toSupplier);
                        
                        // Supprimer le fournisseur
                        supplierDAO.delete(fromSupplier);
                        supplierList.remove(fromSupplier);
                        
                        updateStatistics();
                        updatePagination();
                        
                        showAlert("Succès", 
                                transferred + " produit(s) transféré(s) vers " + toSupplier.getName() + 
                                "\nFournisseur supprimé.", 
                                Alert.AlertType.INFORMATION);
                    } catch (Exception e) {
                        e.printStackTrace();
                        showAlert("Erreur", "Transfert échoué: " + e.getMessage(), Alert.AlertType.ERROR);
                    }
                }
            });
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Erreur", "Impossible d'ouvrir le dialogue de transfert.", Alert.AlertType.ERROR);
        }
    }

    public void refreshData() {
        loadSuppliers();
    }

    private void showAlert(String title, String message, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}

