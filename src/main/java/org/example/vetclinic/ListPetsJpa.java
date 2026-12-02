package org.example.vetclinic;

import jakarta.persistence.EntityManager;

import java.util.List;

/**
 * Listar alla djur i databasen med JPA/Hibernate
 */
public class ListPetsJpa {
    static void main() {
        try (EntityManager em = Database.createEntityManager()) {
            List<Pet> pets = em.createQuery("SELECT p FROM Pet p", Pet.class).getResultList();
            // %-6s = vänsterjusterat i 6 tecken, %n = radbrytning
            System.out.printf("%-6s | %-8s | %-6s | %s%n", "pet_id", "owner_id", "name", "species");
            for (Pet pet : pets) {
                System.out.printf("%-6d | %-8d | %-6s | %s%n",
                        pet.getId(), pet.getOwnerId(), pet.getName(), pet.getSpecies());
            }
        } finally {
            Database.close();
        }
    }
}
