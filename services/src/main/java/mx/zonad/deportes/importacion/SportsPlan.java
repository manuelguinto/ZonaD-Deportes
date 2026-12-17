package mx.zonad.deportes.importacion;

import mx.zonad.deportes.common.ApiError;
import mx.zonad.deportes.estadistica.DeporteStrategy;
import mx.zonad.deportes.estadistica.DeporteStrategyFactory;
import mx.zonad.deportes.repository.FirestoreRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.Normalizer;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import static mx.zonad.deportes.importacion.SportsCsv.*;

/** Índices de una sola solicitud. Se vuelven a resolver dentro de cada transacción. */
final class SportsPlan {
    private static final String HOME="equipoLocalInscripcionId", AWAY="equipoVisitanteInscripcionId";
    private static final DateTimeFormatter WHEN=DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm");
    private static final Map<String,Object> AMBIGUOUS=Map.of();
    private final FirestoreRepository repo;
    private final DeporteStrategyFactory factory;
    private final String root, tournament;
    private final ZoneId zone;
    private final boolean scores, schedule, eventsFile, enroll;
    private final Map<String,Map<String,Object>> venues=new HashMap<>();
    private final Map<String,List<Map<String,Object>>> cache=new HashMap<>();
    private List<Map<String,Object>> load(String path){return cache.computeIfAbsent(path,repo::listAll);}
    private final Map<String,Map<String,Object>> divisions=new HashMap<>(), clubs=new HashMap<>(), players=new HashMap<>();
    private final Map<String,Division> loaded=new HashMap<>();
    private final Set<String> seen=new HashSet<>();
    final List<ApiError> warnings=new ArrayList<>();
    final List<ApiError> errors=new ArrayList<>();
    final Map<String,Map<String,Object>> changes=new LinkedHashMap<>();
    final Set<String> created=new HashSet<>();
    final Set<String> affected=new TreeSet<>();
    final List<Work> work=new ArrayList<>();
    int additions, corrections, newGames;
    record Work(Row row, String target, String version, String division, String game, int cost) {}

    SportsPlan(FirestoreRepository repo,DeporteStrategyFactory factory,String tournamentId,
               boolean scores,boolean enroll,List<Row> rows) {
        this(repo,factory,tournamentId,scores?"resultados":"anotadores",enroll,rows);
    }

    SportsPlan(FirestoreRepository repo,DeporteStrategyFactory factory,String tournamentId,
               String type,boolean enroll,List<Row> rows) {
        this.repo=repo;
        this.factory=factory;
        scores=type.equals("resultados");
        schedule=type.equals("programacion");
        eventsFile=type.equals("anotadores");
        this.enroll=enroll;
        root="torneos/"+tournamentId;
        var cup=repo.findById(root).filter(SportsPlan::active).orElseThrow(()->invalid("Torneo inexistente o inactivo."));
        tournament=norm(cup.get("nombre"));
        zone=ZoneId.of(cup.getOrDefault("zonaHoraria","America/Mexico_City").toString());
        for(var d:repo.listAll(root+"/divisiones")) if(active(d)){
            index(divisions,key(norm(d.get("deporteId")),norm(d.get("nombre"))),d);
        }
        if(schedule)for(var venue:repo.listAll("sedes")){
            if(active(venue))index(venues,norm(venue.get("nombre")),venue);
        }
        for(var team:repo.listAll("equipos")) if(active(team)) clubs.put(id(team),team);
        if(eventsFile) for(var p:repo.listAll("jugadores")) if(active(p)) players.put(id(p),p);
        for(var row:rows) {
            try {
                check(row.values().size()==(scores?9:schedule?10:12),"Número de columnas incorrecto.");
                check(tournament.equals(norm(row.get(0))),"El torneo de la fila no es el seleccionado.");
                String sport=norm(row.get(1));
                String divisionKey=key(sport,norm(row.get(2)));
                var d=divisions.get(divisionKey);
                check(d!=null && d!=AMBIGUOUS,"No hay una categoría única para ese deporte y rama.");
                check(sport.equals("futbol")||sport.equals("basquetbol"),"Deporte no compatible.");
                loaded.computeIfAbsent(divisionKey,k->new Division(d)).add(row);
            } catch (IllegalArgumentException | ArithmeticException e) {
                errors.add(new ApiError(row.line(),"registro","FILA_INVALIDA",e.getMessage()));
            }
        }
        if(eventsFile && errors.isEmpty()) loaded.values().forEach(Division::checkScores);
    }

    private final class Division {
        final String base;
        final Map<String,Object> division;
        final DeporteStrategy sport;
        final Map<String,Map<String,Object>> matches=new HashMap<>(), roster=new HashMap<>(), events=new HashMap<>();
        final Map<String,Map<String,Object>> registrations=new HashMap<>(), rounds=new HashMap<>();
        final Set<String> occupied=new HashSet<>(), eventIds=new HashSet<>();
        final Map<String,String> teamNames=new HashMap<>();
        final Map<String,List<Map<String,Object>>> byGame=new HashMap<>();
        final Map<String,Map<String,Object>> touched=new HashMap<>();
        final Map<String,Integer> lines=new HashMap<>();

        Division(Map<String,Object> division) {
            this.division=division;
            base=root+"/divisiones/"+id(division)+"/";
            sport=factory.get(division.get("deporteId").toString());
            for(var entry:load(base+"inscripciones")){
                var team=clubs.get(entry.get("equipoId"));
                if(active(entry)&&team!=null){
                    String name=norm(team.get("nombre"));
                    teamNames.put(id(entry),name);
                    index(registrations,name,entry);
                }
            }
            for(var game:load(base+"partidos")){
                occupied.add(id(game));
                if(game.get("fechaHoraInicio")==null)continue;
                String home=teamNames.get(game.get(HOME)),away=teamNames.get(game.get(AWAY));
                if(home==null||away==null)continue;
                String when=OffsetDateTime.parse(game.get("fechaHoraInicio").toString()).atZoneSameInstant(zone).format(WHEN);
                index(matches,key(home,away,when),game);
                if(game.get("jornada")!=null)index(rounds,key(home,away,game.get("jornada")),game);
            }
            if(eventsFile) for(var person:repo.listAll(base+"plantillas")) if(active(person))
                index(roster,key(person.get("inscripcionId"),person.get("dorsal")),person);
            if(!schedule)for(var event:repo.listAll(base+"anotaciones")){
                eventIds.add(id(event));
                if(!active(event))continue;
                byGame.computeIfAbsent(event.get("partidoId").toString(),k->new ArrayList<>()).add(event);
                index(events,key(event.get("partidoId"),event.get("inscripcionId"),event.get("jugadorId"),event.get("tipoAnotacion")),event);
            }
        }

        void add(Row row) {
            String home=norm(row.get(3)), away=norm(row.get(4));
            check(!home.equals(away),"Los equipos deben ser distintos.");
            String when=row.get(5)+" "+row.get(6);
            var local=registrations.get(home);
            var visitor=registrations.get(away);
            check(local!=null&&visitor!=null,"Revisa que ambos equipos estén inscritos en la categoría.");
            check(local!=AMBIGUOUS&&visitor!=AMBIGUOUS,"Hay equipos con el mismo nombre en la categoría.");
            OffsetDateTime date;
            try{
                var dt=LocalDateTime.parse(when,WHEN.withResolverStyle(java.time.format.ResolverStyle.STRICT));
                check(dt.getYear()>0&&zone.getRules().getValidOffsets(dt).size()==1,"Hora local ambigua o inexistente.");
                date=dt.atZone(zone).toOffsetDateTime();
            }catch(DateTimeException e){throw new IllegalArgumentException("Fecha u hora inválida. Usa AAAA-MM-DD y HH:mm.");}
            int round=schedule?row.number(8,"Jornada",1):0;
            String exact=key(home,away,when);
            var game=matches.get(exact);
            if(schedule&&game==null)game=rounds.get(key(home,away,round));
            check(game!=AMBIGUOUS,"Hay varios partidos con esos datos. Revisa los equipos, jornada y horario.");
            boolean fresh=game==null;
            int before=changes.size();
            if(fresh){
                game=new HashMap<>();
                String gameId="csv-"+hash(key(base,id(local),id(visitor),when));
                while(!occupied.add(gameId))gameId="csv-"+hash(gameId);
                game.put("id",gameId);
                game.put(HOME,id(local));game.put(AWAY,id(visitor));
                game.put("fechaHoraInicio",date.toString());
                game.put("fase","REGULAR");game.put("estadoPartido","PROGRAMADO");
                game.put("activo",true);game.put("resultadoConfirmado",false);
                if(local.get("grupoId")!=null&&local.get("grupoId").equals(visitor.get("grupoId")))
                    game.put("grupoId",local.get("grupoId"));
                matches.put(exact,game);
                if(!schedule)warnings.add(new ApiError(row.line(),"partido","PARTIDO_NUEVO",
                        row.get(3)+" vs. "+row.get(4)+" · "+when+". Partido nuevo sin sede ni jornada. Completa los datos en Programación."));
                newGames++;
            }
            check(!"CANCELADO".equals(game.get("estadoPartido")),"El partido está cancelado.");
            check(schedule||active(game),"El partido está inactivo. Actívalo en Programación.");
            String gamePath=base+"partidos/"+id(game);
            if(fresh){
                changes.put(gamePath,game);
                created.add(gamePath);
            }
            String path;
            Map<String,Object> previous;
            String warning="";
            if(schedule){
                path=gamePath;
                previous=fresh?null:game;
                check(seen.add(path)&&seen.add(key(base,home,away,round)),"Partido repetido en esta jornada.");
                var venue=venues.get(norm(row.get(7)));
                check(venue!=null&&venue!=AMBIGUOUS,"Sede no registrada o ambigua. Revisa el nombre de la sede.");
                String flag=norm(row.get(9));
                check(Set.of("true","false","si","no").contains(flag),"Activo debe ser Sí o No.");
                boolean enabled=flag.equals("true")||flag.equals("si");
                boolean moved=!OffsetDateTime.parse(game.get("fechaHoraInicio").toString()).toInstant().equals(date.toInstant());
                boolean venueChanged=!id(venue).equals(game.get("sedeId"));
                if(fresh||moved||venueChanged||!same(game,"jornada",round)||active(game)!=enabled){
                    if(!fresh)corrections++;
                    game=new HashMap<>(game);
                    if(moved&&game.get("fechaHoraFin")!=null){
                        var duration=Duration.between(OffsetDateTime.parse(game.get("fechaHoraInicio").toString()),
                                OffsetDateTime.parse(game.get("fechaHoraFin").toString()));
                        game.put("fechaHoraFin",date.plus(duration).toString());
                    }
                    game.put("fechaHoraInicio",date.toString());
                    game.put("sedeId",id(venue));game.put("jornada",round);game.put("activo",enabled);
                    changes.put(path,game);
                }
            }else if(scores){
                int a=row.number(7,"Marcador local",0),b=row.number(8,"Marcador visitante",0);
                check(a!=b||sport.admiteEmpate(division),
                        "El deporte o la categoría no permite empate.");
                path=base+"partidos/"+id(game);
                previous=fresh?null:game;
                check(seen.add(path),"El partido está repetido en el CSV.");
                warning=discrepancy(game,a,b);
                if(!warning.isEmpty()) warnings.add(new ApiError(row.line(),"marcador","REVISAR_ANOTADORES",
                        row.get(2)+" · "+row.get(3)+" vs. "+row.get(4)+" · "+row.get(5)+" "+row.get(6)+". "+warning));
                boolean pending=!warning.isEmpty() && Boolean.TRUE.equals(game.get("detalleAnotacionesCompleto"));
                if(pending||!Boolean.TRUE.equals(game.get("resultadoConfirmado"))||!same(game,"marcadorLocal",a)||!same(game,"marcadorVisitante",b)){
                    if(Boolean.TRUE.equals(game.get("resultadoConfirmado"))) corrections++;
                    game=new HashMap<>(game);
                    if(pending) game.put("detalleAnotacionesCompleto",false);
                    game.put("estadoPartido","FINALIZADO");
                    game.put("resultadoConfirmado",true);
                    game.put("marcadorLocal",a);
                    game.put("marcadorVisitante",b);
                    changes.put(path,game);
                }
            }else{
                String team=norm(row.get(7)),name=row.get(9),kind=row.get(10).toUpperCase(Locale.ROOT);
                check(team.equals(home)||team.equals(away),"El equipo del anotador no participa en el partido.");
                String entry=game.get(team.equals(home)?HOME:AWAY).toString();
                int number=row.number(8,"Dorsal",0),quantity=row.number(11,"Cantidad",1),value=sport.valor(kind);
                check(number<=999 && name.length()<=100 && !name.matches("(?s).*[\\p{Cntrl}].*"),"Revisa el dorsal y el nombre deportivo.");
                check(value>0,"Tipo de anotación incompatible con el deporte.");
                String slot=key(entry,number);
                var member=roster.get(slot);
                check(member!=AMBIGUOUS,"Hay más de un jugador con ese dorsal en el equipo.");
                if(member==null){
                    check(enroll,"Dorsal sin registro. Inscribe al jugador en la plantilla antes de importar.");
                    check(division.get("edadMinima")==null&&division.get("edadMaxima")==null,
                            "La categoría requiere validar la edad. Inscribe primero al jugador en Jugadores.");
                    String playerId="csv-"+hash(key(base,slot,norm(name)));
                    check(!players.containsKey(playerId),"Revisa la inscripción anterior del jugador.");
                    var player=Map.<String,Object>of("id",playerId,"nombre",name);
                    member=Map.of("id",playerId,"jugadorId",playerId,"inscripcionId",entry,"dorsal",number);
                    changes.put("jugadores/"+playerId,player);
                    changes.put(base+"plantillas/"+playerId,member);
                    created.add("jugadores/"+playerId);
                    created.add(base+"plantillas/"+playerId);
                    players.put(playerId,player);
                    roster.put(slot,member);
                    additions++;
                }
                String player=member.get("jugadorId").toString();
                check(players.containsKey(player)&&norm(players.get(player).get("nombre")).equals(norm(name)),
                        "El nombre no corresponde al dorsal registrado para el equipo.");
                String eventKey=key(id(game),entry,player,kind);
                previous=events.get(eventKey);
                check(previous!=AMBIGUOUS,"Hay varias anotaciones del mismo tipo para ese jugador. Revísalas antes de importar.");
                String eventId=previous==null?"csv-"+hash(eventKey):id(previous);
                if(previous==null)while(eventIds.contains(eventId))eventId="csv-"+hash(eventId);
                path=base+"anotaciones/"+eventId;
                check(seen.add(path),"Jugador y tipo repetidos en este partido. Agrupa la cantidad en una fila.");
                if(previous==null||!same(previous,"cantidad",quantity)){
                    var event=new HashMap<String,Object>();
                    if(previous!=null){event.putAll(previous);corrections++;}
                    event.putAll(Map.of("id",eventId,"partidoId",id(game),"jugadorId",player,"inscripcionId",entry,
                            "tipoAnotacion",kind,"cantidad",quantity,"valorUnitario",value,"totalPuntos",quantity*value));
                    changes.put(path,event);
                    if(previous==null)created.add(path);
                    var details=byGame.computeIfAbsent(id(game),k->new ArrayList<>());
                    if(previous!=null)details.remove(previous);
                    details.add(event);
                }
            }
            touched.put(id(game),game);
            lines.putIfAbsent(id(game),row.line());
            affected.add(id(division));
            String version=key(previous==null?"new":previous.get("version"),warning,id(local),id(visitor),
                    game.get("fechaHoraInicio"),game.get("sedeId"),game.get("version"));
            work.add(new Work(row,path,version,
                    id(division),id(game),changes.size()-before));
        }

        void checkScores(){
            touched.forEach((gameId,game)->{
                if(!Boolean.TRUE.equals(game.get("resultadoConfirmado")))return;
                String issue=discrepancy(game,((Number)game.get("marcadorLocal")).longValue(),
                        ((Number)game.get("marcadorVisitante")).longValue());
                if(!issue.isEmpty()) errors.add(new ApiError(lines.get(gameId),"marcador","DETALLE_INVALIDO",issue));
            });
        }

        private String discrepancy(Map<String,Object> game,long a,long b){
            long home=0,away=0;
            for(var e:byGame.getOrDefault(id(game),List.of())){
                long points=(long)sport.valor(e.get("tipoAnotacion").toString())*((Number)e.get("cantidad")).longValue();
                if(game.get(HOME).equals(e.get("inscripcionId"))!="AUTOGOL".equals(e.get("tipoAnotacion")))home+=points;
                else away+=points;
            }
            if(home>a||away>b||Boolean.TRUE.equals(game.get("detalleAnotacionesCompleto"))&&(home!=a||away!=b))
                return "Las anotaciones suman "+home+" a "+away+" y el marcador es "+a+" a "+b+".";
            return "";
        }
    }

    private static boolean active(Map<String,Object> item){return Boolean.TRUE.equals(item.getOrDefault("activo",true));}
    private static String id(Map<String,Object> item){return item.get("id").toString();}
    private static boolean same(Map<String,Object> item,String key,int value){
        return item.get(key) instanceof Number n&&n.longValue()==value;
    }
    private static void index(Map<String,Map<String,Object>> map,String key,Map<String,Object> row){
        map.merge(key,row,(a,b)->AMBIGUOUS);
    }
    private static String norm(Object value){
        return Normalizer.normalize(Objects.toString(value,""),Normalizer.Form.NFD)
                .replaceAll("\\p{M}","").strip().replaceAll("\\s+"," ").toLowerCase(Locale.ROOT);
    }
    static String key(Object... values){return Arrays.stream(values).map(String::valueOf).collect(java.util.stream.Collectors.joining("\u001f"));}
    static String hash(String value){
        try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));}
        catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }
}
