package mitra;
import java.security.MessageDigest;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
/** Signed token: userId.trialEnds.expires.signature, so any service instance can verify it. */
@Component
class Tokens {
  record User(String id,long trialEnds){}
  private final SecretKeySpec key;
  Tokens(@Value("${token.secret}") String secret){key=new SecretKeySpec(secret.getBytes(),"HmacSHA256");}
  private String sign(String data){
    try{Mac m=Mac.getInstance("HmacSHA256");m.init(key);return HexFormat.of().formatHex(m.doFinal(data.getBytes()));}
    catch(Exception e){throw new IllegalStateException(e);}
  }
  String issue(String id,long trialEnds){String d=id+"."+trialEnds+"."+(System.currentTimeMillis()+86_400_000);return d+"."+sign(d);}
  User verify(String t){
    if(t!=null){
      int i=t.lastIndexOf('.');
      if(i>0&&MessageDigest.isEqual(sign(t.substring(0,i)).getBytes(),t.substring(i+1).getBytes())){
        String[] p=t.substring(0,i).split("\\.");
        if(Long.parseLong(p[2])>System.currentTimeMillis())return new User(p[0],Long.parseLong(p[1]));
      }
    }
    throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Please sign in.");
  }
}
