package com.smartstock.dao;

import com.smartstock.config.HibernateUtil;
import com.smartstock.entities.Supplier;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.query.Query;

import java.util.List;

public class SupplierDAO {

    private final SessionFactory sessionFactory;

    public SupplierDAO() {
        this.sessionFactory = HibernateUtil.getSessionFactory();
    }

    // READ ALL, tri par nom
    public List<Supplier> findAll() {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<Supplier> q = session.createQuery("from Supplier s order by s.name", Supplier.class);
            List<Supplier> suppliers = q.list();
            tx.commit();
            return suppliers;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    public Supplier findById(Long id) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Supplier supplier = session.get(Supplier.class, id);
            tx.commit();
            return supplier;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    public Supplier findByName(String name) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<Supplier> q = session.createQuery("from Supplier s where lower(s.name) = :name", Supplier.class);
            q.setParameter("name", name.toLowerCase());
            Supplier supplier = q.uniqueResult();
            tx.commit();
            return supplier;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    // CREATE
    public void save(Supplier supplier) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            session.saveOrUpdate(supplier);
            session.flush(); // Force immediate write to database
            tx.commit();
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    // UPDATE
    public void update(Supplier supplier) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            session.merge(supplier);
            session.flush(); // Force immediate write to database
            tx.commit();
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    // DELETE
    public void delete(Supplier supplier) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            session.delete(session.contains(supplier) ? supplier : session.merge(supplier));
            tx.commit();
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    public void deleteById(Long id) {
        Supplier supplier = findById(id);
        if (supplier != null) delete(supplier);
    }

    // SEARCH
    public List<Supplier> searchByName(String name) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<Supplier> q = session.createQuery(
                    "from Supplier s where lower(s.name) like :name order by s.name", Supplier.class);
            q.setParameter("name", "%" + name.toLowerCase() + "%");
            List<Supplier> suppliers = q.list();
            tx.commit();
            return suppliers;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    public List<Supplier> searchByPhone(String phone) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<Supplier> q = session.createQuery(
                    "from Supplier s where s.phone like :phone order by s.name", Supplier.class);
            q.setParameter("phone", "%" + phone + "%");
            List<Supplier> suppliers = q.list();
            tx.commit();
            return suppliers;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    public List<Supplier> searchByAddress(String address) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<Supplier> q = session.createQuery(
                    "from Supplier s where lower(s.address) like :address order by s.name", Supplier.class);
            q.setParameter("address", "%" + address.toLowerCase() + "%");
            List<Supplier> suppliers = q.list();
            tx.commit();
            return suppliers;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    /**
     * Recherche globale (nom, téléphone, adresse)
     */
    public List<Supplier> search(String searchText) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            String lowerSearch = "%" + searchText.toLowerCase() + "%";
            Query<Supplier> q = session.createQuery(
                    "from Supplier s where lower(s.name) like :search " +
                    "or s.phone like :search " +
                    "or lower(s.address) like :search " +
                    "order by s.name", Supplier.class);
            q.setParameter("search", lowerSearch);
            List<Supplier> suppliers = q.list();
            tx.commit();
            return suppliers;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    // CONFLICT MANAGEMENT
    /**
     * Vérifie si un fournisseur a des produits associés
     */
    public boolean hasProducts(Long supplierId) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<Long> q = session.createQuery(
                    "select count(p) from Product p where p.supplier.id = :supplierId", Long.class);
            q.setParameter("supplierId", supplierId);
            Long count = q.uniqueResult();
            tx.commit();
            return count != null && count > 0;
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    /**
     * Compte le nombre de produits d'un fournisseur
     */
    public Long countProducts(Long supplierId) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            Query<Long> q = session.createQuery(
                    "select count(p) from Product p where p.supplier.id = :supplierId", Long.class);
            q.setParameter("supplierId", supplierId);
            Long count = q.uniqueResult();
            tx.commit();
            return count != null ? count : 0L;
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
            Query<Long> q = session.createQuery(
                    "select count(s) from Supplier s where lower(s.name) = :name", Long.class);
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
                    "select count(s) from Supplier s where lower(s.name) = :name and s.id != :excludeId", Long.class);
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
}
