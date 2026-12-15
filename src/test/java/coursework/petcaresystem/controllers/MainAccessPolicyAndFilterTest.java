package coursework.petcaresystem.controllers;

import coursework.petcaresystem.enums.PetSize;
import coursework.petcaresystem.enums.PetSpecies;
import coursework.petcaresystem.model.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MainAccessPolicyAndFilterTest {

    @Test
    void companyOwnerCanOnlyManageOwnCompanyAndEmployees() {
        Company alfa = new Company(1, "Alfa", "Vilnius", "G1", "Desc", true);
        Company beta = new Company(2, "Beta", "Kaunas", "G2", "Desc", true);
        CompanyOwner owner = new CompanyOwner(10, "owner", "hash", "A", "B", "a@b.lt", "1", false);
        owner.assignCompany(alfa);
        Employee empAlfa = new Employee(11, "e1", "hash", "E", "1", "e1@b.lt", "2", "", true, false);
        empAlfa.setCompany(alfa);
        Employee empBeta = new Employee(12, "e2", "hash", "E", "2", "e2@b.lt", "3", "", true, false);
        empBeta.setCompany(beta);

        assertTrue(MainAccessPolicy.canManageCompany(owner, alfa));
        assertFalse(MainAccessPolicy.canManageCompany(owner, beta));
        assertTrue(MainAccessPolicy.canManageUser(owner, empAlfa));
        assertFalse(MainAccessPolicy.canManageUser(owner, empBeta));
    }

    @Test
    void tableFilterMatchesCaseInsensitively() {
        Company alfa = new Company(1, "Vilniaus priežiūra", "Vilnius", "Gedimino 1", "Šunys", true);
        Company beta = new Company(2, "Kauno letenėlė", "Kaunas", "Laisvės 45", "Katės", true);
        Pet dog = new Pet(1, "Rikis", PetSpecies.DOG, "Labradoras", PetSize.LARGE, "Linksmas");

        assertEquals(1, MainTableFilter.filterCompanies(List.of(alfa, beta), "kaunas").size());
        assertEquals(1, MainTableFilter.filterPets(List.of(dog), "labrador").size());
        assertEquals(0, MainTableFilter.filterPets(List.of(dog), "katė").size());
    }
}
