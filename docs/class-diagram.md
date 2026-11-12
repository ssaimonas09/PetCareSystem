# PetCareSystem klasių diagrama (LAB1 ir LAB2)

Šioje diagramoje pavaizduoti dabartinės desktop programos JPA modeliai. `User` ir `Message` paveldėjimas duomenų bazėje saugomas po vieną bendrą lentelę kiekvienai hierarchijai. `Company` ir `User` tarpusavio ryšiai, rezervacijos dalyviai ir paslaugai priskirti darbuotojai saugomi JPA ryšiais.

```mermaid
classDiagram
    class User {
        <<abstract>>
        int id
        String username
        String passwordHash
        String firstName
        String lastName
        String email
        String phone
        UserRole role
        boolean blocked
    }
    class Administrator
    class Client
    class Employee {
        String description
        boolean active
    }
    class CompanyOwner
    class Company {
        int id
        String name
        String city
        String address
        boolean active
    }
    class Address {
        int id
        String streetAddressLine1
        String city
        String country
    }
    class Pet {
        int id
        String name
        PetSpecies species
        PetSize size
    }
    class Service {
        int id
        String name
        double price
        int durationMinutes
        boolean active
    }
    class Reservation {
        int id
        String date
        String time
        ReservationStatus status
    }
    class Message {
        int id
        String messageTitle
        String messageBody
        LocalDateTime dateCreated
        LocalDateTime readAt
        boolean edited
    }
    class Review {
        int rating
    }
    class Incident {
        int id
        IncidentStatus incidentStatus
        String incidentMessage
    }

    User <|-- Administrator
    User <|-- Client
    User <|-- Employee
    User <|-- CompanyOwner
    Message <|-- Review
    Client "1" <-- "0..*" Pet : owner
    Client "1" <-- "0..*" Reservation : client
    Pet "1" <-- "0..*" Reservation : pet
    Employee "1" <-- "0..*" Reservation : assigned
    Employee "0..*" -- "0..*" Service : assigned
    Employee "0..*" --> "0..1" Company : works for
    CompanyOwner "0..1" --> "0..1" Company : manages
    Company "1" <-- "0..*" Service : provides
    Company "1" <-- "0..*" Address : located at
    Service "1" <-- "0..*" Reservation : booked
    Reservation "1" <-- "0..*" Message : conversation
    Reservation "1" <-- "0..*" Incident : reports
    User "1" <-- "0..*" Message : sender
    Employee "1" <-- "0..*" Incident : reporter
```

`ReservationRules` tikrina rezervacijos datos, dalyvių ir būsenų taisykles. `GenericHibernate` teikia duomenų bazės CRUD operacijas visiems JPA modeliams. ENUM tipai nėra atskiros CRUD esybės.
