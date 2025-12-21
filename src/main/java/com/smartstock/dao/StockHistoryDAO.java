package com.smartstock.dao;

import com.smartstock.config.HibernateUtil;
import com.smartstock.entities.Product;
import com.smartstock.entities.StockHistory;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.query.Query;

import java.util.List;

public class StockHistoryDAO {

    private final SessionFactory sessionFactory;

    public StockHistoryDAO() {
        this.sessionFactory = HibernateUtil.getSessionFactory();
    }

    // CREATE
    public void save(StockHistory stockHistory) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            session.save(stockHistory);
            session.flush(); // Force immediate write to database
            tx.commit();
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    // READ - Find all history for a product, sorted by date descending
    public List<StockHistory> findByProduct(Product product) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<StockHistory> query = session.createQuery(
                    "from StockHistory sh where sh.product = :product order by sh.date desc", 
                    StockHistory.class);
            query.setParameter("product", product);
            List<StockHistory> history = query.list();
            tx.commit();
            return history;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    // READ - Find all history for a product by product ID
    public List<StockHistory> findByProductId(Long productId) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<StockHistory> query = session.createQuery(
                    "from StockHistory sh where sh.product.id = :productId order by sh.date desc", 
                    StockHistory.class);
            query.setParameter("productId", productId);
            List<StockHistory> history = query.list();
            tx.commit();
            return history;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    // READ - Find all history
    public List<StockHistory> findAll() {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<StockHistory> query = session.createQuery(
                    "from StockHistory sh order by sh.date desc", StockHistory.class);
            List<StockHistory> history = query.list();
            tx.commit();
            return history;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }
}

