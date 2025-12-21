package com.smartstock.controllers;

import com.smartstock.dao.OrderDAO;
import com.smartstock.entities.Order;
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

import java.time.LocalDate;
import java.util.List;

public class OrderController {

    @FXML private TableView<Order> orderTable;
    @FXML private TableColumn<Order, LocalDate> dateColumn;
    @FXML private TableColumn<Order, String> supplierColumn;
    @FXML private TableColumn<Order, Double> totalColumn;
    @FXML private TableColumn<Order, Integer> linesCountColumn;
    @FXML private Button newOrderButton;
    @FXML private Button viewButton;
    @FXML private Label totalOrdersLabel;
    @FXML private Label totalAmountLabel;
    @FXML private Pagination pagination;

    private OrderDAO orderDAO;
    private ObservableList<Order> orderList = FXCollections.observableArrayList();
    private FilteredList<Order> filteredOrders;
    private static final int ITEMS_PER_PAGE = 10;

    @FXML
    public void initialize() {
        orderDAO = new OrderDAO();
        loadOrders();
        filteredOrders = new FilteredList<>(orderList, o -> true);

        setupTableColumns();
        setupButtons();
        updatePagination();

        if (!orderList.isEmpty()) {
            orderTable.getSelectionModel().selectFirst();
        }
        
        // Rafraîchir les données périodiquement pour synchroniser les données du fournisseur après modification
        // Note: Les données sont aussi rechargées à chaque fois qu'on appelle loadOrders() 
        // car OrderDAO.findAll() utilise evict() pour forcer le rechargement depuis la base
    }

    private void setupTableColumns() {
        dateColumn.setCellValueFactory(new PropertyValueFactory<>("date"));
        supplierColumn.setCellValueFactory(cell -> {
            Supplier s = cell.getValue().getSupplier();
            return new javafx.beans.property.SimpleStringProperty(s != null ? s.getName() : "");
        });
        totalColumn.setCellValueFactory(new PropertyValueFactory<>("total"));
        linesCountColumn.setCellValueFactory(cell -> {
            Order order = cell.getValue();
            int count = order.getOrderLines() != null ? order.getOrderLines().size() : 0;
            return new javafx.beans.property.SimpleIntegerProperty(count).asObject();
        });
    }

    private void setupButtons() {
        newOrderButton.setOnAction(e -> openOrderForm(null));
        viewButton.setOnAction(e -> {
            Order selected = orderTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                openOrderForm(selected); // Ouvrir en mode visualisation
            } else {
                showAlert("Sélection requise", "Veuillez sélectionner une commande.", Alert.AlertType.WARNING);
            }
        });
    }

    private void updatePagination() {
        if (filteredOrders == null) return;

        int totalItems = filteredOrders.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) totalItems / ITEMS_PER_PAGE));
        pagination.setPageCount(totalPages);

        pagination.setPageFactory(pageIndex -> {
            int from = pageIndex * ITEMS_PER_PAGE;
            int to = Math.min(from + ITEMS_PER_PAGE, filteredOrders.size());

            if (from >= to) {
                orderTable.setItems(FXCollections.observableArrayList());
                return orderTable;
            }

            ObservableList<Order> pageItems = FXCollections.observableArrayList(
                    filteredOrders.subList(from, to));
            SortedList<Order> sorted = new SortedList<>(pageItems);
            sorted.comparatorProperty().bind(orderTable.comparatorProperty());
            orderTable.setItems(sorted);
            return orderTable;
        });

        if (pagination.getCurrentPageIndex() >= pagination.getPageCount()) {
            pagination.setCurrentPageIndex(0);
        }
    }

    private void loadOrders() {
        try {
            List<Order> orders = orderDAO.findAll();
            System.out.println("DEBUG: commandes chargées = " + orders.size());
            orderList.setAll(orders);

            if (filteredOrders == null) {
                filteredOrders = new FilteredList<>(orderList, o -> true);
            } else {
                filteredOrders = new FilteredList<>(orderList, filteredOrders.getPredicate());
            }
        } catch (Exception e) {
            e.printStackTrace();
            orderList.clear();
        }

        updatePagination();
        updateStatistics();
    }

    private void updateStatistics() {
        try {
            long total = orderList.size();
            double totalAmount = orderList.stream()
                    .mapToDouble(Order::getTotal)
                    .sum();

            totalOrdersLabel.setText("Total commandes: " + total);
            totalAmountLabel.setText("Montant total: " + String.format("%.2f €", totalAmount));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void openOrderForm(Order order) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/smartstock/order-form.fxml")
            );

            Stage stage = new Stage();
            stage.initModality(Modality.WINDOW_MODAL);
            stage.initOwner(orderTable.getScene() != null ? orderTable.getScene().getWindow() : null);
            Scene scene = new Scene(loader.load());
            stage.setScene(scene);

            Object ctrl = loader.getController();
            if (ctrl != null) {
                try {
                    var form = (OrderFormController) ctrl;
                    form.setOrder(order);
                    form.setOrderController(this);
                    if (order != null) {
                        form.setReadOnly(true); // Mode visualisation pour commandes existantes
                    }
                } catch (ClassCastException ex) {
                    System.err.println("OrderFormController not found or signature mismatch.");
                }
            }

            stage.setTitle(order == null ? "Nouvelle commande" : "Détail commande");
            stage.showAndWait();

            refreshData();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Erreur", "Impossible d'ouvrir le formulaire", Alert.AlertType.ERROR);
        }
    }

    public void refreshData() {
        loadOrders();
    }

    private void showAlert(String title, String message, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}

