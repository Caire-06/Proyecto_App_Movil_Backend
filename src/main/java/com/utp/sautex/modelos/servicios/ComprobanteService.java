package com.utp.sautex.modelos.servicios;
import com.utp.sautex.modelos.servicios.PedidoService.PedidoResponse;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.springframework.stereotype.Service;
import java.io.*;
import java.util.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
@Service
public class ComprobanteService {
 private final BrevoService brevo;
 private static final int NAVY=0x07183D, BLUE=0x1E65C0, INK=0x26354B, MUTED=0x64748B, PALE=0xEFF4FA, WHITE=0xFFFFFF;
 public ComprobanteService(BrevoService b){brevo=b;}
 public String nombre(PedidoResponse p){return (factura(p)?"Factura":"Boleta")+"-DEMO-"+p.idPedido()+".pdf";}
 private boolean factura(PedidoResponse p){return "factura".equals(p.comprobante());}
 private String importe(BigDecimal n){return n==null?"--":String.format(Locale.US,"%,.2f",n.setScale(2,RoundingMode.HALF_UP));}
 private static String safe(PDFont f,String s){StringBuilder b=new StringBuilder();String.valueOf(s==null?"--":s).replaceAll("[\\p{Cntrl}]"," ").codePoints().forEach(cp->{String ch=new String(Character.toChars(cp));try{f.encode(ch);b.append(ch);}catch(Exception e){b.append('?');}});return b.toString();}
 private static float ancho(PDFont f,float size,String s)throws IOException{return f.getStringWidth(safe(f,s))*size/1000;}
 private static List<String> envolver(PDFont f,float size,String text,float width)throws IOException{List<String> r=new ArrayList<>();StringBuilder line=new StringBuilder();for(int cp:safe(f,text).codePoints().toArray()){String c=new String(Character.toChars(cp));if(line.length()>0&&ancho(f,size,line.toString()+c)>width){r.add(line.toString().strip());line.setLength(0);}line.append(c);}if(line.length()>0)r.add(line.toString().strip());if(r.isEmpty())r.add("--");return r;}
 private static void rect(PDPageContentStream c,float x,float y,float w,float h,int color)throws IOException{c.setNonStrokingColor((color>>16&255)/255f,(color>>8&255)/255f,(color&255)/255f);c.addRect(x,y,w,h);c.fill();}
 private static void txt(PDPageContentStream c,PDFont f,float size,float x,float y,String t,int color)throws IOException{c.setNonStrokingColor((color>>16&255)/255f,(color>>8&255)/255f,(color&255)/255f);c.beginText();c.setFont(f,size);c.newLineAtOffset(x,y);c.showText(safe(f,t));c.endText();}
 private static void derecha(PDPageContentStream c,PDFont f,float size,float x,float y,String t,int color)throws IOException{txt(c,f,size,x-ancho(f,size,t),y,t,color);}
 private void encabezado(PDPageContentStream c,PDFont f,PDFont bold,PedidoResponse p,int pagina)throws IOException{
  rect(c,0,727,595,115,NAVY);txt(c,bold,28,40,788,"SAUTEX",WHITE);txt(c,f,10,41,768,"E.I.R.L. | Hilos industriales",WHITE);
  derecha(c,bold,14,555,790,factura(p)?"FACTURA DE DEMOSTRACIÓN":"BOLETA DE DEMOSTRACIÓN",WHITE);derecha(c,f,12,555,768,String.format("DEMO-%06d",p.idPedido()),WHITE);
  rect(c,40,700,515,19,PALE);txt(c,bold,9,50,706,"SIN VALIDEZ TRIBUTARIA | PAGO SIMULADO",BLUE);
  txt(c,f,9,40,30,"SAUTEX · Documento de demostración",MUTED);derecha(c,f,9,555,30,"Página "+pagina,MUTED);
 }
 private float tabla(PDPageContentStream c,PDFont bold,float y)throws IOException{rect(c,40,y-25,515,25,NAVY);txt(c,bold,10,50,y-16,"PRODUCTO",WHITE);derecha(c,bold,10,355,y-16,"CANT.",WHITE);derecha(c,bold,10,446,y-16,"P. UNIT.",WHITE);derecha(c,bold,10,545,y-16,"IMPORTE",WHITE);return y-25;}
 public byte[] pdf(PedidoResponse p){
  if(p.comprobante()==null||p.productos().stream().anyMatch(i->i.precioUnitario()==null))throw new IllegalArgumentException("Este pedido no dispone de un comprobante histórico completo");
  try(PDDocument doc=new PDDocument();ByteArrayOutputStream out=new ByteArrayOutputStream()){
   PDFont f=new PDType1Font(Standard14Fonts.FontName.HELVETICA),bold=new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
   int pagina=1;PDPage page=new PDPage(PDRectangle.A4);doc.addPage(page);PDPageContentStream c=new PDPageContentStream(doc,page);
   try{
    encabezado(c,f,bold,p,pagina);txt(c,bold,10,40,677,"DATOS DEL CLIENTE",BLUE);txt(c,bold,10,375,677,"DETALLES DEL PEDIDO",BLUE);
    float y=659;for(String l:envolver(bold,12,factura(p)?p.razonSocial():p.nombre(),310)){txt(c,bold,12,40,y,l,INK);y-=15;}
    txt(c,f,10,40,y,(factura(p)?"RUC: ":"DNI: ")+p.documento(),MUTED);y-=15;
    for(String l:envolver(f,10,p.direccion(),310)){txt(c,f,10,40,y,l,MUTED);y-=13;}
    txt(c,f,10,375,659,"Pedido #"+p.idPedido(),INK);String fecha=String.valueOf(p.fechaGeneracion()).replace('T',' ');for(String l:envolver(f,10,fecha,180)){txt(c,f,10,375,643,l,MUTED);break;}txt(c,f,10,375,627,"Moneda: PEN (soles)",MUTED);
    y=tabla(c,bold,Math.min(y-12,603));int fila=0;
    for(var i:p.productos()){
     List<String> lineas=envolver(f,11,i.nombre(),275);float alto=Math.max(31,15+lineas.size()*14);
     if(y-alto<70){c.close();page=new PDPage(PDRectangle.A4);doc.addPage(page);c=new PDPageContentStream(doc,page);encabezado(c,f,bold,p,++pagina);y=tabla(c,bold,675);}
     if(fila++%2==0)rect(c,40,y-alto,515,alto,PALE);float ty=y-18;for(String l:lineas){txt(c,f,11,50,ty,l,INK);ty-=14;}
     derecha(c,f,11,355,y-18,String.valueOf(i.cantidad()),INK);derecha(c,f,11,446,y-18,importe(i.precioUnitario()),INK);derecha(c,bold,11,545,y-18,importe(i.importe()),INK);y-=alto;
    }
    if(y<195){c.close();page=new PDPage(PDRectangle.A4);doc.addPage(page);c=new PDPageContentStream(doc,page);encabezado(c,f,bold,p,++pagina);y=670;}
    y-=25;txt(c,f,11,355,y,"Subtotal",MUTED);derecha(c,f,11,545,y,"S/ "+importe(p.subtotal()),INK);y-=23;txt(c,f,11,355,y,"IGV (18%)",MUTED);derecha(c,f,11,545,y,"S/ "+importe(p.igv()),INK);y-=44;rect(c,335,y-10,220,40,NAVY);txt(c,bold,13,348,y+5,"TOTAL",WHITE);derecha(c,bold,16,545,y+4,"S/ "+importe(p.total()),WHITE);txt(c,bold,11,40,y+8,"Gracias por tu compra",BLUE);txt(c,f,9,40,y-7,"Este documento no es un comprobante SUNAT.",MUTED);
   }finally{c.close();}
   doc.save(out);return out.toByteArray();
  }catch(IOException e){throw new IllegalStateException("No se pudo generar el comprobante");}
 }
 public void enviar(PedidoResponse p){if(p.correo()==null||p.correo().isBlank())throw new IllegalArgumentException("El pedido no tiene correo");String tipo=factura(p)?"factura":"boleta";String html=brevo.plantilla("Tu "+tipo+" está lista","Gracias por comprar en SAUTEX. Adjuntamos tu comprobante de demostración.","<div style=\"background:#edf4ff;padding:20px;border-radius:10px\">Pedido #"+p.idPedido()+"<br><strong style=\"font-size:24px;color:#1e65c0\">S/ "+importe(p.total())+"</strong></div><p>Documento sin validez tributaria.</p>");brevo.enviarHtml(p.correo(),"Tu comprobante SAUTEX #"+p.idPedido(),"Adjuntamos el comprobante de tu compra simulada. No tiene validez tributaria.",html,nombre(p),pdf(p));}
}
