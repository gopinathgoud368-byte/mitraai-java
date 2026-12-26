package mitra;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
@Service
class AiReplyService {
  private final RestClient http; private final String model;
  AiReplyService(@Value("${ollama.url}") String url,@Value("${ollama.model}") String model){
    var f=new SimpleClientHttpRequestFactory();f.setConnectTimeout(5000);f.setReadTimeout(180000);
    this.http=RestClient.builder().baseUrl(url).requestFactory(f).build();this.model=model;
  }
  String ask(List<Map<String,String>> messages,boolean asJson){
    var body=new HashMap<String,Object>(Map.of("model",model,"messages",messages,"stream",false,
      "options",Map.of("temperature",asJson?0:0.8,"repeat_penalty",1.15,"num_ctx",8192)));
    if(asJson)body.put("format","json");
    try{
      var r=http.post().uri("/api/chat").body(body).retrieve().body(JsonNode.class);
      String text=r.path("message").path("content").asText("").trim();
      if(!text.isEmpty())return text;
    }catch(Exception e){org.slf4j.LoggerFactory.getLogger(getClass()).warn("Ollama call failed",e);}
    throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"The AI model is unavailable. Check Ollama and retry.");
  }
}
