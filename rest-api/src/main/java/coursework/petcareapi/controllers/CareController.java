package coursework.petcareapi.controllers;

import coursework.petcareapi.repositories.*;
import coursework.petcareapi.security.ApiAuth;
import coursework.petcareapi.util.PhotoStorage;
import coursework.petcaresystem.enums.ReservationStatus;
import coursework.petcaresystem.enums.IncidentStatus;
import coursework.petcaresystem.model.*;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.beans.factory.annotation.Value;

import java.net.URI;
import java.nio.file.Path;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/reservations/{reservationId}")
public class CareController {
    private final ReservationRepository reservations;
    private final CareLogRepository logs;
    private final CarePhotoRepository photos;
    private final IncidentRepository incidents;
    private final IdAllocator ids;
    private final ApiAuth auth;
    private final Path uploadDirectory;

    public CareController(ReservationRepository reservations, CareLogRepository logs, CarePhotoRepository photos,
                          IncidentRepository incidents, IdAllocator ids, ApiAuth auth,
                          @Value("${petcare.upload-dir:uploads}") String uploadDirectory) {
        this.reservations = reservations; this.logs = logs; this.photos = photos;
        this.incidents = incidents; this.ids = ids; this.auth = auth;
        this.uploadDirectory = Path.of(uploadDirectory).toAbsolutePath().normalize();
    }

    record CareInput(String actions, Double distanceKm, Boolean fed) {}
    record CareResponse(int id, int reservationId, int employeeId, LocalDateTime startedAt,
                        LocalDateTime endedAt, String actions, Double distanceKm, boolean fed,
                        List<String> photoUrls) {}
    record PhotoInput(String url) {}
    record IncidentInput(String text) {}
    record IncidentResponse(int id, int reservationId, int reporterId, String status, String text) {}

    @GetMapping("/care")
    public CareResponse get(@PathVariable int reservationId) {
        Reservation reservation = reservation(reservationId); checkRead(reservation);
        CareLog log = logs.findByReservation_Id(reservationId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Care log not started."));
        return response(log);
    }

    @DeleteMapping("/care")
    @Transactional
    public ResponseEntity<Void> deleteCare(@PathVariable int reservationId) throws IOException {
        auth.adminOnly();
        CareLog log = logs.findByReservation_Id(reservationId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        for (CarePhoto photo : photos.findByCareLog_Id(log.getId())) {
            photos.delete(photo);
            PhotoStorage.delete(uploadDirectory, Integer.toString(photo.getId()));
        }
        photos.flush(); logs.delete(log); logs.flush();
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/care/start")
    @Transactional
    public CareResponse start(@PathVariable int reservationId) {
        Reservation reservation = reservation(reservationId); checkEmployee(reservation);
        if (reservation.getStatus() != ReservationStatus.CONFIRMED)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Reservation must be confirmed first.");
        if (logs.findByReservation_Id(reservationId).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Care already started.");
        CareLog log = new CareLog(ids.next("CareLog"), reservation, reservation.getEmployee());
        log.setStartedAt(LocalDateTime.now());
        reservation.setStatus(ReservationStatus.IN_PROGRESS);
        reservations.saveAndFlush(reservation);
        return response(logs.saveAndFlush(log));
    }

    @PutMapping("/care")
    @Transactional
    public CareResponse update(@PathVariable int reservationId, @RequestBody CareInput input) {
        Reservation reservation = reservation(reservationId); checkEmployee(reservation);
        CareLog log = logs.findByReservation_Id(reservationId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!auth.admin() && reservation.getStatus() != ReservationStatus.IN_PROGRESS)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Care must be in progress.");
        if (input == null || input.actions() != null && input.actions().length() > 4000 ||
                input.distanceKm() != null && (!Double.isFinite(input.distanceKm()) || input.distanceKm() < 0 || input.distanceKm() > 100000))
            throw new IllegalArgumentException("Invalid care actions or distance.");
        log.setActions(input.actions()); log.setDistanceKm(input.distanceKm());
        if (input.fed() != null) log.setFed(input.fed());
        return response(logs.saveAndFlush(log));
    }

    @PostMapping("/care/finish")
    @Transactional
    public CareResponse finish(@PathVariable int reservationId) {
        Reservation reservation = reservation(reservationId); checkEmployee(reservation);
        if (reservation.getStatus() != ReservationStatus.IN_PROGRESS)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Care must be in progress.");
        CareLog log = logs.findByReservation_Id(reservationId).orElseGet(() -> {
            CareLog created = new CareLog(ids.next("CareLog"), reservation, reservation.getEmployee());
            created.setStartedAt(LocalDateTime.now());
            return created;
        });
        log.setEndedAt(LocalDateTime.now()); reservation.setStatus(ReservationStatus.COMPLETED);
        reservations.saveAndFlush(reservation);
        return response(logs.saveAndFlush(log));
    }

    @PostMapping("/care/photos")
    @Transactional
    public ResponseEntity<CareResponse> addPhoto(@PathVariable int reservationId, @RequestBody PhotoInput input) {
        Reservation reservation = reservation(reservationId); checkEmployee(reservation);
        CareLog log = logs.findByReservation_Id(reservationId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (input == null || input.url() == null || input.url().isBlank() || input.url().length() > 1000
                || !(input.url().startsWith("https://") || input.url().startsWith("http://")))
            throw new IllegalArgumentException("Photo URL must be an HTTP(S) link of at most 1000 characters.");
        CarePhoto saved = photos.saveAndFlush(new CarePhoto(ids.next("CarePhoto"), log, input.url()));
        return ResponseEntity.created(URI.create("/api/reservations/" + reservationId + "/care/photos/" + saved.getId()))
                .body(response(log));
    }

    @PostMapping(value = "/care/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    public ResponseEntity<CareResponse> uploadPhoto(@PathVariable int reservationId,
                                                      @RequestPart("file") MultipartFile file) throws IOException {
        Reservation reservation = reservation(reservationId); checkEmployee(reservation);
        CareLog log = logs.findByReservation_Id(reservationId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        byte[] bytes = PhotoStorage.readValidatedBytes(file);
        int id = ids.next("CarePhoto");
        PhotoStorage.save(uploadDirectory, Integer.toString(id), bytes);
        String url = "/api/reservations/" + reservationId + "/care/photos/" + id;
        CarePhoto saved = photos.saveAndFlush(new CarePhoto(id, log, url));
        return ResponseEntity.created(URI.create(saved.getUrl())).body(response(log));
    }

    @GetMapping("/care/photos/{photoId}")
    public ResponseEntity<Resource> photo(@PathVariable int reservationId, @PathVariable int photoId) {
        Reservation reservation = reservation(reservationId); checkRead(reservation);
        CarePhoto photo = photos.findById(photoId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (photo.getCareLog().getReservation().getId() != reservationId)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return PhotoStorage.serve(uploadDirectory, Integer.toString(photoId));
    }

    @PutMapping(value = "/care/photos/{photoId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    public CareResponse replacePhoto(@PathVariable int reservationId, @PathVariable int photoId,
                                     @RequestPart("file") MultipartFile file) throws IOException {
        auth.adminOnly();
        CarePhoto photo = photos.findById(photoId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (photo.getCareLog().getReservation().getId() != reservationId)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        byte[] bytes = PhotoStorage.readValidatedBytes(file);
        PhotoStorage.save(uploadDirectory, Integer.toString(photoId), bytes);
        photo.setUrl("/api/reservations/" + reservationId + "/care/photos/" + photoId);
        photos.saveAndFlush(photo);
        return response(photo.getCareLog());
    }

    @DeleteMapping("/care/photos/{photoId}")
    @Transactional
    public ResponseEntity<Void> deletePhoto(@PathVariable int reservationId, @PathVariable int photoId) throws IOException {
        auth.adminOnly();
        CarePhoto photo = photos.findById(photoId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (photo.getCareLog().getReservation().getId() != reservationId)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        photos.delete(photo); photos.flush();
        PhotoStorage.delete(uploadDirectory, Integer.toString(photoId));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/incidents")
    public List<IncidentResponse> incidents(@PathVariable int reservationId) {
        Reservation reservation = reservation(reservationId); checkRead(reservation);
        return incidents.findByReservation_Id(reservationId).stream().map(this::incidentResponse).toList();
    }

    @PostMapping("/incidents")
    @Transactional
    public ResponseEntity<IncidentResponse> incident(@PathVariable int reservationId, @RequestBody IncidentInput input) {
        Reservation reservation = reservation(reservationId); checkEmployee(reservation);
        if (input == null || input.text() == null || input.text().isBlank() || input.text().length() > 4000)
            throw new IllegalArgumentException("Incident text must contain 1–4000 characters.");
        Incident saved = incidents.saveAndFlush(new Incident(ids.next("Incident"), input.text().trim(),
                reservation, reservation.getEmployee()));
        return ResponseEntity.created(URI.create("/api/reservations/" + reservationId + "/incidents/" + saved.getId()))
                .body(incidentResponse(saved));
    }

    record IncidentUpdate(String text, IncidentStatus status) {}

    @PutMapping("/incidents/{incidentId}")
    @Transactional
    public IncidentResponse editIncident(@PathVariable int reservationId, @PathVariable int incidentId,
                                         @RequestBody IncidentUpdate input) {
        auth.adminOnly();
        Incident incident = incident(reservationId, incidentId);
        if (input == null || input.text() == null || input.text().isBlank() || input.text().length() > 4000
                || input.status() == null)
            throw new IllegalArgumentException("Incident text and status are required.");
        incident.setIncidentMessage(input.text().trim()); incident.setIncidentStatus(input.status());
        return incidentResponse(incidents.saveAndFlush(incident));
    }

    @DeleteMapping("/incidents/{incidentId}")
    @Transactional
    public ResponseEntity<Void> deleteIncident(@PathVariable int reservationId, @PathVariable int incidentId) {
        auth.adminOnly();
        Incident incident = incident(reservationId, incidentId);
        incidents.delete(incident); incidents.flush();
        return ResponseEntity.noContent().build();
    }

    private IncidentResponse incidentResponse(Incident incident) {
        return new IncidentResponse(incident.getId(), incident.getReservation().getId(), incident.getReporter().getId(),
                incident.getIncidentStatus().name(), incident.getIncidentMessage());
    }
    private Incident incident(int reservationId, int incidentId) {
        Incident incident = incidents.findById(incidentId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (incident.getReservation().getId() != reservationId) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return incident;
    }
    private CareResponse response(CareLog log) {
        return new CareResponse(log.getId(), log.getReservation().getId(), log.getEmployee().getId(),
                log.getStartedAt(), log.getEndedAt(), log.getActions(), log.getDistanceKm(), log.isFed(),
                photos.findByCareLog_Id(log.getId()).stream().map(CarePhoto::getUrl).toList());
    }
    private Reservation reservation(int id) {
        return reservations.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
    private void checkEmployee(Reservation reservation) {
        if (auth.admin() || reservation.getEmployee().sameUser(auth.user())) return;
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the assigned employee can update care.");
    }
    private void checkRead(Reservation reservation) {
        if (auth.admin() || reservation.getClient().sameUser(auth.user()) ||
                reservation.getEmployee().sameUser(auth.user()) ||
                auth.belongsToCompany(reservation.getService().getCompany().getId())) return;
        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
}
