package mx.zonad.deportes.security;

import mx.zonad.deportes.repository.FirestoreRepository;
import mx.zonad.deportes.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccountServiceTest {
    @Test void temporalYRevocacion(){
        var env=new MockEnvironment();
        env.setActiveProfiles("staging");
        var repo=mock(FirestoreRepository.class);
        var service=new AccountService(repo,env);
        var row=new HashMap<String,Object>();
        String password=UUID.randomUUID().toString();
        row.put("id","demo");row.put("role","SUPER_ADMIN");row.put("name","Demo");
        row.put("active",true);row.put("version",1L);row.put("changeRequired",true);
        row.put("passwordHash",new Pbkdf2PasswordEncoder("",16,600000,
                Pbkdf2PasswordEncoder.SecretKeyFactoryAlgorithm.PBKDF2WithHmacSHA256).encode(password));
        when(repo.findById("usuarios/demo")).thenReturn(Optional.of(row));
        when(repo.update(eq("usuarios/demo"),anyMap())).thenAnswer(call->{row.putAll(call.getArgument(1));return row;});
        assertThrows(BusinessException.class,()->service.login("demo","incorrecta",null));
        assertEquals(Map.of("changeRequired",true),service.login("demo",password,null));
        String token=service.login("demo",password,UUID.randomUUID().toString()).get("token").toString();
        assertFalse(row.containsValue(token));
        assertEquals("SUPER_ADMIN",service.resolve(token).role());
        assertNull(service.resolve("demo~"+"A".repeat(43)));
        row.put("active",false);assertNull(service.resolve(token));
        row.put("active",true);service.logout("demo",token);assertNull(service.resolve(token));
        assertThrows(BusinessException.class,()->service.login("demo",password,null));
    }
    @Test void protegeCuenta(){
        var service=new AccountService(mock(FirestoreRepository.class),new MockEnvironment());
        assertThrows(BusinessException.class,()->service.save("demo","demo","Cuenta","SUPER_ADMIN","",false,true,""));
        assertThrows(BusinessException.class,()->service.save("demo","otro","Cuenta","SUPER_ADMIN","",true,false,"breve"));
        assertNull(service.resolve("token-invalido"));
    }
}
