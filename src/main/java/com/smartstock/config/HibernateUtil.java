package com.smartstock.config;

import com.smartstock.entities.Order;
import com.smartstock.entities.OrderLine;
import com.smartstock.entities.Product;
import com.smartstock.entities.StockHistory;
import com.smartstock.entities.Supplier;
import org.hibernate.SessionFactory;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.cfg.Configuration;
import org.hibernate.service.ServiceRegistry;

public class HibernateUtil {

    private static final SessionFactory sessionFactory = buildSessionFactory();

    private static SessionFactory buildSessionFactory() {
        try {
            Configuration configuration = new Configuration().configure("hibernate.cfg.xml");
            
            // Ajouter explicitement les classes annotées pour s'assurer qu'elles sont chargées
            configuration.addAnnotatedClass(Product.class);
            configuration.addAnnotatedClass(Supplier.class);
            configuration.addAnnotatedClass(Order.class);
            configuration.addAnnotatedClass(OrderLine.class);
            configuration.addAnnotatedClass(StockHistory.class);
            
            ServiceRegistry serviceRegistry = new StandardServiceRegistryBuilder()
                    .applySettings(configuration.getProperties()).build();
            return configuration.buildSessionFactory(serviceRegistry);
        } catch (Throwable ex) {
            System.err.println("Initial SessionFactory creation failed. " + ex);
            throw new ExceptionInInitializerError(ex);
        }
    }

    public static SessionFactory getSessionFactory() {
        return sessionFactory;
    }

    public static void shutdown() {
        getSessionFactory().close();
    }
}
