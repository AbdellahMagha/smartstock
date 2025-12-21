package com.smartstock.controllers;

import com.smartstock.dao.OrderDAO;
import com.smartstock.dao.OrderLineDAO;
import com.smartstock.dao.ProductDAO;
import com.smartstock.dao.StockHistoryDAO;
import com.smartstock.dao.SupplierDAO;
import com.smartstock.entities.Order;
import com.smartstock.entities.OrderLine;
import com.smartstock.entities.Product;
import com.smartstock.entities.StockHistory;
import com.smartstock.entities.Supplier;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.util.List;

public class OrderFormController {

    @FXML private DatePicker datePicker;
    @FXML private ComboBox<Supplier> supplierComboBox;
    @FXML private TableView<OrderLine> orderLinesTable;
    @FXML private TableColumn<OrderLine, String> productColumn;
    @FXML private TableColumn<OrderLine, Integer> quantityColumn;
    @FXML private TableColumn<OrderLine, Double> priceColumn;
    @FXML private TableColumn<OrderLine, Double> subtotalColumn;
    @FXML private Button addLineButton;
    @FXML private Button removeLineButton;
    @FXML private Label totalLabel;
    @FXML private Button validateButton;
    @FXML private Button cancelButton;

    private Order order;
    private OrderController orderController;
    private OrderDAO orderDAO;
    private OrderLineDAO orderLineDAO;
    private ProductDAO productDAO;
    private SupplierDAO supplierDAO;
    private StockHistoryDAO stockHistoryDAO;
    private ObservableList<OrderLine> orderLines = FXCollections.observableArrayList();
    private ObservableList<Supplier> supplierList = FXCollections.observableArrayList();
    private ObservableList<Product> productList = FXCollections.observableArrayList();
    private boolean readOnly = false;

    @FXML
    public void initialize() {
        orderDAO = new OrderDAO();
        orderLineDAO = new OrderLineDAO();
        productDAO = new ProductDAO();
        supplierDAO = new SupplierDAO();
        stockHistoryDAO = new StockHistoryDAO();

        loadSuppliers();
        loadProducts();
        setupTableColumns();
        setupButtons();
        setupComboBoxes();
    }

    public void setOrder(Order order) {
        this.order = order;
        if (order != null) {
            // Mode modification/visualisation
            datePicker.setValue(order.getDate());
            supplierComboBox.setValue(order.getSupplier());
            if (order.getOrderLines() != null) {
                orderLines.setAll(order.getOrderLines());
            }
            updateTotal();
        } else {
            // Mode création
            this.order = new Order();
            this.order.setDate(LocalDate.now());
            datePicker.setValue(LocalDate.now());
            orderLines.clear();
            orderLinesTable.setItems(orderLines);
        }
    }

    public void setOrderController(OrderController orderController) {
        this.orderController = orderController;
    }

    public void setReadOnly(boolean readOnly) {
        this.readOnly = readOnly;
        if (readOnly) {
            datePicker.setDisable(true);
            supplierComboBox.setDisable(true);
            addLineButton.setDisable(true);
            removeLineButton.setDisable(true);
            validateButton.setDisable(true);
            validateButton.setText("Fermer");
        }
    }

    private void loadSuppliers() {
        try {
            List<Supplier> suppliers = supplierDAO.findAll();
            supplierList.setAll(suppliers);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadProducts() {
        try {
            List<Product> products = productDAO.findAll();
            productList.setAll(products);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void setupTableColumns() {
        productColumn.setCellValueFactory(cell -> {
            Product p = cell.getValue().getProduct();
            return new javafx.beans.property.SimpleStringProperty(p != null ? p.getName() : "");
        });
        quantityColumn.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        priceColumn.setCellValueFactory(new PropertyValueFactory<>("price"));
        subtotalColumn.setCellValueFactory(cell -> {
            OrderLine line = cell.getValue();
            double subtotal = line.getPrice() * line.getQuantity();
            return new javafx.beans.property.SimpleDoubleProperty(subtotal).asObject();
        });
    }

    private void setupComboBoxes() {
        supplierComboBox.setItems(supplierList);
        supplierComboBox.setConverter(new StringConverter<Supplier>() {
            @Override
            public String toString(Supplier supplier) {
                return supplier == null ? "" : supplier.getName();
            }

            @Override
            public Supplier fromString(String string) {
                return supplierList.stream()
                        .filter(s -> s.getName().equals(string))
                        .findFirst()
                        .orElse(null);
            }
        });
    }

    private void setupButtons() {
        addLineButton.setOnAction(e -> addOrderLine());
        removeLineButton.setOnAction(e -> removeOrderLine());
        validateButton.setOnAction(e -> validateOrder());
        cancelButton.setOnAction(e -> closeWindow());
    }

    private void addOrderLine() {
        try {
            // Créer une boîte de dialogue pour ajouter une ligne
            Dialog<OrderLine> dialog = new Dialog<>();
            dialog.setTitle("Ajouter une ligne");
            dialog.setHeaderText("Sélectionnez un produit et saisissez les informations");

            // Créer les champs
            ComboBox<Product> productCombo = new ComboBox<>(productList);
            productCombo.setConverter(new StringConverter<Product>() {
                @Override
                public String toString(Product product) {
                    return product == null ? "" : product.getName() + " (" + product.getStock() + " en stock)";
                }

                @Override
                public Product fromString(String string) {
                    return null;
                }
            });
            productCombo.setPromptText("Produit");

            TextField quantityField = new TextField();
            quantityField.setPromptText("Quantité");

            TextField priceField = new TextField();
            priceField.setPromptText("Prix unitaire");

            // Layout
            javafx.scene.layout.GridPane grid = new javafx.scene.layout.GridPane();
            grid.setHgap(10);
            grid.setVgap(10);
            grid.add(new Label("Produit:"), 0, 0);
            grid.add(productCombo, 1, 0);
            grid.add(new Label("Quantité:"), 0, 1);
            grid.add(quantityField, 1, 1);
            grid.add(new Label("Prix unitaire:"), 0, 2);
            grid.add(priceField, 1, 2);

            dialog.getDialogPane().setContent(grid);
            dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

            // Validation
            dialog.setResultConverter(dialogButton -> {
                if (dialogButton == ButtonType.OK) {
                    try {
                        Product product = productCombo.getValue();
                        if (product == null) {
                            showAlert("Erreur", "Veuillez sélectionner un produit.", Alert.AlertType.ERROR);
                            return null;
                        }

                        int quantity = Integer.parseInt(quantityField.getText().trim());
                        if (quantity <= 0) {
                            showAlert("Erreur", "La quantité doit être positive.", Alert.AlertType.ERROR);
                            return null;
                        }

                        double price = Double.parseDouble(priceField.getText().trim());
                        if (price <= 0) {
                            showAlert("Erreur", "Le prix doit être positif.", Alert.AlertType.ERROR);
                            return null;
                        }

                        OrderLine line = new OrderLine(product, quantity, price);
                        return line;
                    } catch (NumberFormatException e) {
                        showAlert("Erreur", "Veuillez saisir des nombres valides.", Alert.AlertType.ERROR);
                        return null;
                    }
                }
                return null;
            });

            dialog.showAndWait().ifPresent(line -> {
                if (line != null) {
                    orderLines.add(line);
                    orderLinesTable.setItems(orderLines);
                    updateTotal();
                }
            });
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Erreur", "Erreur lors de l'ajout de la ligne.", Alert.AlertType.ERROR);
        }
    }

    private void removeOrderLine() {
        OrderLine selected = orderLinesTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            orderLines.remove(selected);
            orderLinesTable.setItems(orderLines);
            updateTotal();
        } else {
            showAlert("Sélection requise", "Veuillez sélectionner une ligne à supprimer.", Alert.AlertType.WARNING);
        }
    }

    private void updateTotal() {
        double total = orderLines.stream()
                .mapToDouble(line -> line.getPrice() * line.getQuantity())
                .sum();
        totalLabel.setText(String.format("Total: %.2f €", total));
    }

    private void validateOrder() {
        if (readOnly) {
            closeWindow();
            return;
        }

        if (!validateInput()) {
            return;
        }

        try {
            // Créer ou mettre à jour la commande
            if (order.getId() == null) {
                order = new Order();
            }

            order.setDate(datePicker.getValue());
            order.setSupplier(supplierComboBox.getValue());
            order.setOrderLines(orderLines);
            order.calculateTotal();

            // Sauvegarder la commande et ses lignes d'abord pour obtenir l'ID
            orderDAO.save(order);
            
            // S'assurer que l'ID de la commande est disponible
            Long orderId = order.getId();
            if (orderId == null) {
                throw new RuntimeException("Erreur: l'ID de la commande n'a pas été généré");
            }

            // Mettre à jour le stock pour chaque produit et enregistrer l'historique
            for (OrderLine line : orderLines) {
                // Récupérer le produit frais depuis la base de données pour avoir le stock actuel
                Product product = productDAO.findById(line.getProduct().getId());
                if (product == null) {
                    throw new RuntimeException("Produit introuvable: " + line.getProduct().getId());
                }
                
                int ancienStock = product.getStock();
                int quantite = line.getQuantity();
                int nouveauStock = ancienStock + quantite;
                
                // Créer l'historique AVANT de mettre à jour le produit
                StockHistory history = new StockHistory(
                    product,
                    StockHistory.OperationType.AJOUT_COMMANDE,
                    ancienStock,
                    quantite,
                    nouveauStock,
                    "Approvisionnement via commande n°" + orderId
                );
                
                // Mettre à jour le stock
                product.setStock(nouveauStock);
                productDAO.update(product);
                
                // Enregistrer dans l'historique après la mise à jour du produit
                stockHistoryDAO.save(history);
            }

            showAlert("Succès", "Commande validée avec succès.\nLe stock a été mis à jour.", Alert.AlertType.INFORMATION);

            if (orderController != null) {
                orderController.refreshData();
            }

            closeWindow();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Erreur", "Erreur lors de la validation : " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    private boolean validateInput() {
        if (datePicker.getValue() == null) {
            showAlert("Validation", "La date est obligatoire.", Alert.AlertType.WARNING);
            return false;
        }

        if (supplierComboBox.getValue() == null) {
            showAlert("Validation", "Le fournisseur est obligatoire.", Alert.AlertType.WARNING);
            supplierComboBox.requestFocus();
            return false;
        }

        if (orderLines.isEmpty()) {
            showAlert("Validation", "La commande doit contenir au moins une ligne.", Alert.AlertType.WARNING);
            return false;
        }

        // Vérifier que toutes les quantités et prix sont positifs
        for (OrderLine line : orderLines) {
            if (line.getQuantity() <= 0) {
                showAlert("Validation", "Toutes les quantités doivent être positives.", Alert.AlertType.WARNING);
                return false;
            }
            if (line.getPrice() <= 0) {
                showAlert("Validation", "Tous les prix doivent être positifs.", Alert.AlertType.WARNING);
                return false;
            }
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

