package mx.zonad.deportes.config;

import mx.zonad.deportes.repository.FirestoreRepository;
import mx.zonad.deportes.exception.BusinessException;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
@Profile("local & !prod & !test")
public class LocalSeed implements CommandLineRunner {
    private final FirestoreRepository repository;
    public LocalSeed(FirestoreRepository repository) { this.repository = repository; }

    @Override
    public void run(String... args) {
        seedCatalogos();
        seedTournament();
    }

    private void seed(String collection, String id, Map<String, Object> data) {
        try {
            repository.createAt(collection, id, data);
        } catch (BusinessException conflict) {
            if (!"CONFLICTO_VERSION".equals(conflict.getCode())
                    || repository.findById(collection + "/" + id).isEmpty()) throw conflict;
        }
    }

    private void seedCatalogos() {
        seed("deportes", "FUTBOL", Map.of(
                "codigo","FUTBOL","nombre","Fútbol","tipoEstadistica","GOLES",
                "tiposAnotacion", List.of("GOL","AUTOGOL","GOL_PENAL"),
                "permiteEmpate",true,"activo",true));
        seed("deportes", "BASQUETBOL", Map.of(
                "codigo","BASQUETBOL","nombre","Básquetbol","tipoEstadistica","PUNTOS",
                "tiposAnotacion", List.of("TIRO_LIBRE","DOBLE","TRIPLE"),
                "permiteEmpate",false,"activo",true));
        for (String codigo : List.of("HORMIGUITAS","PONY_MENOR","PONY_MAYOR","INFANTIL","JUVENIL","LIBRE","VETERANOS")) {
            seed("categorias", codigo, Map.of("codigo",codigo,"nombre",title(codigo),"activo",true));
        }
        for (String equipo : List.of("COYUCA_A","COYUCA_B","COYUCA_C","MOGOTES","EMBARCADERO","CAYACO")) {
            seed("equipos", equipo, Map.of(
                    "codigo",equipo,"nombre",title(equipo),"nombreCorto",title(equipo),"activo",true));
        }
        seed("sedes", "CAMPO_3_CIMIENTOS", Map.of(
                "nombre","Campo 3 Cimientos","cancha","Campo 3","municipio","Coyuca de Benítez",
                "estado","Guerrero","activo",true));
    }

    private void seedTournament() {
        Map<String,Object> torneo = Map.of(
                "codigo","CIM2026","nombre","Cimientos 2026","municipio","Coyuca de Benítez",
                "estadoGeografico","Guerrero","pais","México","zonaHoraria","America/Mexico_City",
                "estadoTorneo","CONFIGURACION","publicado",false,"activo",true);
        seed("torneos", "CIMIENTOS_2026", torneo);
        String base = "torneos/CIMIENTOS_2026/divisiones";
        seed(base, "FUT-HOR-MIX", Map.of(
                "codigo","FUT-HOR-MIX","deporteId","FUTBOL","categoriaId","HORMIGUITAS",
                "nombre","Fútbol Hormiguitas Mixto","rama","MIXTA","formatoCompetencia","TODOS_CONTRA_TODOS",
                "puntosVictoria",3,"puntosEmpate",1,"puntosDerrota",0,"activo",true));
        Map<String,Object> partido1 = Map.of("codigo","PAR-001","jornada",1,"fase","REGULAR",
                "fechaHoraInicio","2026-12-20T11:00:00-06:00","sedeId","CAMPO_3_CIMIENTOS",
                "equipoLocalInscripcionId","COYUCA_C","equipoVisitanteInscripcionId","MOGOTES",
                "estadoPartido","PROGRAMADO","resultadoConfirmado",false,"activo",true);
        Map<String,Object> partido2 = Map.of("codigo","PAR-002","jornada",2,"fase","REGULAR",
                "fechaHoraInicio","2026-12-22T08:00:00-06:00","sedeId","CAMPO_3_CIMIENTOS",
                "equipoLocalInscripcionId","EMBARCADERO","equipoVisitanteInscripcionId","COYUCA_C",
                "estadoPartido","PROGRAMADO","resultadoConfirmado",false,"activo",true);
        Map<String,Object> partido3 = Map.of("codigo","PAR-003","jornada",3,"fase","REGULAR",
                "fechaHoraInicio","2026-12-24T09:00:00-06:00","sedeId","CAMPO_3_CIMIENTOS",
                "equipoLocalInscripcionId","COYUCA_C","equipoVisitanteInscripcionId","CAYACO",
                "estadoPartido","PROGRAMADO","resultadoConfirmado",false,"activo",true);
        for (String team : List.of("COYUCA_A","COYUCA_B","COYUCA_C","MOGOTES","EMBARCADERO","CAYACO"))
            seed(base + "/FUT-HOR-MIX/inscripciones", team, Map.of("equipoId",team,"activo",true));
        String partidos = base + "/FUT-HOR-MIX/partidos";
        seed(partidos,"PAR-001",partido1);
        seed(partidos,"PAR-002",partido2);
        seed(partidos,"PAR-003",partido3);
    }

    private static String title(String value) {
        String lower = value.toLowerCase().replace('_',' ');
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }
}
