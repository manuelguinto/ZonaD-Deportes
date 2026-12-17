package mx.zonad.deportes.importacion;

import jakarta.servlet.http.HttpServletRequest;
import mx.zonad.deportes.common.*;
import mx.zonad.deportes.estadistica.*;
import mx.zonad.deportes.exception.BusinessException;
import mx.zonad.deportes.repository.FirestoreRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.*;
import static mx.zonad.deportes.importacion.SportsCsv.*;
import static mx.zonad.deportes.importacion.SportsPlan.*;

@RestController
@RequestMapping("/api/v1/admin/torneos/{torneoId}/carga-csv")
public class SportsCsvController {
    private static final int LIMIT=398; // Una escritura de control del torneo y otra para el comprobante.
    private final FirestoreRepository repo;
    private final DeporteStrategyFactory factory;
    private final EstadisticaService stats;

    public SportsCsvController(FirestoreRepository repo,DeporteStrategyFactory factory,EstadisticaService stats){
        this.repo=repo;
        this.factory=factory;
        this.stats=stats;
    }

    public record Report(int filas,int cambios,int correcciones,int altas,int partidosNuevos,int categorias,int bloques,
                         List<ApiError> errores,List<ApiError> advertencias,String revision,boolean aplicado,List<List<String>> muestra) {}

    @PostMapping(value="/{tipo}", consumes="text/csv")
    public ApiResponse<Report> upload(@PathVariable String torneoId,@PathVariable String tipo,
              @RequestParam(defaultValue="false") boolean altas,
              @RequestHeader(value="X-Revision-CSV",defaultValue="") String revision,
              Authentication auth,HttpServletRequest request) throws IOException {
        FirestoreRepository.requireId(torneoId);
        if(!Set.of("resultados","anotadores","programacion").contains(tipo))throw invalid("Elige Resultados, Anotadores o Programación.");
        if(altas && auth.getAuthorities().stream().noneMatch(a->a.getAuthority().equals("ROLE_SUPER_ADMIN") ||
                a.getAuthority().equals("ROLE_ADMIN_TORNEO") && torneoId.equals(auth.getDetails())))
            throw new BusinessException("ACCESO_DENEGADO","Se requiere permiso de administración del torneo.",HttpStatus.FORBIDDEN);
        boolean events=tipo.equals("anotadores");
        List<Row> rows=read(request.getInputStream(),tipo);
        boolean apply=!revision.isBlank();
        String root="torneos/"+torneoId;
        String who=auth.getName();
        // Para el calendario completo (386 resultados) basta una sola lectura transaccional al confirmar.
        boolean single=apply && rows.size()*(events?(altas?4:2):1)<=LIMIT;
        var plan=single ? repo.atomic(tx->{
            var current=new SportsPlan(tx,factory,torneoId,tipo,altas,rows);
            if(current.errors.isEmpty()){
                if(!revision.equals(signature(current,torneoId,tipo,altas,who)))throw stale();
                if(!current.changes.isEmpty())save(tx,root,current,revision,tipo,who,1,1);
            }
            return current;
        }) : new SportsPlan(repo,factory,torneoId,tipo,altas,rows);
        String fingerprint=signature(plan,torneoId,tipo,altas,who);
        List<List<Work>> blocks=plan.errors.isEmpty()?blocks(plan.work):List.of();
        boolean saved=false;
        int changed=(int)plan.work.stream().filter(w->w.cost()>0).count();
        if(apply&&plan.errors.isEmpty()){
            if(!revision.equals(fingerprint)) throw stale();
            int offset=0;
            if(!single) for(var block:blocks){
                int number=++offset;
                repo.atomic(tx->{
                    var current=new SportsPlan(tx,factory,torneoId,tipo,altas,block.stream().map(Work::row).toList());
                    if(!current.errors.isEmpty()||current.changes.size()>LIMIT||current.work.size()!=block.size()) throw stale();
                    for(int i=0;i<block.size();i++){
                        var old=block.get(i);
                        var now=current.work.get(i);
                        if(!old.target().equals(now.target())||!old.version().equals(now.version()))throw stale();
                    }
                    save(tx,root,current,fingerprint,tipo,who,number,blocks.size());
                    return null;
                });
            }
            // Reintentar un archivo también permite reconstruir vistas tras una interrupción.
            for(String division:plan.affected)stats.recalcular(torneoId,division);
            saved=true;
        }
        var report=new Report(rows.size(),changed,plan.corrections,plan.additions,plan.newGames,plan.affected.size(),
                blocks.size(),plan.errors,plan.warnings,plan.errors.isEmpty()?fingerprint:"",saved,
                rows.stream().limit(5).map(Row::values).toList());
        return ApiResponse.ok(saved?"Importación finalizada":"Revisión del CSV",report,(String)request.getAttribute("traceId"));
    }

    private static String signature(SportsPlan plan,String tournament,String type,boolean enroll,String who){
        var input=new StringBuilder(key(tournament,type,enroll,who,plan.additions,plan.corrections));
        for(var w:plan.work){
            input.append(key(w.row().line(),w.target(),w.version(),w.cost()));
            for(var cell:w.row().values())input.append(cell.length()).append(':').append(cell);
        }
        return hash(input.toString());
    }

    private static void save(FirestoreRepository tx,String root,SportsPlan plan,String fingerprint,
                             String type,String who,int number,int count){
        tx.guardTournament(root);
        tx.saveSportsImport(root,plan.changes,plan.created);
        tx.createAt(root+"/importaciones","csv-"+fingerprint+"-"+number,Map.of(
                "tipoImportacion",type,"estado","COMPLETADA","usuarioId",who,"bloque",number,
                "bloques",count,"totalRegistros",plan.work.size(),"hashContenido",fingerprint));
    }

    private static BusinessException stale(){
        return new BusinessException("CSV_CAMBIO","Los registros cambiaron. Vuelve a validar el archivo.",HttpStatus.CONFLICT);
    }

    // Una corrección del detalle completo de un partido debe entrar en la misma transacción.
    static List<List<Work>> blocks(List<Work> work){
        var games=new LinkedHashMap<String,List<Work>>();
        for(var w:work)if(w.cost()>0)games.computeIfAbsent(key(w.division(),w.game()),k->new ArrayList<>()).add(w);
        List<List<Work>> blocks=new ArrayList<>();
        int cost=0;
        for(var game:games.values()){
            int size=game.stream().mapToInt(Work::cost).sum();
            if(size>LIMIT)throw invalid("Un partido supera el límite por bloque. Separa las altas de jugadores.");
            if(blocks.isEmpty()||cost+size>LIMIT){blocks.add(new ArrayList<>());cost=0;}
            blocks.getLast().addAll(game);
            cost+=size;
        }
        return blocks;
    }
}
