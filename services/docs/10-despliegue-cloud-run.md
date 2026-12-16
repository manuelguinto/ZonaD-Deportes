# Cloud Run

Referencia para un despliegue futuro. El contexto de construcción es `services/` desde la raíz Git. La validación local se limita a la [construcción Docker](../README.md#docker).

1. Crear/reusar proyecto y habilitar APIs sin desplegar desde este entorno.
2. Configurar ADC y secretos externos.
3. Construir: `gcloud builds submit --tag REGION-docker.pkg.dev/PROJECT/REPO/zonad-deportes:1.0.0`
4. Desplegar: `gcloud run deploy zonad-deportes-services --image ... --set-env-vars SPRING_PROFILES_ACTIVE=prod`.
