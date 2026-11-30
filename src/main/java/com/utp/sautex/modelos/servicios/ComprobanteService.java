package com.utp.sautex.modelos.servicios;
import com.utp.sautex.modelos.servicios.PedidoService.PedidoResponse;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.springframework.stereotype.Service;
import java.io.*;
import java.util.*;
@Service
public class ComprobanteService {
 private final BrevoService brevo;
 public ComprobanteService(BrevoService b){brevo=b;}
 public String nombre(PedidoResponse p){return ("factura".equals(p.comprobante())?"Factura":"Boleta")+"-DEMO-"+p.idPedido()+".pdf";}
 public byte[] pdf(PedidoResponse p){
  if(p.comprobante()==null||p.productos().stream().anyMatch(i->i.precioUnitario()==null))throw new IllegalArgumentException("Este pedido no dispone de un comprobante histórico completo");
  List<String> lineas=new ArrayList<>();
  lineas.add("SAUTEX E.I.R.L. | "+nombre(p).replace(".pdf",""));
  lineas.add("DOCUMENTO DE DEMOSTRACION - SIN VALIDEZ TRIBUTARIA");
  lineas.add("Pedido #"+p.idPedido()+" | Fecha: "+p.fechaGeneracion());
  lineas.add("Cliente: "+("factura".equals(p.comprobante())?p.razonSocial():p.nombre()));
  lineas.add(("factura".equals(p.comprobante())?"RUC: ":"DNI: ")+p.documento());
  lineas.add("Moneda: PEN | Pago simulado");lineas.add("");
  for(var i:p.productos()){lineas.add(i.nombre());lineas.add("Cantidad: "+i.cantidad()+" | P. unitario S/ "+i.precioUnitario()+" | Importe S/ "+i.importe());}
  lineas.add("");lineas.add("Subtotal S/ "+p.subtotal());lineas.add("IGV (18%) S/ "+p.igv());lineas.add("TOTAL S/ "+p.total());
  List<String> ajustadas=new ArrayList<>(); for(String l:lineas){String limpia=l.replaceAll("[\\p{Cntrl}]"," ");while(limpia.length()>65){ajustadas.add(limpia.substring(0,65));limpia=limpia.substring(65);}ajustadas.add(limpia);}
  try(PDDocument doc=new PDDocument();ByteArrayOutputStream out=new ByteArrayOutputStream()){
   var font=new PDType1Font(Standard14Fonts.FontName.HELVETICA);
   for(int offset=0;offset<ajustadas.size();offset+=42){PDPage page=new PDPage(PDRectangle.A4);doc.addPage(page);try(PDPageContentStream cs=new PDPageContentStream(doc,page)){cs.beginText();cs.setFont(font,11);cs.setLeading(17);cs.newLineAtOffset(42,790);for(String l:ajustadas.subList(offset,Math.min(offset+42,ajustadas.size()))){StringBuilder safe=new StringBuilder();l.codePoints().forEach(cp->{String ch=new String(Character.toChars(cp));try{font.encode(ch);safe.append(ch);}catch(Exception e){safe.append('?');}});cs.showText(safe.toString());cs.newLine();}cs.endText();}}
   doc.save(out);return out.toByteArray();
  }catch(IOException e){throw new IllegalStateException("No se pudo generar el comprobante");}
 }
 public void enviar(PedidoResponse p){if(p.correo()==null||p.correo().isBlank())throw new IllegalArgumentException("El pedido no tiene correo");brevo.enviar(p.correo(),"Comprobante de demostración SAUTEX #"+p.idPedido(),"Adjuntamos el comprobante de tu compra simulada. No tiene validez tributaria.",nombre(p),pdf(p));}
}
