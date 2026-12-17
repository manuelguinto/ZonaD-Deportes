package mx.zonad.deportes.importacion;

import mx.zonad.deportes.estadistica.*;
import mx.zonad.deportes.exception.BusinessException;
import mx.zonad.deportes.repository.FirestoreRepository;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.util.*;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SportsCsvTest {
    private final FirestoreRepository repo=mock(FirestoreRepository.class);
    private final DeporteStrategyFactory factory=new DeporteStrategyFactory(List.of(new FutbolStrategy(),new BasquetbolStrategy()));
    private static final String BASE="torneos/t/divisiones/d/";
    private static final String HEADER="torneo,deporte,categoria,local,visitante,fecha,hora,";
    private static final String MATCH="Copa,Fútbol,Libre,Norte,Sur,2026-12-20,10:00,";
    private static final String EVENTS=HEADER+"equipo,dorsal,jugador,tipoAnotacion,cantidad\r\n";

    private static List<SportsCsv.Row> parse(String input,boolean scores){
        return SportsCsv.read(new ByteArrayInputStream(input.getBytes(UTF_8)),scores);
    }
    private SportsPlan plan(String text,boolean scores,boolean enroll){
        return new SportsPlan(repo,factory,"t",scores,enroll,parse(text,scores));
    }
    private void fixture(){
        when(repo.findById("torneos/t")).thenReturn(Optional.of(Map.of("nombre","Copa","zonaHoraria","America/Mexico_City")));
        when(repo.listAll("torneos/t/divisiones")).thenReturn(List.of(Map.of("id","d","nombre","Libre","deporteId","FUTBOL")));
        when(repo.listAll("equipos")).thenReturn(List.of(Map.of("id","n","nombre","Norte"),Map.of("id","s","nombre","Sur")));
        when(repo.listAll(BASE+"inscripciones")).thenReturn(List.of(Map.of("id","a","equipoId","n"),Map.of("id","b","equipoId","s")));
        when(repo.listAll(BASE+"partidos")).thenReturn(List.of(Map.of("id","g","fechaHoraInicio","2026-12-20T16:00:00Z",
                "equipoLocalInscripcionId","a","equipoVisitanteInscripcionId","b","version",1)));
    }

    @Test void utf8ConComillasYLineaOriginal(){
        var rows=parse("\uFEFF"+EVENTS+"\r\n"+MATCH+"Norte,0,\"Peña, \"\"Alex\"\"\",GOL,1",false);
        assertEquals(3,rows.getFirst().line());
        assertEquals("Peña, \"Alex\"",rows.getFirst().get(9));
        assertThrows(BusinessException.class,()->parse(EVENTS+MATCH+"Norte,1,\"sin cerrar",false));
        assertThrows(BusinessException.class,()->parse(EVENTS,true));
    }

    @Test void marcadorCeroYFiltroDeDuplicadosSinLecturasPorFila(){
        fixture();
        var batch=plan(HEADER+"marcadorLocal,marcadorVisitante\n"+MATCH+"0,0\n"+MATCH+"1,0\n"+MATCH+"-1,2",true,false);
        assertEquals(2,batch.errors.size());
        assertEquals(0,batch.changes.get(BASE+"partidos/g").get("marcadorLocal"));
        verify(repo,times(1)).listAll(BASE+"partidos");
        verify(repo,times(1)).listAll(BASE+"inscripciones");
        verify(repo,never()).listAll("jugadores");
    }

    @Test void altaExplicitaSinEludirEdad(){
        fixture();
        String text=EVENTS+MATCH+"Norte,7,Prueba,GOL,2";
        assertEquals(1,plan(text,false,false).errors.size());
        var result=plan(text,false,true);
        assertEquals(3,result.changes.size());
        assertEquals(1,result.additions);
        when(repo.listAll("torneos/t/divisiones")).thenReturn(List.of(Map.of("id","d","nombre","Libre","deporteId","FUTBOL","edadMaxima",12)));
        assertEquals(1,plan(text,false,true).errors.size());
    }

    @Test void rechazaDorsalAmbiguoYTipoAjenoAlDeporte(){
        fixture();
        when(repo.listAll(BASE+"plantillas")).thenReturn(List.of(Map.of("inscripcionId","a","dorsal",7,"jugadorId","p"),
                Map.of("inscripcionId","a","dorsal",7,"jugadorId","q")));
        var result=plan(EVENTS+MATCH+"Norte,7,Prueba,GOL,1\n"+MATCH+"Norte,9,Otro,TRIPLE,1",false,true);
        assertEquals(2,result.errors.size());
        assertTrue(result.changes.isEmpty());
    }

    private SportsPlan schedule(String body){
        var input=HEADER+"sede,jornada,activo\n"+body;
        var rows=SportsCsv.read(new ByteArrayInputStream(input.getBytes(UTF_8)),"programacion");
        return new SportsPlan(repo,factory,"t","programacion",false,rows);
    }
    @Test void programaCorrigeYConservaElResultado(){
        fixture();
        when(repo.listAll("sedes")).thenReturn(List.of(Map.of("id","campo","nombre","Estadio")));
        var current=Map.<String,Object>of("id","g","fechaHoraInicio","2026-12-20T16:00:00Z",
          "equipoLocalInscripcionId","a","equipoVisitanteInscripcionId","b","jornada",1,"version",1,
          "resultadoConfirmado",true,"marcadorLocal",2,"marcadorVisitante",0,"estadoPartido","FINALIZADO");
        when(repo.listAll(BASE+"partidos")).thenReturn(List.of(current));
        var moved=schedule(MATCH.replace("10:00","12:00")+"Estadio,1,true");
        assertTrue(moved.errors.isEmpty());
        assertEquals(1,moved.corrections);
        var game=moved.changes.get(BASE+"partidos/g");
        assertEquals(2,game.get("marcadorLocal"));
        assertEquals("2026-12-20T12:00-06:00",game.get("fechaHoraInicio"));
        when(repo.listAll(BASE+"partidos")).thenReturn(List.of(game));
        assertTrue(schedule(MATCH.replace("10:00","12:00")+"Estadio,1,true").changes.isEmpty());
        assertEquals(1,schedule(MATCH+"Estadio,2,true").newGames);
        assertFalse(schedule(MATCH+"Estadio,1,false").errors.size()>0);
        assertEquals(1,schedule(MATCH+"Otra,1,true").errors.size());
        assertEquals(1,schedule(MATCH.replace("10:00","25:61")+"Estadio,1,true").errors.size());
    }

    @Test void altaDesdeAmbasHojasPermiteCompartirHorarioYSede(){
        fixture();
        when(repo.listAll(BASE+"partidos")).thenReturn(List.of());
        when(repo.listAll("sedes")).thenReturn(List.of(Map.of("id","campo","nombre","Estadio")));
        var scores=plan(HEADER+"marcadorLocal,marcadorVisitante\n"+MATCH+"0,0",true,false);
        assertTrue(scores.errors.isEmpty());
        assertEquals(1,scores.newGames);
        assertTrue(scores.created.containsAll(scores.changes.keySet()));
        var events=plan(EVENTS+MATCH+"Norte,7,Ana,GOL,1\n"+MATCH+"Norte,8,Isa,GOL,1",false,true);
        assertTrue(events.errors.isEmpty());
        assertEquals(1,events.newGames);
        assertTrue(events.created.containsAll(scores.created));
        var clash=schedule(MATCH+"Estadio,1,true\n"+MATCH.replace("Norte,Sur","Sur,Norte")+"Estadio,2,true");
        assertTrue(clash.errors.isEmpty());
        assertEquals(2,clash.newGames);
        when(repo.listAll(BASE+"partidos")).thenReturn(List.of(Map.of("id","prior","fechaHoraInicio","2026-12-20T16:00:00Z",
                "equipoLocalInscripcionId","b","equipoVisitanteInscripcionId","a","jornada",2)));
        assertTrue(schedule(MATCH+"Estadio,1,true").errors.isEmpty());
    }

    @Test void bloquesMantienenElPartidoCompleto(){
        var records=new ArrayList<SportsPlan.Work>();
        for(int i=0;i<400;i++)records.add(new SportsPlan.Work(null,""+i,"new","d",i<397?"a":"b",1));
        var blocks=SportsCsvController.blocks(records);
        assertEquals(2,blocks.size());
        assertEquals(397,blocks.getFirst().size());
        assertEquals(3,blocks.getLast().size());
    }
}
