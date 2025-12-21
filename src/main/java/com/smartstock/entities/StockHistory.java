package com.smartstock.entities;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "stock_history")
public class StockHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "produit_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private LocalDateTime date;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_operation", nullable = false)
    private OperationType typeOperation;

    @Column(name = "ancien_stock", nullable = false)
    private Integer ancienStock;

    @Column(nullable = false)
    private Integer quantite;

    @Column(name = "nouveau_stock", nullable = false)
    private Integer nouveauStock;

    private String description;

    public enum OperationType {
        AJOUT_COMMANDE,
        MODIFICATION_MANUELLE
    }

    public StockHistory() {
        this.date = LocalDateTime.now();
    }

    public StockHistory(Product product, OperationType typeOperation, Integer ancienStock, 
                       Integer quantite, Integer nouveauStock, String description) {
        this();
        this.product = product;
        this.typeOperation = typeOperation;
        this.ancienStock = ancienStock;
        this.quantite = quantite;
        this.nouveauStock = nouveauStock;
        this.description = description;
    }

    // Getters & Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public void setDate(LocalDateTime date) {
        this.date = date;
    }

    public OperationType getTypeOperation() {
        return typeOperation;
    }

    public void setTypeOperation(OperationType typeOperation) {
        this.typeOperation = typeOperation;
    }

    public Integer getAncienStock() {
        return ancienStock;
    }

    public void setAncienStock(Integer ancienStock) {
        this.ancienStock = ancienStock;
    }

    public Integer getQuantite() {
        return quantite;
    }

    public void setQuantite(Integer quantite) {
        this.quantite = quantite;
    }

    public Integer getNouveauStock() {
        return nouveauStock;
    }

    public void setNouveauStock(Integer nouveauStock) {
        this.nouveauStock = nouveauStock;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}

