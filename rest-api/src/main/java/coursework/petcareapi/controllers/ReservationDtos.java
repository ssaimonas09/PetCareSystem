package coursework.petcareapi.controllers;

import coursework.petcaresystem.enums.ReservationStatus;
import coursework.petcaresystem.model.CompanyOwner;
import coursework.petcaresystem.model.Reservation;

record ReservationInput(String date, String time, Integer clientId, Integer petId,
                        Integer serviceId, Integer employeeId) {}

record ReservationResponse(int id, String date, String time, int clientId, int petId,
                           int serviceId, int employeeId, ReservationStatus status,
                           String statusReason,
                           String petName, String petPhotoUrl, String serviceName, String employeeName,
                           String clientName, Integer companyOwnerId, String companyOwnerName) {
    static ReservationResponse from(Reservation reservation, CompanyOwner owner) {
        String cName = (reservation.getClient().getFirstName() + " " + reservation.getClient().getLastName()).trim();
        String eName = (reservation.getEmployee().getFirstName() + " " + reservation.getEmployee().getLastName()).trim();
        Integer ownerId = owner == null ? null : owner.getId();
        String ownerName = owner == null ? null : (owner.getFirstName() + " " + owner.getLastName()).trim();
        return new ReservationResponse(reservation.getId(), reservation.getDate(), reservation.getTime(),
                reservation.getClient().getId(), reservation.getPet().getId(),
                reservation.getService().getId(), reservation.getEmployee().getId(), reservation.getStatus(),
                reservation.getStatusReason(),
                reservation.getPet().getName(), reservation.getPet().getPhotoUrl(),
                reservation.getService().getName(), eName, cName, ownerId, ownerName);
    }
}
