package com.utp.sautex.controladores;
import com.utp.sautex.modelos.servicios.RecuperacionService;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController @RequestMapping("/api/auth/recuperacion")
public class RecuperacionController {
 private final RecuperacionService servicio;
 public RecuperacionController(RecuperacionService s){servicio=s;}
 public record Solicitud(String correo){} public record Cambio(String correo,String codigo,String ticket,String clave){} public record Verificacion(String correo,String codigo){}
 @PostMapping("/solicitar") public Map<String,String> solicitar(@RequestBody Solicitud s){servicio.solicitar(s.correo());return Map.of("mensaje","Si el correo está registrado, recibirás un código.");}
 @PostMapping("/verificar") public Map<String,String> verificar(@RequestBody Verificacion v){return Map.of("ticket",servicio.verificar(v.correo(),v.codigo()));}
 @PostMapping("/cambiar") public Map<String,String> cambiar(@RequestBody Cambio c){servicio.cambiar(c.correo(),c.codigo(),c.ticket(),c.clave());return Map.of("mensaje","Contraseña actualizada");}
}
