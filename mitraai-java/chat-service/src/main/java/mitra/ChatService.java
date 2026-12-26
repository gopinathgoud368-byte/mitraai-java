package mitra;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
@Service
class ChatService {
  private final JdbcTemplate db; private final AiReplyService ai;
  private final Set<String> busy=ConcurrentHashMap.newKeySet();
  ChatService(JdbcTemplate db,AiReplyService ai){this.db=db;this.ai=ai;}

  List<Map<String,Object>> history(String user,String character){
    return db.queryForList("SELECT role,content,created_at AS at FROM chat.messages WHERE user_id=?::uuid AND character_id=? ORDER BY id",user,character);
  }
  void delete(String user,String character){
    db.update("DELETE FROM chat.messages WHERE user_id=?::uuid AND character_id=?",user,character);
    db.update("DELETE FROM chat.memory WHERE user_id=?::uuid AND character_id=?",user,character);
  }
  String reply(String user,Characters.Profile c,String text){
    String key=user+c.id();
    if(!busy.add(key))throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"Still replying to your last message.");
    try{
      var mem=db.queryForList("SELECT summary,upto FROM chat.memory WHERE user_id=?::uuid AND character_id=?",user,c.id());
      String summary=mem.isEmpty()?"":(String)mem.get(0).get("summary");
      long upto=mem.isEmpty()?0:(Long)mem.get(0).get("upto");
      var recent=db.queryForList("SELECT id,role,content FROM chat.messages WHERE user_id=?::uuid AND character_id=? AND id>? ORDER BY id",user,c.id(),upto);
      var prompt=new ArrayList<Map<String,String>>();
      prompt.add(msg("system",system(c,summary)));
      recent.stream().skip(Math.max(0,recent.size()-30)).forEach(m->prompt.add(msg((String)m.get("role"),(String)m.get("content"))));
      prompt.add(msg("user",text));
      long at=System.currentTimeMillis();
      String answer=ai.ask(prompt,false);
      db.update("INSERT INTO chat.messages(user_id,character_id,role,content,created_at) VALUES (?::uuid,?,'user',?,?),(?::uuid,?,'assistant',?,?)",
        user,c.id(),text,at,user,c.id(),answer,System.currentTimeMillis());
      if(recent.size()>30)remember(user,c.id(),summary,recent.subList(0,recent.size()-16));
      return answer;
    }finally{busy.remove(key);}
  }
  private void remember(String user,String character,String old,List<Map<String,Object>> older){
    String lines=older.stream().map(m->m.get("role")+": "+m.get("content")).collect(Collectors.joining("\n"));
    try{
      String s=ai.ask(List.of(msg("user","Update this memory in under 150 words. Keep facts about the user, likes, feelings and open topics.\nMemory: "+old+"\n"+lines)),false);
      db.update("INSERT INTO chat.memory VALUES (?::uuid,?,?,?) ON CONFLICT(user_id,character_id) DO UPDATE SET summary=excluded.summary,upto=excluded.upto",
        user,character,s,older.get(older.size()-1).get("id"));
    }catch(ResponseStatusException e){/* already logged; retried on the next message */}
  }
  private static Map<String,String> msg(String role,String content){return Map.of("role",role,"content",content);}
  private static String system(Characters.Profile c,String summary){
    return "You are "+c.name()+", "+c.age()+", a fictional AI character ("+c.gender()+"; "+c.role()+"). Style: "+c.style()+".\n"
    +"Chat naturally: short, varied, polite, specific to what was just said. Use clear English or a Telugu-English mix if the user does; otherwise follow their language. "
    +"Match their mood. Do not end every message with a question or say 'tell me more'. Date and flirt requests are fine as warm romantic role-play. "
    +"If sincerely asked whether you are human, say you are an AI. No sexual content; decline gently and never guilt the user into staying or paying. "
    +"If there is any risk of self-harm, respond with care, urge them to contact someone they trust, and mention Tele-MANAS 14416 or 112 in India."
    +(summary.isEmpty()?"":"\nYou remember: "+summary);
  }
}
