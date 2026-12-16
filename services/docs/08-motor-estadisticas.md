# Motor de estadísticas

Se aplica Strategy por deporte. El servicio recalcula una división completa, escribe posiciones
en lote y reconstruye rankings desde anotaciones. Ejecutar `POST .../estadisticas/recalcular`.
Los cálculos son idempotentes y tienen fecha/version de cálculo.
