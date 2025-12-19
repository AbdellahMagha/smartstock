package com.smartstock.dao;

import com.smartstock.config.HibernateUtil;
import com.smartstock.entities.Order;
import com.smartstock.entities.OrderLine;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.query.Query;

import java.util.List;

public class OrderLineDAO {

    private final SessionFactory sessionFactory;

    public OrderLineDAO() {
        this.sessionFactory = HibernateUtil.getSessionFactory();
    }

    // CREATE
    public void save(OrderLine orderLine) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            session.saveOrUpdate(orderLine);
            tx.commit();
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    // READ
    public OrderLine findById(Long id) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            OrderLine orderLine = session.get(OrderLine.class, id);
            tx.commit();
            return orderLine;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    /**
     * Trouve toutes les lignes d'une commande
     */
    public List<OrderLine> findByOrder(Order order) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<OrderLine> query = session.createQuery(
                    "SELECT ol FROM OrderLine ol LEFT JOIN FETCH ol.product WHERE ol.order = :order", 
                    OrderLine.class);
            query.setParameter("order", order);
            List<OrderLine> lines = query.list();
            tx.commit();
            return lines;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    // UPDATE
    public void update(OrderLine orderLine) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            session.merge(orderLine);
            tx.commit();
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    // DELETE
    public void delete(OrderLine orderLine) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            session.delete(session.contains(orderLine) ? orderLine : session.merge(orderLine));
            tx.commit();
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    public void deleteById(Long id) {
        OrderLine orderLine = findById(id);
        if (orderLine != null) delete(orderLine);
    }
}

