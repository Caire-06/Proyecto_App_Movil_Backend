package com.utp.sautex.modelos.servicios;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import java.util.*;
@Service
public class BrevoService {
 @Value("${brevo.api-key}") private String key;
 @Value("${brevo.sender-email}") private String email;
 @Value("${brevo.sender-name}") private String name;
 @Value("${brevo.habilitado}") private boolean enabled;
 public boolean disponible(){return enabled && !key.isBlank() && !email.isBlank();}
 public void enviar(String destino,String asunto,String texto,String archivo,byte[] pdf){
  if(!disponible()) throw new IllegalStateException("Correo no configurado");
  Map<String,Object> body=new HashMap<>();
  body.put("sender",Map.of("email",email,"name",name)); body.put("to",List.of(Map.of("email",destino)));
  body.put("subject",asunto); body.put("textContent",texto);
  if(pdf!=null) body.put("attachment",List.of(Map.of("name",archivo,"content",Base64.getEncoder().encodeToString(pdf))));
  SimpleClientHttpRequestFactory factory=new SimpleClientHttpRequestFactory(); factory.setConnectTimeout(5000); factory.setReadTimeout(12000);
  RestClient.builder().requestFactory(factory).build().post().uri("https://api.brevo.com/v3/smtp/email").header("api-key",key).contentType(MediaType.APPLICATION_JSON).body(body).retrieve().toBodilessEntity();
 }
}
