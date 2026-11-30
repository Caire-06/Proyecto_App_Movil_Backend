package com.utp.sautex.controladores;
import com.utp.sautex.modelos.servicios.Seguridad;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;
import java.time.Instant;
@RestController
@RequestMapping("/api/documentos")
public class DocumentoController {
 private final Seguridad seguridad;
 @Value("${apisperu.token}") private String token;
 @Value("${apisperu.habilitado}") private boolean habilitado;
 private final Map<Integer,Instant> ultimo=new HashMap<>();
 private final Map<Integer,Integer> cuotas=new HashMap<>(); private long dia=-1;
 public DocumentoController(Seguridad seguridad){this.seguridad=seguridad;}
 private synchronized void limitar(Integer id){
  long hoy=Instant.now().getEpochSecond()/86400; if(dia!=hoy){dia=hoy;cuotas.clear();ultimo.clear();}
  Instant ahora=Instant.now(); if(ultimo.getOrDefault(id,Instant.EPOCH).plusSeconds(3).isAfter(ahora)||cuotas.getOrDefault(id,0)>=20||cuotas.values().stream().mapToInt(Integer::intValue).sum()>=100) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"Límite de consultas alcanzado. Inténtalo más tarde.");
  ultimo.put(id,ahora);cuotas.merge(id,1,Integer::sum);
 }
 @GetMapping("/{tipo}/{numero}") public Map<String,String> consultar(@RequestHeader(value="Authorization",required=false) String auth,@PathVariable String tipo,@PathVariable String numero){
  var u=seguridad.conRol(auth,"cliente");
  if(!(tipo.equals("dni")&&numero.matches("[0-9]{8}")||tipo.equals("ruc")&&numero.matches("[0-9]{11}"))) throw new IllegalArgumentException("Documento inválido");
  if(!habilitado||token.isBlank()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Consulta no disponible. Ingresa los datos manualmente.");
  limitar(u.getIdUsuario());
  try {
   var factory=new SimpleClientHttpRequestFactory(); factory.setConnectTimeout(5000);factory.setReadTimeout(10000);
   Map data=RestClient.builder().requestFactory(factory).baseUrl("https://dniruc.apisperu.com/api/v1").build().get().uri(x->x.path("/{tipo}/{numero}").queryParam("token","{token}").build(tipo,numero,token)).retrieve().body(Map.class);
   if(data==null||!numero.equals(String.valueOf(data.get(tipo)))) throw new IllegalArgumentException();
   Map<String,String> res=new HashMap<>(); for(String k:tipo.equals("dni")?List.of("dni","nombres","apellidoPaterno","apellidoMaterno"):List.of("ruc","razonSocial","direccion","estado","condicion")){Object v=data.get(k);res.put(k,v==null?"":v.toString());} return res;
  } catch(Exception e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"No se pudo consultar el documento. Verifica el número o completa los datos manualmente.");}
 }
}
