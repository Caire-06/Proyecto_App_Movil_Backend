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
  enviarHtml(destino,asunto,texto,null,archivo,pdf);
 }
 public void enviarCodigo(String destino,String codigo){
  String texto="Tu código es "+codigo+". Vence en 5 minutos. Si no lo solicitaste, ignora este correo.";
  String html=plantilla("Recupera tu acceso","Usa este código para verificar tu correo.","<div style=\"background:#edf4ff;border-radius:12px;padding:24px;text-align:center;font-size:32px;font-weight:bold;letter-spacing:8px;color:#1e65c0\">"+codigo+"</div><p>El código vence en 5 minutos y solo puede utilizarse una vez.</p><p>Si no solicitaste el cambio, ignora este mensaje.</p>");
  enviarHtml(destino,"Tu código de verificación | SAUTEX",texto,html,null,null);
 }
 public String plantilla(String titulo,String intro,String contenido){return "<html><body style=\"background:#eef2f8;font-family:Arial,sans-serif;color:#26354b\"><table role=\"presentation\" width=\"100%\"><tr><td align=\"center\"><table role=\"presentation\" width=\"100%\" style=\"max-width:560px;background:#fff;border-radius:16px;overflow:hidden\"><tr><td style=\"background:#07183d;color:#fff;padding:28px;text-align:center;font-size:24px;font-weight:bold\">S A U T E X<br><span style=\"font-size:12px;color:#83c6ec\">E.I.R.L.</span></td></tr><tr><td style=\"padding:30px;line-height:1.6\"><h1 style=\"font-size:24px;color:#0d1b3e\">"+titulo+"</h1><p>"+intro+"</p>"+contenido+"</td></tr><tr><td style=\"background:#f5f7fb;padding:20px;text-align:center;font-size:12px;color:#64748b\">SAUTEX · Mensaje automático</td></tr></table></td></tr></table></body></html>";}
 public void enviarHtml(String destino,String asunto,String texto,String html,String archivo,byte[] pdf){
  if(!disponible()) throw new IllegalStateException("Correo no configurado");
  Map<String,Object> body=new HashMap<>();
  body.put("sender",Map.of("email",email,"name",name)); body.put("to",List.of(Map.of("email",destino)));
  body.put("subject",asunto); body.put("textContent",texto); if(html!=null)body.put("htmlContent",html);
  if(pdf!=null) body.put("attachment",List.of(Map.of("name",archivo,"content",Base64.getEncoder().encodeToString(pdf))));
  SimpleClientHttpRequestFactory factory=new SimpleClientHttpRequestFactory(); factory.setConnectTimeout(5000); factory.setReadTimeout(12000);
  RestClient.builder().requestFactory(factory).build().post().uri("https://api.brevo.com/v3/smtp/email").header("api-key",key).contentType(MediaType.APPLICATION_JSON).body(body).retrieve().toBodilessEntity();
 }
}
