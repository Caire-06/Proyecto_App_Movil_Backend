package com.utp.sautex.modelos.servicios;
import com.utp.sautex.modelos.repositorios.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.*;
@Service
public class RecuperacionService {
 private record Codigo(Integer id,String hash,Instant vence,int intentos){}
 private record Permiso(Integer id,String ticket,Instant vence){}
 private final Map<String,Permiso> permisos=new HashMap<>();
 private final Map<String,Codigo> codigos=new HashMap<>();
 private final Map<String,Instant> solicitudes=new HashMap<>();
 private final SecureRandom random=new SecureRandom();
 private final UsuarioRepository usuarios; private final ClaveService claves; private final SesionService sesiones; private final BrevoService brevo;
 private long ventana=0; private int total=0;
 public RecuperacionService(UsuarioRepository u,ClaveService c,SesionService s,BrevoService b){usuarios=u;claves=c;sesiones=s;brevo=b;}
 private String correo(String c){if(c==null||c.length()>250||!c.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) throw new IllegalArgumentException("Correo inválido");return c.trim().toLowerCase(Locale.ROOT);}
 public synchronized void solicitar(String entrada){
  String email=correo(entrada); Instant ahora=Instant.now();
  codigos.entrySet().removeIf(e->!e.getValue().vence().isAfter(ahora)); solicitudes.entrySet().removeIf(e->e.getValue().plusSeconds(300).isBefore(ahora));
  if(ahora.getEpochSecond()/3600!=ventana){ventana=ahora.getEpochSecond()/3600;total=0;}
  if(total>=60||solicitudes.getOrDefault(email,Instant.EPOCH).plusSeconds(60).isAfter(ahora)) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"Espera antes de solicitar otro código.");
  if(!brevo.disponible()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Recuperación temporalmente no disponible.");
  total++;solicitudes.put(email,ahora);codigos.remove(email);permisos.remove(email);permisos.entrySet().removeIf(e->!e.getValue().vence().isAfter(ahora));
  var u=usuarios.findByCorreoIgnoreCase(email).filter(x->"Activo".equalsIgnoreCase(x.getEstado())).orElse(null);
  if(u==null)return;
  String codigo=String.format(Locale.ROOT,"%06d",random.nextInt(1000000));
  try{brevo.enviarCodigo(email,codigo);codigos.put(email,new Codigo(u.getIdUsuario(),claves.encriptar(codigo),Instant.now().plusSeconds(300),0));}catch(Exception e){/* respuesta uniforme para no revelar cuentas */}
 }
 public synchronized String verificar(String entrada,String codigo){
  String email=correo(entrada); Codigo c=codigos.get(email);
  if(c==null||!c.vence().isAfter(Instant.now())||c.intentos()>=5) throw new IllegalArgumentException("Código inválido o vencido");
  codigos.put(email,new Codigo(c.id(),c.hash(),c.vence(),c.intentos()+1));
  if(codigo==null||!codigo.matches("[0-9]{6}")||!claves.verificar(codigo,c.hash())) throw new IllegalArgumentException("Código inválido o vencido");
  byte[] bytes=new byte[32];random.nextBytes(bytes);String ticket=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  codigos.remove(email);permisos.put(email,new Permiso(c.id(),ticket,Instant.now().plusSeconds(300)));return ticket;
 }
 public synchronized void cambiar(String entrada,String codigo,String ticket,String clave){
  String email=correo(entrada); if(clave==null||clave.length()<8||clave.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72) throw new IllegalArgumentException("Usa una contraseña de al menos 8 caracteres y máximo 72 bytes");
  if(ticket==null && codigo!=null) ticket=verificar(email,codigo);
  Permiso p=permisos.get(email);if(p==null||ticket==null||!p.vence().isAfter(Instant.now())||!java.security.MessageDigest.isEqual(p.ticket().getBytes(java.nio.charset.StandardCharsets.UTF_8),ticket.getBytes(java.nio.charset.StandardCharsets.UTF_8))) throw new IllegalArgumentException("Verificación inválida o vencida. Solicita otro código.");
  var u=usuarios.findById(p.id()).filter(x->email.equalsIgnoreCase(x.getCorreo())&&"Activo".equalsIgnoreCase(x.getEstado())).orElseThrow(()->new IllegalArgumentException("Verificación inválida o vencida"));
  u.setClave(claves.encriptar(clave));usuarios.save(u);permisos.remove(email);codigos.remove(email);sesiones.revocarUsuario(p.id());
 }
}
