# Arquitectura

Monolito modular Spring Boot organizado por dominio: controllers, servicios, repositorios,
configuración, seguridad, excepciones y estrategias deportivas. Acceso a Firestore mediante
Firebase Admin SDK, sin JPA/Hibernate.

```mermaid
flowchart LR
  Public[React público] --> API[Spring REST /api/v1]
  Admin[React admin] --> API
  Excel[Excel VBA] --> API
  API --> Auth[Firebase Authentication]
  API --> Firestore[Firestore Emulator o Cloud]
  API --> Stats[Motor de estadísticas]
```
