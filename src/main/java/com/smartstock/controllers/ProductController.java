package com.smartstock.controllers;

import com.smartstock.dao.ProductDAO;
import com.smartstock.dao.StockHistoryDAO;
import com.smartstock.dao.SupplierDAO;
import com.smartstock.entities.Product;
import com.smartstock.entities.StockHistory;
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
import javafx.scene.layout.VBox;
import javafx.geometry.Pos;
import java.time.format.DateTimeFormatter;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

public class ProductController {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> categoryFilter;
    @FXML private ComboBox<Supplier> supplierFilter;
    @FXML private TableView<Product> productTable;
    @FXML private TableColumn<Product, String> nameColumn;
    @FXML private TableColumn<Product, String> categoryColumn;
    @FXML private TableColumn<Product, Double> priceColumn;
    @FXML private TableColumn<Product, Integer> stockColumn;
    @FXML private TableColumn<Product, Integer> alertThresholdColumn;
    @FXML private TableColumn<Product, String> supplierColumn;
    @FXML private Button addButton;
    @FXML private Button editButton;
    @FXML private Button deleteButton;
    @FXML private Label totalProductsLabel;
    @FXML private Label outOfStockLabel;
    @FXML private Label lowStockLabel;
    @FXML private TableView<Product> lowStockTable;
    @FXML private TableColumn<Product, String> lowStockNameColumn;
    @FXML private TableColumn<Product, Integer> lowStockStockColumn;
    @FXML private TableColumn<Product, Integer> lowStockThresholdColumn;
    @FXML private TableColumn<Product, String> lowStockSupplierColumn;
    @FXML private Pagination pagination;

    private ProductDAO productDAO;
    private SupplierDAO supplierDAO;
    private StockHistoryDAO stockHistoryDAO;
    private ObservableList<Product> productList = FXCollections.observableArrayList();
    private ObservableList<Supplier> supplierList = FXCollections.observableArrayList();
    private FilteredList<Product> filteredProducts;
    private static final int ITEMS_PER_PAGE = 10;

    @FXML
    public void initialize() {
        productDAO = new ProductDAO();
        supplierDAO = new SupplierDAO();
        stockHistoryDAO = new StockHistoryDAO();

        // Charge fournisseurs puis produits (ordre important)
        loadSuppliers();
        loadProducts();

        // filteredProducts doit être initialisé APRÈS productList
        filteredProducts = new FilteredList<>(productList, p -> true);

        setupTableColumns();
        setupLowStockTable();
        setupFilters();
        setupButtons();

        // Pagination initiale
        updatePagination();

        // Selection par défaut
        if (!productList.isEmpty()) {
            productTable.getSelectionModel().selectFirst();
        }
    }

    private void setupTableColumns() {
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        categoryColumn.setCellValueFactory(new PropertyValueFactory<>("category"));
        
        // Prix avec formatage
        priceColumn.setCellValueFactory(new PropertyValueFactory<>("price"));
        priceColumn.setCellFactory(column -> new TableCell<Product, Double>() {
            @Override
            protected void updateItem(Double price, boolean empty) {
                super.updateItem(price, empty);
                if (empty || price == null) {
                    setText(null);
                } else {
                    setText(String.format("%.2f €", price));
                }
                setAlignment(Pos.CENTER);
            }
        });
        
        // Stock centré
        stockColumn.setCellValueFactory(new PropertyValueFactory<>("stock"));
        stockColumn.setCellFactory(column -> new TableCell<Product, Integer>() {
            @Override
            protected void updateItem(Integer stock, boolean empty) {
                super.updateItem(stock, empty);
                if (empty || stock == null) {
                    setText(null);
                } else {
                    setText(stock.toString());
                }
                setAlignment(Pos.CENTER);
            }
        });
        
        // Seuil centré
        alertThresholdColumn.setCellValueFactory(new PropertyValueFactory<>("alertThreshold"));
        alertThresholdColumn.setCellFactory(column -> new TableCell<Product, Integer>() {
            @Override
            protected void updateItem(Integer threshold, boolean empty) {
                super.updateItem(threshold, empty);
                if (empty || threshold == null) {
                    setText(null);
                } else {
                    setText(threshold.toString());
                }
                setAlignment(Pos.CENTER);
            }
        });
        
        supplierColumn.setCellValueFactory(cell -> {
            Supplier s = cell.getValue().getSupplier();
            return new javafx.beans.property.SimpleStringProperty(s != null ? s.getName() : "");
        });

        // Color rows and add double-click handler
        productTable.setRowFactory(tv -> {
            TableRow<Product> row = new TableRow<Product>() {
                @Override
                protected void updateItem(Product item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setStyle("");
                    } else if (item.getStock() < item.getAlertThreshold()) {
                        setStyle("-fx-background-color: #ffdddd;");
                    } else {
                        setStyle("");
                    }
                }
            };
            
            // Double-click pour afficher l'historique
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    Product product = row.getItem();
                    showStockHistory(product);
                }
            });
            
            return row;
        });
        
        // Écouter les changements de sélection pour activer/désactiver les boutons
        productTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            boolean hasSelection = newSelection != null;
            editButton.setDisable(!hasSelection);
            deleteButton.setDisable(!hasSelection);
        });
        
        // Initialiser l'état des boutons
        editButton.setDisable(true);
        deleteButton.setDisable(true);
    }

    private void setupLowStockTable() {
        lowStockNameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        lowStockStockColumn.setCellValueFactory(new PropertyValueFactory<>("stock"));
        lowStockThresholdColumn.setCellValueFactory(new PropertyValueFactory<>("alertThreshold"));
        lowStockSupplierColumn.setCellValueFactory(cell -> {
            Supplier s = cell.getValue().getSupplier();
            return new javafx.beans.property.SimpleStringProperty(s != null ? s.getName() : "");
        });

        lowStockTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    private void setupFilters() {
        // categories
        categoryFilter.getItems().clear();
        categoryFilter.getItems().add("Toutes");
        List<String> cats = productList.stream()
                .map(Product::getCategory)
                .filter(c -> c != null && !c.isEmpty())
                .distinct()
                .sorted()
                .collect(Collectors.toList());
        categoryFilter.getItems().addAll(cats);
        categoryFilter.setValue("Toutes");

        // suppliers
        supplierFilter.getItems().clear();
        supplierFilter.getItems().add(null); // option "Tous"
        supplierFilter.getItems().addAll(supplierList);
        supplierFilter.setValue(null);

        // converter to show names in combobox
        supplierFilter.setConverter(new StringConverter<>() {
            @Override
            public String toString(Supplier supplier) {
                return supplier == null ? "Tous" : supplier.getName();
            }

            @Override
            public Supplier fromString(String string) {
                if (string == null || "Tous".equals(string)) return null;
                return supplierList.stream().filter(s -> s.getName().equals(string)).findFirst().orElse(null);
            }
        });

        // setup search listener
        searchField.textProperty().addListener((obs, oldV, newV) -> {
            applyFilters();
        });

        categoryFilter.setOnAction(e -> applyFilters());
        supplierFilter.setOnAction(e -> applyFilters());
    }

    private void applyFilters() {
        String text = searchField.getText();
        String categorySelected = categoryFilter.getValue();
        Supplier supplierSelected = supplierFilter.getValue();

        filteredProducts.setPredicate(product -> {
            // text filter
            boolean textMatch = true;
            if (text != null && !text.isBlank()) {
                String lower = text.toLowerCase();
                textMatch = (product.getName() != null && product.getName().toLowerCase().contains(lower))
                        || (product.getCategory() != null && product.getCategory().toLowerCase().contains(lower))
                        || (product.getSupplier() != null && product.getSupplier().getName().toLowerCase().contains(lower));
            }

            // category filter
            boolean catMatch = "Toutes".equals(categorySelected) || categorySelected == null
                    || (product.getCategory() != null && product.getCategory().equals(categorySelected));

            // supplier filter
            boolean supMatch = supplierSelected == null || product.getSupplier() == null
                    || product.getSupplier().getId().equals(supplierSelected.getId());

            return textMatch && catMatch && supMatch;
        });

        updatePagination();
    }

    private void setupButtons() {
        addButton.setOnAction(e -> openProductForm(null));
        editButton.setOnAction(e -> {
            Product selected = productTable.getSelectionModel().getSelectedItem();
            if (selected != null) openProductForm(selected);
            else showAlert("Sélection requise", "Veuillez sélectionner un produit.", Alert.AlertType.WARNING);
        });
        deleteButton.setOnAction(e -> deleteProduct());
    }

    private void updatePagination() {
        if (filteredProducts == null) return;

        int totalItems = filteredProducts.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) totalItems / ITEMS_PER_PAGE));
        pagination.setPageCount(totalPages);

        pagination.setPageFactory(pageIndex -> {
            int from = pageIndex * ITEMS_PER_PAGE;
            int to = Math.min(from + ITEMS_PER_PAGE, filteredProducts.size());

            if (from >= to) {
                productTable.setItems(FXCollections.observableArrayList());
                return productTable;
            }

            ObservableList<Product> pageItems = FXCollections.observableArrayList(filteredProducts.subList(from, to));
            SortedList<Product> sorted = new SortedList<>(pageItems);
            sorted.comparatorProperty().bind(productTable.comparatorProperty());
            productTable.setItems(sorted);
            return productTable;
        });

        // set first page if needed
        if (pagination.getCurrentPageIndex() >= pagination.getPageCount()) {
            pagination.setCurrentPageIndex(0);
        }
    }

    private void loadProducts() {
        try {
            List<Product> products = productDAO.findAll();
            System.out.println("DEBUG: produits chargés = " + products.size());
            productList.setAll(products);

            // update filteredProducts' backing list
            if (filteredProducts == null) {
                filteredProducts = new FilteredList<>(productList, p -> true);
            } else {
                filteredProducts = new FilteredList<>(productList, filteredProducts.getPredicate());
            }
        } catch (Exception e) {
            e.printStackTrace();
            productList.clear();
        }

        updatePagination();
        updateStatistics();
    }

    private void loadSuppliers() {
        try {
            List<Supplier> suppliers = supplierDAO.findAll();
            System.out.println("DEBUG: fournisseurs chargés = " + suppliers.size());
            supplierList.setAll(suppliers);
        } catch (Exception e) {
            e.printStackTrace();
            supplierList.clear();
        }
    }

    private void updateStatistics() {
        try {
            long total = productDAO.countAll();
            long out = productDAO.countOutOfStock();
            long low = productDAO.countLowStock();

            totalProductsLabel.setText("Total: " + total);
            outOfStockLabel.setText("Rupture: " + out);
            lowStockLabel.setText("Stock bas: " + low);

            lowStockTable.setItems(FXCollections.observableArrayList(productDAO.findLowStock()));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void openProductForm(Product product) {
        try {
            // S'assurer que les fournisseurs sont chargés avant d'ouvrir le formulaire
            if (supplierList == null || supplierList.isEmpty()) {
                loadSuppliers();
            }
            
            System.out.println("DEBUG: Ouverture formulaire produit avec " + supplierList.size() + " fournisseurs");
            
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/smartstock/product-form.fxml"));
            Stage stage = new Stage();
            stage.initModality(Modality.WINDOW_MODAL);
            stage.initOwner(productTable.getScene() != null ? productTable.getScene().getWindow() : null);
            Scene scene = new Scene(loader.load());
            stage.setScene(scene);

            // pass data to form controller
            Object ctrl = loader.getController();
            // contract: the form controller must have setProduct/setSupplierList/setProductController methods
            if (ctrl != null) {
                try {
                    var form = (com.smartstock.controllers.ProductFormController) ctrl;
                    form.setProduct(product);
                    // Passer une copie de la liste pour éviter les problèmes de référence
                    form.setSupplierList(FXCollections.observableArrayList(supplierList));
                    form.setProductController(this);
                    System.out.println("DEBUG: Liste fournisseurs passée au formulaire: " + supplierList.size());
                } catch (ClassCastException ex) {
                    System.err.println("ProductFormController not found or signature mismatch.");
                }
            }

            stage.setTitle(product == null ? "Ajouter produit" : "Modifier produit");
            stage.showAndWait();

            // après fermeture du form, rafraîchir
            refreshData();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Erreur", "Impossible d'ouvrir le formulaire", Alert.AlertType.ERROR);
        }
    }

    private void deleteProduct() {
        Product sel = productTable.getSelectionModel().getSelectedItem();
        if (sel == null) {
            showAlert("Sélection requise", "Sélectionnez un produit.", Alert.AlertType.WARNING);
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirmer suppression");
        confirm.setHeaderText(null);
        confirm.setContentText("Supprimer '" + sel.getName() + "' ?");
        confirm.showAndWait().ifPresent(resp -> {
            if (resp == ButtonType.OK) {
                try {
                    productDAO.delete(sel);
                    productList.remove(sel);
                    updateStatistics();
                    updatePagination();
                    showAlert("Succès", "Produit supprimé.", Alert.AlertType.INFORMATION);
                } catch (Exception e) {
                    e.printStackTrace();
                    showAlert("Erreur", "Suppression échouée.", Alert.AlertType.ERROR);
                }
            }
        });
    }

    public void refreshData() {
        // recharger fournisseurs et produits
        loadSuppliers();
        loadProducts();

        // reinitialiser les filtres (categories + supplier combo)
        setupFilters();
    }

    private void showAlert(String title, String message, Alert.AlertType type) {
        Alert a = new Alert(type);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(message);
        a.showAndWait();
    }

    /**
     * Affiche l'historique du stock pour un produit donné
     */
    private void showStockHistory(Product product) {
        try {
            List<StockHistory> history = stockHistoryDAO.findByProduct(product);
            
            // Créer une nouvelle fenêtre pour afficher l'historique
            Stage historyStage = new Stage();
            historyStage.setTitle("Historique du stock - " + product.getName());
            historyStage.initModality(Modality.WINDOW_MODAL);
            historyStage.initOwner(productTable.getScene().getWindow());
            
            // Créer le tableau d'historique
            TableView<StockHistory> historyTable = new TableView<>();
            
            // Colonne Date
            TableColumn<StockHistory, String> dateColumn = new TableColumn<>("Date");
            dateColumn.setPrefWidth(180);
            dateColumn.setCellValueFactory(cell -> {
                LocalDateTime date = cell.getValue().getDate();
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
                return new javafx.beans.property.SimpleStringProperty(date.format(formatter));
            });
            
            // Colonne Type d'opération
            TableColumn<StockHistory, String> typeColumn = new TableColumn<>("Type");
            typeColumn.setPrefWidth(150);
            typeColumn.setCellValueFactory(cell -> {
                StockHistory.OperationType type = cell.getValue().getTypeOperation();
                String typeText = type == StockHistory.OperationType.AJOUT_COMMANDE 
                    ? "Ajout commande" 
                    : "Modification manuelle";
                return new javafx.beans.property.SimpleStringProperty(typeText);
            });
            
            // Colonne Ancien stock
            TableColumn<StockHistory, Integer> ancienStockColumn = new TableColumn<>("Ancien stock");
            ancienStockColumn.setPrefWidth(100);
            ancienStockColumn.setCellValueFactory(new PropertyValueFactory<>("ancienStock"));
            ancienStockColumn.setCellFactory(column -> new TableCell<StockHistory, Integer>() {
                @Override
                protected void updateItem(Integer value, boolean empty) {
                    super.updateItem(value, empty);
                    if (empty || value == null) {
                        setText(null);
                    } else {
                        setText(value.toString());
                    }
                    setAlignment(Pos.CENTER);
                }
            });
            
            // Colonne Quantité
            TableColumn<StockHistory, Integer> quantiteColumn = new TableColumn<>("Quantité");
            quantiteColumn.setPrefWidth(100);
            quantiteColumn.setCellValueFactory(new PropertyValueFactory<>("quantite"));
            quantiteColumn.setCellFactory(column -> new TableCell<StockHistory, Integer>() {
                @Override
                protected void updateItem(Integer value, boolean empty) {
                    super.updateItem(value, empty);
                    if (empty || value == null) {
                        setText(null);
                    } else {
                        String sign = value >= 0 ? "+" : "";
                        setText(sign + value.toString());
                    }
                    setAlignment(Pos.CENTER);
                }
            });
            
            // Colonne Nouveau stock
            TableColumn<StockHistory, Integer> nouveauStockColumn = new TableColumn<>("Nouveau stock");
            nouveauStockColumn.setPrefWidth(100);
            nouveauStockColumn.setCellValueFactory(new PropertyValueFactory<>("nouveauStock"));
            nouveauStockColumn.setCellFactory(column -> new TableCell<StockHistory, Integer>() {
                @Override
                protected void updateItem(Integer value, boolean empty) {
                    super.updateItem(value, empty);
                    if (empty || value == null) {
                        setText(null);
                    } else {
                        setText(value.toString());
                    }
                    setAlignment(Pos.CENTER);
                }
            });
            
            // Colonne Description
            TableColumn<StockHistory, String> descriptionColumn = new TableColumn<>("Description");
            descriptionColumn.setPrefWidth(300);
            descriptionColumn.setCellValueFactory(new PropertyValueFactory<>("description"));
            
            historyTable.getColumns().addAll(dateColumn, typeColumn, ancienStockColumn, 
                                             quantiteColumn, nouveauStockColumn, descriptionColumn);
            historyTable.setItems(FXCollections.observableArrayList(history));
            
            // Layout
            VBox vbox = new VBox(10);
            vbox.setPadding(new javafx.geometry.Insets(15));
            vbox.getChildren().add(new Label("Historique des mouvements de stock"));
            vbox.getChildren().add(historyTable);
            
            Scene scene = new Scene(vbox, 900, 500);
            historyStage.setScene(scene);
            historyStage.show();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Erreur", "Impossible de charger l'historique : " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }
}
