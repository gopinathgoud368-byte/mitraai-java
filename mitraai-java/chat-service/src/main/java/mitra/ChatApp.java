package mitra;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import java.util.stream.*;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@SpringBootApplication @RestController
public class ChatApp {
  private final Characters characters; private final ChatService chat; private final AiReplyService ai; private final Tokens tokens; private final ObjectMapper json;
  ChatApp(Characters characters,ChatService chat,AiReplyService ai,Tokens tokens,ObjectMapper json){
    this.characters=characters;this.chat=chat;this.ai=ai;this.tokens=tokens;this.json=json;
  }
  public static void main(String[] a){SpringApplication.run(ChatApp.class,a);}

  @GetMapping("/api/characters") List<Characters.Profile> list(){return characters.all;}

  @PostMapping("/api/search")
  Map<String,Object> search(@RequestBody Map<String,String> body)throws Exception{
    String q=body.getOrDefault("q","");
    if(q.isBlank()||q.length()>300)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Describe who you want.");
    String list=characters.all.stream().map(c->c.id()+": "+c.gender()+", "+c.age()+", "+c.role()+", "+c.style()).collect(Collectors.joining("\n"));
    String out=ai.ask(List.of(Map.of("role","user","content","Characters:\n"+list+"\nRequest: "+q+"\nReturn JSON {\"ids\":[...]} with up to 8 best ids.")),true);
    var ids=StreamSupport.stream(json.readTree(out).path("ids").spliterator(),false).map(n->n.asText())
      .filter(id->characters.all.stream().anyMatch(c->c.id().equals(id))).distinct().toList();
    return Map.of("ids",ids);
  }
  @GetMapping("/api/chat/{id}")
  Object history(@PathVariable("id") String id,@CookieValue(name="sid",required=false) String sid){
    return chat.history(tokens.verify(sid).id(),find(id).id());
  }
  @PostMapping("/api/chat/{id}")
  Map<String,String> send(@PathVariable("id") String id,@CookieValue(name="sid",required=false) String sid,@RequestBody Map<String,String> body){
    var user=tokens.verify(sid);
    if(user.trialEnds()<System.currentTimeMillis())throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED,"Your 3-day free trial has ended. Payments are not set up yet.");
    String text=body.getOrDefault("text","").trim();
    if(text.isEmpty()||text.length()>2000)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Type a message.");
    return Map.of("reply",chat.reply(user.id(),find(id),text));
  }
  @DeleteMapping("/api/chat/{id}")
  Map<String,Boolean> delete(@PathVariable("id") String id,@CookieValue(name="sid",required=false) String sid){
    chat.delete(tokens.verify(sid).id(),find(id).id());return Map.of("ok",true);
  }
  private Characters.Profile find(String id){
    return characters.all.stream().filter(c->c.id().equals(id)).findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Not found."));
  }
}
