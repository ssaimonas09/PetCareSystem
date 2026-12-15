package coursework.petcaresystem.controllers;

import coursework.petcaresystem.hibernate.GenericHibernate;
import coursework.petcaresystem.model.*;
import javafx.collections.ObservableList;

import java.util.HashMap;
import java.util.Map;

/** Loads desktop domain collections from Hibernate and links bidirectional in-memory references. */
final class MainDataGraphLoader {
    private MainDataGraphLoader() {}

    static void reloadAll(GenericHibernate hibernate, User viewer,
                          ObservableList<User> users,
                          ObservableList<Company> companies,
                          ObservableList<Pet> pets,
                          ObservableList<Service> services,
                          ObservableList<Reservation> reservations) {
        reservations.setAll(hibernate.reservationsFor(viewer));
        if (viewer instanceof Administrator) {
            users.setAll(hibernate.readAll(User.class));
            companies.setAll(hibernate.readAll(Company.class));
            pets.setAll(hibernate.readAll(Pet.class));
            services.setAll(hibernate.readAll(Service.class));
        } else if (viewer instanceof Client) {
            users.setAll(viewer);
            companies.setAll(hibernate.readAll(Company.class));
            services.setAll(hibernate.readAll(Service.class));
            pets.setAll(hibernate.findByIdParameter(Pet.class, "from Pet p where p.owner.id = :id", viewer.getId()));
        } else {
            Company company = viewer instanceof CompanyOwner owner ? owner.getCompany()
                    : viewer instanceof Employee employee ? employee.getCompany() : null;
            int id = company == null ? -1 : company.getId();
            companies.setAll(hibernate.findByIdParameter(Company.class, "from Company c where c.id = :id", id));
            services.setAll(hibernate.findByIdParameter(Service.class, "from Service s where s.company.id = :id", id));
            users.clear();
            if (viewer instanceof CompanyOwner) {
                users.addAll(hibernate.findByIdParameter(Employee.class, "from Employee e where e.company.id = :id", id));
            }
            users.add(viewer);
            pets.clear();
        }

        Map<Integer, User> userById = new HashMap<>();
        Map<Integer, Company> companyById = new HashMap<>();
        Map<Integer, Pet> petById = new HashMap<>();
        Map<Integer, Service> serviceById = new HashMap<>();

        for (User user : users) userById.put(user.getId(), user);
        for (Company company : companies) companyById.put(company.getId(), company);
        for (Pet pet : pets) petById.put(pet.getId(), pet);
        for (Service service : services) serviceById.put(service.getId(), service);

        for (User user : users) {
            if (user instanceof Employee employee && employee.getCompany() != null) {
                Company company = companyById.get(employee.getCompany().getId());
                employee.setCompany(company);
                if (company != null) company.getEmployees().add(employee);
            }
            if (user instanceof CompanyOwner owner && owner.getCompany() != null) {
                Company company = companyById.get(owner.getCompany().getId());
                owner.setCompany(company);
                if (company != null) company.setOwner(owner);
            }
        }
        for (Pet pet : pets) {
            if (pet.getOwner() != null) {
                Client owner = (Client) userById.get(pet.getOwner().getId());
                pet.setOwner(owner);
                if (owner != null) owner.getPets().add(pet);
            }
        }
        for (Service service : services) {
            if (service.getCompany() != null) {
                Company company = companyById.get(service.getCompany().getId());
                service.setCompany(company);
                if (company != null) company.getServices().add(service);
            }
            for (int i = 0; i < service.getEmployees().size(); i++) {
                Employee employee = service.getEmployees().get(i);
                if (userById.get(employee.getId()) instanceof Employee loaded) service.getEmployees().set(i, loaded);
            }
        }
        for (Reservation reservation : reservations) {
            Client client = (Client) userById.get(reservation.getClient().getId());
            Pet pet = petById.get(reservation.getPet().getId());
            Service service = serviceById.get(reservation.getService().getId());
            Employee employee = (Employee) userById.get(reservation.getEmployee().getId());
            if (client != null) client.getReservations().add(reservation);
            if (pet != null) pet.getReservations().add(reservation);
            if (service != null) service.getReservations().add(reservation);
            if (employee != null) employee.getReservations().add(reservation);
        }
    }
}
