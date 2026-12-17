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

    @Test void bloquesMantienenElPartidoCompleto(){
        var records=new ArrayList<SportsPlan.Work>();
        for(int i=0;i<400;i++)records.add(new SportsPlan.Work(null,""+i,"new","d",i<397?"a":"b",1));
        var blocks=SportsCsvController.blocks(records);
        assertEquals(2,blocks.size());
        assertEquals(397,blocks.getFirst().size());
        assertEquals(3,blocks.getLast().size());
    }
}
