package coursework.petcaresystem.controllers;

import coursework.petcaresystem.enums.UserRole;
import coursework.petcaresystem.model.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.List;

/** Role-based authorization and record-scoping rules for the desktop workspace. */
final class MainAccessPolicy {
    private MainAccessPolicy() {}

    static boolean canManageCompany(User currentUser, Company company) {
        if (currentUser == null || company == null) return false;
        if (currentUser.getRole() == UserRole.ADMIN) return true;
        return currentUser instanceof CompanyOwner owner && owner.getCompany() != null
                && owner.getCompany().getId() == company.getId();
    }

    static boolean canManageUser(User currentUser, User user) {
        if (currentUser == null || user == null) return false;
        if (currentUser.getRole() == UserRole.ADMIN) return true;
        return user instanceof Employee employee && canManageCompany(currentUser, employee.getCompany());
    }

    static boolean canManageReservation(User currentUser, Reservation reservation) {
        if (currentUser == null || reservation == null) return false;
        if (currentUser.getRole() == UserRole.ADMIN) return true;
        if (currentUser instanceof Client) {
            return reservation.getClient() != null
                    && reservation.getClient().getId() == currentUser.getId();
        }
        return currentUser instanceof CompanyOwner
                && reservation.getService() != null
                && canManageCompany(currentUser, reservation.getService().getCompany());
    }

    static boolean canManageService(User currentUser, Service service) {
        if (currentUser == null) return false;
        if (currentUser.getRole() == UserRole.ADMIN) return true;
        if (!(currentUser instanceof CompanyOwner owner) || owner.getCompany() == null) return false;
        return service == null || service.getCompany() != null
                && service.getCompany().getId() == owner.getCompany().getId();
    }

    static ObservableList<Company> manageableCompanies(User currentUser, List<Company> companies) {
        ObservableList<Company> allowed = FXCollections.observableArrayList();
        for (Company company : companies) {
            if (canManageCompany(currentUser, company)) allowed.add(company);
        }
        return allowed;
    }

    static ObservableList<User> manageableEmployees(User currentUser, List<User> users) {
        ObservableList<User> allowed = FXCollections.observableArrayList();
        for (User user : users) {
            if (user instanceof Employee employee && canManageCompany(currentUser, employee.getCompany())) {
                allowed.add(employee);
            }
        }
        return allowed;
    }

    static ObservableList<Company> permittedCompanies(User currentUser, List<Company> companies) {
        ObservableList<Company> allowed = FXCollections.observableArrayList();
        for (Company company : companies) {
            if (currentUser.getRole() == UserRole.ADMIN || currentUser instanceof Client
                    || (currentUser instanceof Employee employee && employee.getCompany() != null
                    && employee.getCompany().getId() == company.getId())
                    || (currentUser instanceof CompanyOwner owner && owner.getCompany() != null
                    && owner.getCompany().getId() == company.getId())) {
                allowed.add(company);
            }
        }
        return allowed;
    }

    record ScopedData(
            ObservableList<Company> companies,
            ObservableList<User> users,
            ObservableList<Pet> pets,
            ObservableList<Service> services,
            ObservableList<Reservation> reservations) {}

    static ScopedData scopeForRole(User currentUser, List<Company> companies, List<User> users,
                                   List<Pet> pets, List<Service> services, List<Reservation> reservations) {
        ObservableList<Company> visibleCompanies = FXCollections.observableArrayList();
        ObservableList<Pet> visiblePets = FXCollections.observableArrayList();
        ObservableList<Service> visibleServices = FXCollections.observableArrayList();
        ObservableList<Reservation> visibleReservations = FXCollections.observableArrayList();
        ObservableList<User> visibleUsers = FXCollections.observableArrayList();

        if (currentUser instanceof Client) {
            visibleCompanies.addAll(companies);
            visibleServices.addAll(services);
            for (Pet pet : pets) {
                if (pet.getOwner() != null && pet.getOwner().getId() == currentUser.getId()) {
                    visiblePets.add(pet);
                }
            }
            for (Reservation reservation : reservations) {
                if (reservation.getClient() != null && reservation.getClient().getId() == currentUser.getId()) {
                    visibleReservations.add(reservation);
                }
            }
        } else if (currentUser instanceof Employee employee) {
            for (Company company : companies) {
                if (employee.getCompany() != null && company.getId() == employee.getCompany().getId()) {
                    visibleCompanies.add(company);
                }
            }
            for (Service service : services) {
                for (Employee assigned : service.getEmployees()) {
                    if (assigned != null && assigned.getId() == currentUser.getId()) {
                        visibleServices.add(service);
                        break;
                    }
                }
            }
            for (Reservation reservation : reservations) {
                if (reservation.getEmployee() != null && reservation.getEmployee().getId() == currentUser.getId()) {
                    visibleReservations.add(reservation);
                }
            }
        } else if (currentUser instanceof CompanyOwner owner) {
            int companyId = owner.getCompany() == null ? -1 : owner.getCompany().getId();
            for (Company company : companies) {
                if (company.getId() == companyId) visibleCompanies.add(company);
            }
            for (User user : users) {
                if (user instanceof Employee employee && employee.getCompany() != null
                        && employee.getCompany().getId() == companyId) {
                    visibleUsers.add(employee);
                }
            }
            for (Service service : services) {
                if (service.getCompany() != null && service.getCompany().getId() == companyId) {
                    visibleServices.add(service);
                }
            }
            for (Reservation reservation : reservations) {
                if (reservation.getService() != null && reservation.getService().getCompany() != null
                        && reservation.getService().getCompany().getId() == companyId) {
                    visibleReservations.add(reservation);
                }
            }
        }
        return new ScopedData(visibleCompanies, visibleUsers, visiblePets, visibleServices, visibleReservations);
    }
}
