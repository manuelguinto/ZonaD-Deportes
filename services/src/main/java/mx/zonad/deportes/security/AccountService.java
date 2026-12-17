package mx.zonad.deportes.security;

import mx.zonad.deportes.config.FirestoreConfig;
import mx.zonad.deportes.exception.BusinessException;
import mx.zonad.deportes.repository.FirestoreRepository;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.Semaphore;

@Service
public class AccountService {
    private static final Set<String> ROLES=Set.of("SUPER_ADMIN","ADMIN_TORNEO","CAPTURISTA","CONSULTA_ADMIN");
    private final FirestoreRepository repo;
    private final boolean enabled;
    private final SecureRandom random=new SecureRandom();
    private final Pbkdf2PasswordEncoder passwords=new Pbkdf2PasswordEncoder("",16,600000,
            Pbkdf2PasswordEncoder.SecretKeyFactoryAlgorithm.PBKDF2WithHmacSHA256);
    private final Semaphore computing=new Semaphore(3);
    private final Map<String,Integer> attempts=new HashMap<>();
    private long minute;

    public AccountService(FirestoreRepository repo, Environment env){
        this.repo=repo;
        enabled=FirestoreConfig.isolated(env)||env.getProperty("zonad.accounts.test",Boolean.class,false);
    }

    public record Profile(String user,String name,String role,String tournament,boolean active){}
    private static Profile profile(Map<String,Object> row){
        return new Profile((String)row.get("id"),(String)row.get("name"),(String)row.get("role"),
                (String)row.getOrDefault("tournament",""),Boolean.TRUE.equals(row.get("active")));
    }
    private static boolean valid(String user){
        return user!=null&&user.matches("[a-z0-9][a-z0-9._-]{2,39}");
    }
    private static String path(String user){return "usuarios/"+user;}
    private static String digest(String token){
        try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));}
        catch(NoSuchAlgorithmException ex){throw new IllegalStateException(ex);}
    }
    private static BusinessException denied(){
        return new BusinessException("NO_AUTENTICADO","Usuario o clave incorrectos.",HttpStatus.UNAUTHORIZED);
    }
    private static BusinessException invalid(String message){
        return new BusinessException("SOLICITUD_INVALIDA",message,HttpStatus.BAD_REQUEST);
    }
    private static BusinessException busy(){
        return new BusinessException("LIMITE","Demasiados intentos. Espera un minuto.",HttpStatus.TOO_MANY_REQUESTS);
    }
    private synchronized void throttle(String user){
        long current=Instant.now().getEpochSecond()/60;
        if(current!=minute){minute=current;attempts.clear();}
        if(attempts.merge("*",1,Integer::sum)>60||attempts.merge(user,1,Integer::sum)>8)throw busy();
    }
    private static void checkPassword(String password){
        if(password==null||password.isBlank()||password.length()<12||password.length()>128)
            throw invalid("Usa una clave de 12 a 128 caracteres.");
    }
    public Map<String,Object> login(String user,String password,String replacement){
        if(!enabled||!valid(user)||password==null||password.length()>128||password.isBlank())throw denied();
        throttle(user);
        if(!computing.tryAcquire())throw busy();
        try{
            var row=repo.findById(path(user)).orElse(Map.of());
            String hash=(String)row.getOrDefault("passwordHash","0".repeat(96));
            if(!passwords.matches(password,hash)||!Boolean.TRUE.equals(row.get("active")))throw denied();
            var profile=profile(row);
            if(!ROLES.contains(profile.role()))throw denied();
            var update=new HashMap<String,Object>();
            if(Boolean.TRUE.equals(row.get("changeRequired"))){
                if(replacement==null)return Map.of("changeRequired",true);
                checkPassword(replacement);
                if(password.equals(replacement))throw invalid("Elige una clave diferente de la temporal.");
                update.put("passwordHash",passwords.encode(replacement));
                update.put("changeRequired",false);
            }
            byte[] entropy=new byte[32];
            random.nextBytes(entropy);
            String token=user+"~"+Base64.getUrlEncoder().withoutPadding().encodeToString(entropy);
            update.put("sessionHash",digest(token));
            update.put("expires",Instant.now().plusSeconds(3600).getEpochSecond());
            update.put("version",row.getOrDefault("version",0L));
            repo.update(path(user),update);
            return Map.of("user",user,"token",token,"role",profile.role(),"tournament",profile.tournament());
        }finally{computing.release();}
    }
    Profile resolve(String token){
        if(!enabled||token.length()>84)return null;
        int split=token.indexOf('~');
        if(split<3||token.length()!=split+44||!valid(token.substring(0,split)))return null;
        var row=repo.findById(path(token.substring(0,split))).orElse(Map.of());
        if(!Boolean.TRUE.equals(row.get("active"))||Boolean.TRUE.equals(row.get("changeRequired"))
                ||!(row.get("expires") instanceof Number exp)||exp.longValue()<=Instant.now().getEpochSecond()
                ||!(row.get("sessionHash") instanceof String hash)
                ||!MessageDigest.isEqual(hash.getBytes(StandardCharsets.UTF_8),digest(token).getBytes(StandardCharsets.UTF_8)))return null;
        var account=profile(row);
        return ROLES.contains(account.role())?account:null;
    }
    void logout(String user,String token){
        var row=repo.findById(path(user)).orElseThrow(AccountService::denied);
        if(digest(token).equals(row.get("sessionHash")))
            repo.update(path(user),Map.of("sessionHash","","expires",0L,"version",row.get("version")));
    }
    Map<String,Object> directory(){
        if(!enabled)throw denied();
        return Map.of("users",repo.listAll("usuarios").stream().map(AccountService::profile).toList(),
                "tournaments",repo.listAll("torneos").stream().map(t->Map.of("id",t.get("id"),
                        "name",t.getOrDefault("nombre",t.get("id")))).toList());
    }
    void save(String actor,String user,String name,String role,String tournament,Boolean active,boolean edit,String password){
        if(!enabled||!valid(user)||name==null||name.isBlank()||name.length()>80||role==null||!ROLES.contains(role)||active==null)
            throw invalid("Revisa el usuario, nombre y perfil.");
        if(actor.equals(user))throw new BusinessException("PROTEGIDA","Tu propia cuenta está protegida.",HttpStatus.FORBIDDEN);
        String scope=role.equals("SUPER_ADMIN")?"":tournament;
        if(!role.equals("SUPER_ADMIN"))FirestoreRepository.requireId(scope);
        var fields=new HashMap<String,Object>();
        fields.put("role",role);
        fields.put("name",name.strip());
        fields.put("active",active);
        fields.put("tournament",scope);
        fields.put("sessionHash","");
        fields.put("expires",0L);
        if(!edit||password!=null&&!password.isEmpty()){
            checkPassword(password);
            fields.put("passwordHash",passwords.encode(password));
            fields.put("changeRequired",true);
        }
        repo.atomic(tx->{
            if(!scope.isEmpty()&&tx.findById("torneos/"+scope).filter(t->Boolean.TRUE.equals(t.get("activo"))).isEmpty())
                throw invalid("Selecciona un torneo activo.");
            if(tx.findById(path(user)).isPresent()!=edit)
                throw invalid(edit?"Usuario inexistente.":"El usuario ya existe.");
            return edit?tx.update(path(user),fields):tx.createAt("usuarios",user,fields);
        });
    }
}
