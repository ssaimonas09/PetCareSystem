package coursework.petcareapi.controllers;

import coursework.petcareapi.repositories.*;
import coursework.petcareapi.security.ApiAuth;
import coursework.petcareapi.util.PhotoStorage;
import coursework.petcaresystem.model.Client;
import coursework.petcaresystem.model.Pet;
import coursework.petcaresystem.enums.UserRole;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Path;
import java.util.List;

@RestController
@RequestMapping("/api/pets")
public class PetController {
    private final PetRepository pets;
    private final ClientRepository clients;
    private final ReservationRepository reservations;
    private final IdAllocator ids;
    private final ApiAuth auth;
    private final Path uploadDirectory;

    public PetController(PetRepository pets, ClientRepository clients, ReservationRepository reservations,
                         IdAllocator ids, ApiAuth auth,
                         @Value("${petcare.upload-dir:uploads}") String uploadDirectory) {
        this.pets = pets; this.clients = clients; this.reservations = reservations; this.ids = ids; this.auth = auth;
        this.uploadDirectory = Path.of(uploadDirectory).toAbsolutePath().normalize();
    }

    @GetMapping
    public List<PetResponse> list() {
        if (auth.admin()) return pets.findAll().stream().map(PetResponse::from).toList();
        if (auth.user().getRole() == UserRole.CLIENT)
            return pets.findByOwner_Id(auth.user().getId()).stream().map(PetResponse::from).toList();
        return reservationsForProvider().stream().map(r -> r.getPet()).distinct().map(PetResponse::from).toList();
    }

    @GetMapping("/{id}")
    public PetResponse get(@PathVariable int id) {
        Pet pet = find(id); checkRead(pet); return PetResponse.from(pet);
    }

    @PostMapping
    @Transactional
    public ResponseEntity<PetResponse> create(@RequestBody PetInput input) {
        input.validate();
        int ownerId = auth.admin() ? requireOwnerId(input.ownerId()) : auth.user().getId();
        auth.selfOrAdmin(ownerId);
        Client owner = clients.findById(ownerId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Client not found."));
        Pet pet = new Pet(ids.next("Pet"), input.name().trim(), input.species(), input.breed(), input.size(), input.description());
        pet.setOwner(owner);
        Pet saved = pets.saveAndFlush(pet);
        return ResponseEntity.created(URI.create("/api/pets/" + saved.getId())).body(PetResponse.from(saved));
    }

    @PutMapping("/{id}")
    @Transactional
    public PetResponse update(@PathVariable int id, @RequestBody PetInput input) {
        Pet pet = find(id); auth.selfOrAdmin(pet.getOwner().getId()); input.validate();
        pet.setName(input.name().trim()); pet.setSpecies(input.species()); pet.setBreed(input.breed());
        pet.setSize(input.size()); pet.setDescription(input.description());
        if (auth.admin() && input.ownerId() != null && input.ownerId().intValue() != pet.getOwner().getId()) {
            if (reservations.existsByPet_Id(id))
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Pet with reservation history cannot change owner.");
            pet.setOwner(clients.findById(input.ownerId()).orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.NOT_FOUND, "Client not found.")));
        }
        return PetResponse.from(pets.saveAndFlush(pet));
    }

    @PostMapping(value = "/{id}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    public PetResponse uploadPhoto(@PathVariable int id, @RequestPart("file") MultipartFile file) throws IOException {
        Pet pet = find(id);
        auth.selfOrAdmin(pet.getOwner().getId());
        byte[] bytes = PhotoStorage.readValidatedBytes(file);
        PhotoStorage.save(uploadDirectory, "pet-" + id, bytes);
        pet.setPhotoUrl("/api/pets/" + id + "/photo?v=" + System.currentTimeMillis());
        return PetResponse.from(pets.saveAndFlush(pet));
    }

    @GetMapping("/{id}/photo")
    public ResponseEntity<Resource> photo(@PathVariable int id) {
        Pet pet = find(id);
        checkRead(pet);
        if (pet.getPhotoUrl() == null || pet.getPhotoUrl().isBlank()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pet photo not uploaded.");
        }
        return PhotoStorage.serve(uploadDirectory, "pet-" + id);
    }

    @DeleteMapping("/{id}/photo")
    @Transactional
    public PetResponse deletePhoto(@PathVariable int id) throws IOException {
        Pet pet = find(id);
        auth.selfOrAdmin(pet.getOwner().getId());
        pet.setPhotoUrl(null);
        PhotoStorage.delete(uploadDirectory, "pet-" + id);
        return PetResponse.from(pets.saveAndFlush(pet));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable int id) throws IOException {
        Pet pet = find(id); auth.selfOrAdmin(pet.getOwner().getId());
        if (reservations.existsByPet_Id(id)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Pet has reservation history.");
        try { pets.delete(pet); pets.flush(); PhotoStorage.delete(uploadDirectory, "pet-" + id); }
        catch (DataIntegrityViolationException error) { throw new ResponseStatusException(HttpStatus.CONFLICT, "Pet has related records."); }
        return ResponseEntity.noContent().build();
    }

    private Pet find(int id) {
        return pets.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pet not found."));
    }

    private int requireOwnerId(Integer id) {
        if (id == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ownerId is required for admin.");
        return id;
    }

    private List<coursework.petcaresystem.model.Reservation> reservationsForProvider() {
        if (auth.user().getRole() == UserRole.EMPLOYEE)
            return reservations.findByEmployee_Id(auth.user().getId());
        return reservations.findByService_Company_Id(auth.managedCompanyId());
    }

    private void checkRead(Pet pet) {
        if (auth.admin() || auth.user().sameUser(pet.getOwner())) return;
        if (reservationsForProvider().stream().anyMatch(r -> r.getPet().getId() == pet.getId())) return;
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Pet belongs to another client.");
    }
}
