package com.smartstock.dao;

import com.smartstock.entities.Product;
import com.smartstock.entities.Supplier;
import com.smartstock.config.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.query.Query;

import java.util.List;

public class ProductDAO {

    private final SessionFactory sessionFactory;

    public ProductDAO() {
        this.sessionFactory = HibernateUtil.getSessionFactory();
    }

    // CREATE
    public void save(Product product) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            session.saveOrUpdate(product);
            tx.commit();
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    // READ
    public Product findById(Long id) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Product product = session.get(Product.class, id);
            tx.commit();
            return product;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    /**
     * Charge les produits avec les fournisseurs (JOIN FETCH pour éviter lazy problems)
     */
    public List<Product> findAll() {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<Product> query = session.createQuery(
                    "SELECT DISTINCT p FROM Product p LEFT JOIN FETCH p.supplier ORDER BY p.name", Product.class);
            List<Product> products = query.list();
            tx.commit();
            return products;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    // UPDATE
    public void update(Product product) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            session.merge(product);
            session.flush(); // Force immediate write to database
            tx.commit();
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    // DELETE
    public void delete(Product product) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            session.delete(session.contains(product) ? product : session.merge(product));
            tx.commit();
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    public void deleteById(Long id) {
        Product p = findById(id);
        if (p != null) delete(p);
    }

    // SEARCH
    public List<Product> searchByName(String name) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<Product> query = session.createQuery(
                    "SELECT DISTINCT p FROM Product p LEFT JOIN FETCH p.supplier WHERE lower(p.name) like :name ORDER BY p.name",
                    Product.class);
            query.setParameter("name", "%" + name.toLowerCase() + "%");
            List<Product> products = query.list();
            tx.commit();
            return products;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    public List<Product> searchByCategory(String category) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<Product> query = session.createQuery(
                    "SELECT DISTINCT p FROM Product p LEFT JOIN FETCH p.supplier WHERE lower(p.category) like :cat ORDER BY p.name",
                    Product.class);
            query.setParameter("cat", "%" + category.toLowerCase() + "%");
            List<Product> products = query.list();
            tx.commit();
            return products;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    public List<Product> searchBySupplier(Supplier supplier) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<Product> query = session.createQuery(
                    "SELECT DISTINCT p FROM Product p LEFT JOIN FETCH p.supplier WHERE p.supplier = :supplier ORDER BY p.name",
                    Product.class);
            query.setParameter("supplier", supplier);
            List<Product> products = query.list();
            tx.commit();
            return products;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    // FILTERS
    public List<Product> findLowStock() {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<Product> query = session.createQuery(
                    "SELECT DISTINCT p FROM Product p LEFT JOIN FETCH p.supplier " +
                            "WHERE p.stock < p.alertThreshold ORDER BY (p.stock - p.alertThreshold) ASC", Product.class);
            List<Product> products = query.list();
            tx.commit();
            return products;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    public List<Product> findOutOfStock() {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<Product> query = session.createQuery(
                    "SELECT DISTINCT p FROM Product p LEFT JOIN FETCH p.supplier WHERE p.stock = 0 ORDER BY p.name", Product.class);
            List<Product> products = query.list();
            tx.commit();
            return products;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    // STATISTICS
    public Long countAll() {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<Long> q = session.createQuery("select count(p) from Product p", Long.class);
            Long count = q.uniqueResult();
            tx.commit();
            return count;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    public Long countOutOfStock() {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<Long> q = session.createQuery("select count(p) from Product p where p.stock = 0", Long.class);
            Long count = q.uniqueResult();
            tx.commit();
            return count;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    public Long countLowStock() {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<Long> q = session.createQuery("select count(p) from Product p where p.stock < p.alertThreshold", Long.class);
            Long count = q.uniqueResult();
            tx.commit();
            return count;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    // UNIQUENESS
    public boolean existsByName(String name) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<Long> q = session.createQuery("select count(p) from Product p where lower(p.name) = :name", Long.class);
            q.setParameter("name", name.toLowerCase());
            Long count = q.uniqueResult();
            tx.commit();
            return count != null && count > 0;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    public boolean existsByNameExcludingId(String name, Long excludeId) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<Long> q = session.createQuery(
                    "select count(p) from Product p where lower(p.name) = :name and p.id != :excludeId", Long.class);
            q.setParameter("name", name.toLowerCase());
            q.setParameter("excludeId", excludeId);
            Long count = q.uniqueResult();
            tx.commit();
            return count != null && count > 0;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    /**
     * Transfère tous les produits d'un fournisseur vers un autre
     * Utilisé lors de la suppression d'un fournisseur
     */
    public int transferProducts(Supplier fromSupplier, Supplier toSupplier) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<Product> query = session.createQuery(
                    "from Product p where p.supplier = :fromSupplier", Product.class);
            query.setParameter("fromSupplier", fromSupplier);
            List<Product> products = query.list();
            
            int count = 0;
            for (Product product : products) {
                product.setSupplier(toSupplier);
                session.update(product);
                count++;
            }
            
            tx.commit();
            return count;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    /**
     * Trouve tous les produits d'un fournisseur
     */
    public List<Product> findBySupplier(Supplier supplier) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<Product> query = session.createQuery(
                    "from Product p where p.supplier = :supplier order by p.name", Product.class);
            query.setParameter("supplier", supplier);
            List<Product> products = query.list();
            tx.commit();
            return products;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }
}
