package coursework.petcaresystem.hibernate;

import coursework.petcaresystem.model.*;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.time.LocalDate;
import coursework.petcaresystem.validation.EmployeeCalendar;
import coursework.petcaresystem.validation.ReservationRules;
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

    public int nextId(String entityName) {
        // The saved counter remembers IDs even after an object is deleted.
        EntityManager manager = entityManagerFactory.createEntityManager();
        try {
            EntityTransaction transaction = manager.getTransaction();
            transaction.begin();
            int updated = manager.createNativeQuery(
                            "UPDATE EntityIdCounter SET last_id = LAST_INSERT_ID(last_id + 1) WHERE entity_name = :name")
                    .setParameter("name", entityName)
                    .executeUpdate();
            if (updated != 1) {
                throw new IllegalStateException("Missing ID counter for " + entityName);
            }
            int id = ((Number) manager.createNativeQuery("SELECT LAST_INSERT_ID()")
                    .getSingleResult()).intValue();
            transaction.commit();
            return id;
        } catch (RuntimeException error) {
            if (manager.getTransaction().isActive()) manager.getTransaction().rollback();
            throw error;
        } finally {
            manager.close();
        }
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

    public <T> List<T> findByIdParameter(Class<T> type, String jpql, int id) {
        try (EntityManager manager = entityManagerFactory.createEntityManager()) {
            return manager.createQuery(jpql, type).setParameter("id", id).getResultList();
        }
    }

    public List<Reservation> reservationsFor(User viewer) {
        if (viewer instanceof Administrator) return readAll(Reservation.class);
        if (viewer instanceof CompanyOwner owner && owner.getCompany() != null)
            return findByIdParameter(Reservation.class, "from Reservation r where r.service.company.id = :id", owner.getCompany().getId());
        if (viewer instanceof Employee)
            return findByIdParameter(Reservation.class, "from Reservation r where r.employee.id = :id", viewer.getId());
        if (viewer instanceof Client)
            return findByIdParameter(Reservation.class, "from Reservation r where r.client.id = :id", viewer.getId());
        return List.of();
    }

    /** The REST booking path locks the same employee row before checking capacity. */
    public void saveReservation(Reservation value, boolean creating) {
        try (EntityManager manager = entityManagerFactory.createEntityManager()) {
            manager.getTransaction().begin();
            try {
                Employee employee = manager.find(Employee.class, value.getEmployee().getId(), LockModeType.PESSIMISTIC_WRITE);
                Reservation stored = creating ? null : manager.find(Reservation.class, value.getId(), LockModeType.PESSIMISTIC_WRITE);
                if (!creating && stored == null) throw new IllegalArgumentException("The reservation no longer exists.");
                Service service = manager.find(Service.class, value.getService().getId());
                Client client = manager.find(Client.class, value.getClient().getId());
                Pet pet = manager.find(Pet.class, value.getPet().getId());
                ReservationRules.validate(value.getDate(), value.getTime(), client, pet, service, employee,
                        creating, creating ? null : stored.getStatus(), value.getStatus());
                boolean moved = creating || !stored.getDate().equals(value.getDate()) || !stored.getTime().equals(value.getTime())
                        || stored.getEmployee().getId() != employee.getId() || stored.getService().getId() != service.getId();
                if (moved && EmployeeCalendar.BOOKED.contains(value.getStatus())) {
                    LocalDateTime start = LocalDateTime.parse(value.getDate() + "T" + value.getTime());
                    if (!start.isAfter(LocalDateTime.now()) || client.isBlocked() || employee.isBlocked()
                            || !employee.isActive() || !service.isActive() || !service.getCompany().isActive()
                            || !calendar(manager, employee.getId(), start.toLocalDate()).hasRoom(
                                    start, service.getDurationMinutes(), creating ? 0 : value.getId()))
                        throw new IllegalArgumentException("The selected time is unavailable. Choose another time or employee.");
                }
                if (creating) {
                    value.setClient(client); value.setPet(pet); value.setService(service); value.setEmployee(employee);
                    manager.persist(value);
                } else {
                    stored.setClient(client); stored.setPet(pet); stored.setService(service); stored.setEmployee(employee);
                    stored.setDate(value.getDate()); stored.setTime(value.getTime()); stored.setStatus(value.getStatus());
                    stored.setStatusReason(value.getStatusReason());
                }
                manager.getTransaction().commit();
            } catch (RuntimeException error) {
                if (manager.getTransaction().isActive()) manager.getTransaction().rollback();
                throw error;
            }
        }
    }

    private EmployeeCalendar calendar(EntityManager manager, int employeeId, LocalDate day) {
        var rules = manager.createQuery("from WorkSchedule s where s.employee.id = :id", WorkSchedule.class)
                .setParameter("id", employeeId).getResultList();
        var blocks = manager.createQuery("from ScheduleBlock b where b.employee.id = :id", ScheduleBlock.class)
                .setParameter("id", employeeId).getResultList();
        var bookings = manager.createQuery("from Reservation r where r.employee.id = :id and r.date between :first and :last " +
                        "and r.status in :booked", Reservation.class).setParameter("id", employeeId)
                .setParameter("first", day.minusDays(EmployeeCalendar.MAX_SERVICE_DAYS).toString())
                .setParameter("last", day.plusDays(EmployeeCalendar.MAX_SERVICE_DAYS).toString())
                .setParameter("booked", EmployeeCalendar.BOOKED).getResultList();
        return new EmployeeCalendar(rules, blocks, bookings);
    }

    public void saveAddress(Address address, boolean creating) {
        try (EntityManager manager = entityManagerFactory.createEntityManager()) {
            manager.getTransaction().begin();
            try {
                Company company = manager.find(Company.class, address.getCompany().getId(), LockModeType.PESSIMISTIC_WRITE);
                if (company == null) throw new IllegalArgumentException("The selected company no longer exists.");
                long others = manager.createQuery("select count(a) from Address a where a.company.id = :company and a.id <> :id", Long.class)
                        .setParameter("company", company.getId()).setParameter("id", address.getId()).getSingleResult();
                if (others > 0) throw new IllegalArgumentException("This company already has address details.");
                if (!creating && manager.find(Address.class, address.getId()) == null)
                    throw new IllegalArgumentException("The address no longer exists.");
                company.setAddress(address.getStreetAddressLine1());
                company.setCity(address.getCity());
                address.setCompany(company);
                if (creating) manager.persist(address);
                else manager.merge(address);
                manager.getTransaction().commit();
            } catch (RuntimeException error) {
                if (manager.getTransaction().isActive()) manager.getTransaction().rollback();
                throw error;
            }
        }
    }

    public void markMessageRead(int messageId, User viewer) {
        changeLocked(Message.class, messageId, message -> {
            if (!(message instanceof Review) && message.isUnreadFor(viewer) && message.getReservation().hasParticipant(viewer))
                message.markReadNow();
        });
    }

    public void editOwnMessage(int messageId, User viewer, String title, String body) {
        changeLocked(Message.class, messageId, message -> {
            if (message instanceof Review || !message.getSender().sameUser(viewer) || !message.getReservation().hasParticipant(viewer))
                throw new IllegalArgumentException("Only the sender can edit this message.");
            if (body == null || body.isBlank() || body.length() > 4000 || title != null && title.length() > 255)
                throw new IllegalArgumentException("Enter up to 255 characters for the title and 1–4000 for the text.");
            message.setMessageTitle(title);
            message.setMessageBody(body.trim());
        });
    }

    public void editOwnComment(int commentId, User viewer, String body) {
        changeLocked(PublicComment.class, commentId, comment -> {
            if (comment.isDeleted() || !comment.getAuthor().sameUser(viewer))
                throw new IllegalArgumentException("Only the author can edit a visible comment.");
            comment.setBody(body);
        });
    }

    private <T> void changeLocked(Class<T> type, int id, java.util.function.Consumer<T> change) {
        try (EntityManager manager = entityManagerFactory.createEntityManager()) {
            manager.getTransaction().begin();
            try {
                T row = manager.find(type, id, LockModeType.PESSIMISTIC_WRITE);
                if (row == null) throw new IllegalArgumentException("The selected record no longer exists.");
                change.accept(row);
                manager.getTransaction().commit();
            } catch (RuntimeException error) {
                if (manager.getTransaction().isActive()) manager.getTransaction().rollback();
                throw error;
            }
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
            if (updated instanceof Company company) {
                manager.createQuery("update Address a set a.streetAddressLine1 = :street, a.city = :city where a.company.id = :id")
                        .setParameter("street", company.getAddress()).setParameter("city", company.getCity())
                        .setParameter("id", company.getId()).executeUpdate();
            }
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
                } else if (object instanceof CareLog) {
                    manager.createQuery("delete from CarePhoto p where p.careLog.id = :careLogId")
                            .setParameter("careLogId", id).executeUpdate();
                    manager.remove(object);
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
