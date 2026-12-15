package coursework.petcaresystem.hibernate;

import coursework.petcaresystem.model.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import java.util.List;

public class CustomHibernate extends GenericHibernate {
    private final EntityManagerFactory entityManagerFactory;

    public CustomHibernate(EntityManagerFactory entityManagerFactory) {
        super(entityManagerFactory);
        this.entityManagerFactory = entityManagerFactory;
    }

    public boolean hasUsers() {
        try (EntityManager manager = entityManagerFactory.createEntityManager()) {
            return !manager.createQuery("select u.id from User u", Integer.class).setMaxResults(1).getResultList().isEmpty();
        }
    }

    public User findUserByUsername(String username) {
        EntityManager manager = entityManagerFactory.createEntityManager();
        try {
            CriteriaBuilder builder = manager.getCriteriaBuilder();
            CriteriaQuery<User> query = builder.createQuery(User.class);
            Root<User> root = query.from(User.class);
            query.select(root).where(builder.equal(root.get("username"), username));
            List<User> matches = manager.createQuery(query).setMaxResults(1).getResultList();
            return matches.isEmpty() ? null : matches.get(0);
        } finally {
            manager.close();
        }
    }
}
