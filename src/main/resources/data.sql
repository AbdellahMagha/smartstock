-- Script SQL pour données de test SmartStock
-- 5 Fournisseurs et 10 Produits

USE smart_stock;

-- Désactiver temporairement les vérifications de clés étrangères
SET FOREIGN_KEY_CHECKS = 0;

-- Supprimer les données existantes (optionnel)
DELETE FROM product;
DELETE FROM supplier;

-- Réinitialiser les auto-increment
ALTER TABLE product AUTO_INCREMENT = 1;
ALTER TABLE supplier AUTO_INCREMENT = 1;

-- Réactiver les vérifications de clés étrangères
SET FOREIGN_KEY_CHECKS = 1;

-- Insertion des Fournisseurs (5) - IMPORTANT: Insérer d'abord les fournisseurs
INSERT INTO supplier (id, name, phone, address) VALUES
(1, 'TechCorp', '01 23 45 67 89', '123 Rue de la Technologie, Paris'),
(2, 'ElectroMax', '02 34 56 78 90', '456 Avenue des Électroniques, Lyon'),
(3, 'FoodDistrib', '03 45 67 89 01', '789 Boulevard de l''Alimentation, Marseille'),
(4, 'FashionStyle', '04 56 78 90 12', '321 Rue de la Mode, Toulouse'),
(5, 'HomeDecor', '05 67 89 01 23', '654 Place du Mobilier, Bordeaux');

-- Insertion des Produits (10) - Après les fournisseurs
INSERT INTO product (name, category, price, stock, alertThreshold, supplier_id) VALUES
('Ordinateur Portable HP', 'Informatique', 899.99, 15, 5, 1),
('Smartphone Samsung Galaxy', 'Électronique', 699.99, 8, 3, 2),
('Tablette iPad', 'Électronique', 499.99, 12, 4, 2),
('Café Arabica 1kg', 'Alimentation', 12.99, 50, 10, 3),
('Pâtes Spaghetti 500g', 'Alimentation', 1.99, 200, 50, 3),
('T-Shirt Coton Blanc', 'Vêtements', 19.99, 30, 10, 4),
('Jean Slim Fit', 'Vêtements', 49.99, 20, 5, 4),
('Canapé 3 places', 'Mobilier', 799.99, 5, 2, 5),
('Table Basse Moderne', 'Mobilier', 299.99, 8, 3, 5),
('Souris Sans Fil Logitech', 'Informatique', 29.99, 25, 8, 1);

-- Vérification
SELECT 'Fournisseurs insérés:' as Info, COUNT(*) as Nombre FROM supplier;
SELECT 'Produits insérés:' as Info, COUNT(*) as Nombre FROM product;

