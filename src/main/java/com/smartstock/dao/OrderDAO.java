package com.smartstock.dao;

import com.smartstock.config.HibernateUtil;
import com.smartstock.entities.Order;
import com.smartstock.entities.Supplier;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.query.Query;

import java.time.LocalDate;
import java.util.List;

public class OrderDAO {

    private final SessionFactory sessionFactory;

    public OrderDAO() {
        this.sessionFactory = HibernateUtil.getSessionFactory();
    }

    // CREATE
    public void save(Order order) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            // Calculer le total avant de sauvegarder
            order.calculateTotal();
            session.saveOrUpdate(order);
            tx.commit();
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    // READ
    public Order findById(Long id) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<Order> query = session.createQuery(
                    "SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.supplier LEFT JOIN FETCH o.orderLines ol LEFT JOIN FETCH ol.product WHERE o.id = :id", 
                    Order.class);
            query.setParameter("id", id);
            Order order = query.uniqueResult();
            tx.commit();
            return order;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    /**
     * Charge toutes les commandes avec leurs fournisseurs et lignes
     * Utilise JOIN FETCH pour charger les fournisseurs à jour depuis la base de données
     */
    public List<Order> findAll() {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<Order> query = session.createQuery(
                    "SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.supplier LEFT JOIN FETCH o.orderLines ol LEFT JOIN FETCH ol.product ORDER BY o.date DESC", 
                    Order.class);
            List<Order> orders = query.list();
            tx.commit();
            // Détacher les entités pour forcer le rechargement à la prochaine requête
            for (Order order : orders) {
                session.evict(order);
            }
            return orders;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    /**
     * Trouve les commandes d'un fournisseur
     */
    public List<Order> findBySupplier(Supplier supplier) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<Order> query = session.createQuery(
                    "SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.supplier LEFT JOIN FETCH o.orderLines WHERE o.supplier = :supplier ORDER BY o.date DESC", 
                    Order.class);
            query.setParameter("supplier", supplier);
            List<Order> orders = query.list();
            tx.commit();
            return orders;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    /**
     * Trouve les commandes par date
     */
    public List<Order> findByDate(LocalDate date) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<Order> query = session.createQuery(
                    "SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.supplier LEFT JOIN FETCH o.orderLines WHERE o.date = :date ORDER BY o.date DESC", 
                    Order.class);
            query.setParameter("date", date);
            List<Order> orders = query.list();
            tx.commit();
            return orders;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    // UPDATE
    public void update(Order order) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            order.calculateTotal();
            session.merge(order);
            tx.commit();
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    // DELETE
    public void delete(Order order) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            session.delete(session.contains(order) ? order : session.merge(order));
            tx.commit();
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    public void deleteById(Long id) {
        Order order = findById(id);
        if (order != null) delete(order);
    }

    // STATISTICS
    public Long countAll() {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<Long> q = session.createQuery("select count(o) from Order o", Long.class);
            Long count = q.uniqueResult();
            tx.commit();
            return count;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }
}

