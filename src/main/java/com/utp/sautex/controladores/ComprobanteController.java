package com.utp.sautex.controladores;
import com.utp.sautex.modelos.servicios.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import java.time.Instant;
@RestController @RequestMapping("/api/comprobantes")
public class ComprobanteController {
 private final PedidoService pedidos;private final Seguridad seguridad;private final ComprobanteService comprobantes;
 private final Map<Integer,Instant> envios=new HashMap<>(); private long dia=-1;private int total=0;
 public ComprobanteController(PedidoService p,Seguridad s,ComprobanteService c){pedidos=p;seguridad=s;comprobantes=c;}
 private PedidoService.PedidoResponse pedido(String auth,Integer id){var u=seguridad.conRol(auth,"cliente","admin");return pedidos.obtener(id,u,!"admin".equalsIgnoreCase(u.getRol().getNombre()));}
 @GetMapping("/{id}") public Map<String,String> pdf(@RequestHeader(value="Authorization",required=false) String auth,@PathVariable Integer id){var p=pedido(auth,id);return Map.of("nombre",comprobantes.nombre(p),"base64",Base64.getEncoder().encodeToString(comprobantes.pdf(p)));}
 private synchronized void limitar(Integer id){Instant ahora=Instant.now();long hoy=ahora.getEpochSecond()/86400;if(hoy!=dia){dia=hoy;total=0;envios.clear();}if(total>=100||envios.getOrDefault(id,Instant.EPOCH).plusSeconds(60).isAfter(ahora))throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"Espera antes de volver a enviar el comprobante");total++;envios.put(id,ahora);}
 @PostMapping("/{id}/correo") public Map<String,String> correo(@RequestHeader(value="Authorization",required=false) String auth,@PathVariable Integer id){var p=pedido(auth,id);limitar(id);try{comprobantes.enviar(p);pedidos.estadoCorreo(id,"ACEPTADO");return Map.of("mensaje","Comprobante aceptado para envío");}catch(Exception e){try{pedidos.estadoCorreo(id,"ERROR");}catch(Exception ignorado){}throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"No se pudo enviar el comprobante. Puedes volver a intentarlo desde Mis compras.");}}
}
