package com.vortex.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

/**
 * Compra confirmada por un cliente (Sprint 2, HU-09). El pago es SIMULADO.
 *
 *  Compra * ---- 1 Usuario         @ManyToOne -> columna usuario_id
 *  Compra 1 ---- * DetalleCompra   @OneToMany -> columna compra_id en detalles_compra
 *                                  (cascade: al guardar la compra se guardan sus lineas)
 */
@Entity
@Table(name = "compras")
public class Compra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Codigo que ve el cliente, por ejemplo VX-3F9A21C7. */
    @Column(nullable = false, unique = true, length = 12)
    private String referencia;

    @Column(nullable = false)
    private LocalDateTime fecha;

    /** Total en pesos colombianos (suma de los detalles). */
    @Column(nullable = false)
    private Integer total;

    /** Medio de pago simulado elegido en el formulario. */
    @Column(nullable = false, length = 30)
    private String metodoPago;

    public static final String PAGADA = "PAGADA";
    public static final String REEMBOLSADA = "REEMBOLSADA";

    /** PAGADA o REEMBOLSADA (Sprint 3, cuando Soporte aprueba el reembolso). */
    @Column(nullable = false, length = 20)
    private String estado = PAGADA;

    /** true si el correo de confirmacion salio por Gmail; false si se simulo en consola o fallo. */
    @Column(nullable = false)
    private boolean correoEnviado = false;

    @ManyToOne(optional = false)
    private Usuario usuario;

    @OneToMany(cascade = CascadeType.ALL)
    @JoinColumn(name = "compra_id", nullable = false)
    private List<DetalleCompra> detalles = new ArrayList<>();

    public Compra() {
    }

    public int getCantidadJuegos() {
        return detalles.size();
    }

    public boolean isPagada() {
        return PAGADA.equals(estado);
    }

    /** Sprint 3: el reembolso se puede pedir dentro de los 14 dias siguientes a la compra. */
    public boolean isDentroPlazoReembolso() {
        return fecha != null && fecha.plusDays(14).isAfter(LocalDateTime.now());
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getReferencia() { return referencia; }
    public void setReferencia(String referencia) { this.referencia = referencia; }

    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }

    public Integer getTotal() { return total; }
    public void setTotal(Integer total) { this.total = total; }

    public String getMetodoPago() { return metodoPago; }
    public void setMetodoPago(String metodoPago) { this.metodoPago = metodoPago; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public boolean isCorreoEnviado() { return correoEnviado; }
    public void setCorreoEnviado(boolean correoEnviado) { this.correoEnviado = correoEnviado; }

    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

    public List<DetalleCompra> getDetalles() { return detalles; }
    public void setDetalles(List<DetalleCompra> detalles) { this.detalles = detalles; }
}
