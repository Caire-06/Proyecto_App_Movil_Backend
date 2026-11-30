package com.utp.sautex.modelos.entidades;
import jakarta.persistence.*;
import java.math.BigDecimal;
@Embeddable
public class DetallePedido {
    private Integer productoId;
    private String nombre;
    @Column(length=1900000) private String imagen;
    private Integer cantidad;
    @Column(length=50) private String categoria;
    @Column(precision=12,scale=2) private BigDecimal precio;
    protected DetallePedido() {}
    public DetallePedido(Integer productoId,String nombre,String imagen,Integer cantidad,BigDecimal precio,String categoria) {this.productoId=productoId;this.nombre=nombre;this.imagen=imagen;this.cantidad=cantidad;this.precio=precio;this.categoria=categoria;}
    public String getCategoria(){return categoria;}
    public Integer getProductoId(){return productoId;}
    public String getNombre(){return nombre;}
    public String getImagen(){return imagen;}
    public Integer getCantidad(){return cantidad;}
    public BigDecimal getPrecio(){return precio;}
}
