package mx.zonad.deportes.security;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/cuentas")
public class AccountController {
    private final AccountService accounts;
    public AccountController(AccountService accounts){this.accounts=accounts;}

    @PostMapping("/login")
    public Map<String,Object> login(@RequestBody Map<String,String> data){
        return accounts.login(data.get("user"),data.get("password"),data.get("replacement"));
    }
    @PostMapping("/logout")
    public Map<String,Object> logout(Authentication auth,@RequestHeader("Authorization") String header){
        accounts.logout(auth.getName(),header.substring(7));
        return Map.of("ok",true);
    }
    @PostMapping("/users")
    public Map<String,Object> users(){return accounts.directory();}

    @PostMapping("/save")
    public Map<String,Object> save(Authentication actor,@RequestBody Map<String,Object> data){
        accounts.save(actor.getName(),string(data,"user"),string(data,"name"),string(data,"role"),string(data,"tournament"),
                data.get("active") instanceof Boolean b?b:null,Boolean.TRUE.equals(data.get("edit")),string(data,"password"));
        return accounts.directory();
    }
    private static String string(Map<String,Object> data,String field){
        return data.get(field) instanceof String s?s:null;
    }
}
