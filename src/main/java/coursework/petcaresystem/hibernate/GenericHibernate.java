package coursework.petcaresystem.hibernate;

import coursework.petcaresystem.model.Service;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;

import java.util.List;

public class GenericHibernate {

    private final EntityManagerFactory entityManagerFactory;

    public GenericHibernate(EntityManagerFactory entityManagerFactory) {
        this.entityManagerFactory = entityManagerFactory;
    }

    public <T> void create(T object) {
        EntityManager manager = entityManagerFactory.createEntityManager();
        try {
            EntityTransaction transaction = manager.getTransaction();
            transaction.begin();
            manager.persist(object);
            transaction.commit();
        } catch (RuntimeException error) {
            if (manager.getTransaction().isActive()) {
                manager.getTransaction().rollback();
            }
            throw error;
        } finally {
            manager.close();
        }
    }

    public <T> T read(Class<T> type, int id) {
        EntityManager manager = entityManagerFactory.createEntityManager();
        try {
            return manager.find(type, id);
        } finally {
            manager.close();
        }
    }

    public <T> List<T> readAll(Class<T> type) {
        EntityManager manager = entityManagerFactory.createEntityManager();
        try {
            CriteriaBuilder builder = manager.getCriteriaBuilder();
            CriteriaQuery<T> query = builder.createQuery(type);
            query.select(query.from(type));
            return manager.createQuery(query).getResultList();
        } finally {
            manager.close();
        }
    }

    public <T> List<T> searchByText(Class<T> type, String field, String value) {
        EntityManager manager = entityManagerFactory.createEntityManager();
        try {
            CriteriaBuilder builder = manager.getCriteriaBuilder();
            CriteriaQuery<T> query = builder.createQuery(type);
            Root<T> root = query.from(type);
            query.select(root).where(builder.like(builder.lower(root.get(field)),
                    "%" + value.toLowerCase() + "%"));
            return manager.createQuery(query).getResultList();
        } finally {
            manager.close();
        }
    }

    public <T> T update(T object) {
        EntityManager manager = entityManagerFactory.createEntityManager();
        try {
            EntityTransaction transaction = manager.getTransaction();
            transaction.begin();
            T updated = manager.merge(object);
            transaction.commit();
            return updated;
        } catch (RuntimeException error) {
            if (manager.getTransaction().isActive()) {
                manager.getTransaction().rollback();
            }
            throw error;
        } finally {
            manager.close();
        }
    }

    public <T> void delete(Class<T> type, int id) {
        EntityManager manager = entityManagerFactory.createEntityManager();
        try {
            EntityTransaction transaction = manager.getTransaction();
            transaction.begin();
            T object = manager.find(type, id);
            if (object != null) {
                if (object instanceof Service service) {
                    long bookings = manager.createQuery(
                                    "select count(r) from Reservation r where r.service.id = :serviceId", Long.class)
                            .setParameter("serviceId", id)
                            .getSingleResult();
                    if (bookings > 0) {
                        service.setActive(false);
                    } else {
                        manager.remove(object);
                    }
                } else {
                    manager.remove(object);
                }
            }
            transaction.commit();
        } catch (RuntimeException error) {
            if (manager.getTransaction().isActive()) {
                manager.getTransaction().rollback();
            }
            throw error;
        } finally {
            manager.close();
        }
    }
}
