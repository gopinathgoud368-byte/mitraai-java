package mitra;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.List;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
@Service
class Characters {
  record Profile(String id,String name,int age,String gender,String role,String style,String greeting){}
  final List<Profile> all;
  Characters(ObjectMapper json)throws IOException{all=json.readValue(new ClassPathResource("characters.json").getInputStream(),new TypeReference<>(){});}
}
