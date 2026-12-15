package pe.edu.unsaac.tupa.entidades;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Procedimiento del TUPA con su costo, plazo y requisitos. */
@Entity
@Table(name = "procedimiento")
public class Procedimiento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "oficina_id")
    private Oficina oficina;

    @Column(nullable = false, length = 200)
    private String nombre;

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal costo = BigDecimal.ZERO;

    @Column(name = "plazo_dias", nullable = false)
    private Integer plazoDias;

    @Column(nullable = false)
    private boolean activo = true;

    @OneToMany(mappedBy = "procedimiento", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<Requisito> requisitos = new ArrayList<>();

    public Procedimiento() { }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Categoria getCategoria() { return categoria; }
    public void setCategoria(Categoria categoria) { this.categoria = categoria; }
    public Oficina getOficina() { return oficina; }
    public void setOficina(Oficina oficina) { this.oficina = oficina; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public BigDecimal getCosto() { return costo; }
    public void setCosto(BigDecimal costo) { this.costo = costo; }
    public Integer getPlazoDias() { return plazoDias; }
    public void setPlazoDias(Integer plazoDias) { this.plazoDias = plazoDias; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public List<Requisito> getRequisitos() { return requisitos; }
    public void setRequisitos(List<Requisito> requisitos) { this.requisitos = requisitos; }
}
