package mitra;
import java.util.*;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@SpringBootApplication @RestController
public class AuthApp {
  private final JdbcTemplate db; private final Tokens tokens;
  private final BCryptPasswordEncoder passwords=new BCryptPasswordEncoder();
  AuthApp(JdbcTemplate db,Tokens tokens){this.db=db;this.tokens=tokens;}
  public static void main(String[] a){SpringApplication.run(AuthApp.class,a);}
  record Credentials(String username,String password,boolean adult){
    String name(){
      if(username==null||!username.matches("\\w{3,30}")||password==null||password.length()<8||password.length()>70)
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Username: 3-30 letters or digits. Password: 8-70 characters.");
      return username.toLowerCase();
    }
  }
  @PostMapping("/api/register")
  ResponseEntity<?> register(@RequestBody Credentials c){
    String name=c.name();
    if(!c.adult())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"You must be 18 or older.");
    String id=UUID.randomUUID().toString(); long trial=System.currentTimeMillis()+3*86_400_000L;
    try{db.update("INSERT INTO auth.users VALUES (?::uuid,?,?,?)",id,name,passwords.encode(c.password()),trial);}
    catch(DuplicateKeyException e){throw new ResponseStatusException(HttpStatus.CONFLICT,"Username taken.");}
    return signedIn(id,trial);
  }
  @PostMapping("/api/login")
  ResponseEntity<?> login(@RequestBody Credentials c){
    var rows=db.queryForList("SELECT * FROM auth.users WHERE username=?",c.name());
    if(rows.isEmpty()||!passwords.matches(c.password(),(String)rows.get(0).get("password_hash")))
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Wrong username or password.");
    return signedIn(rows.get(0).get("id").toString(),(Long)rows.get(0).get("trial_ends"));
  }
  private ResponseEntity<?> signedIn(String id,long trial){
    var cookie=ResponseCookie.from("sid",tokens.issue(id,trial)).httpOnly(true).sameSite("Strict").path("/").build();
    return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE,cookie.toString()).body(Map.of("ok",true));
  }
}
