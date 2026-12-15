package pe.edu.unsaac.tupa.servicios;

import java.math.BigDecimal;

import pe.edu.unsaac.tupa.entidades.Documento;
import pe.edu.unsaac.tupa.entidades.Oficina;
import pe.edu.unsaac.tupa.entidades.Categoria;
import pe.edu.unsaac.tupa.entidades.Procedimiento;
import pe.edu.unsaac.tupa.entidades.Requisito;
import pe.edu.unsaac.tupa.entidades.Tramite;
import pe.edu.unsaac.tupa.entidades.Usuario;

/** Objetos de ejemplo para las pruebas (no usan base de datos). */
final class Datos {

    private Datos() { }

    static Oficina oficina(int id, String nombre) {
        Oficina o = new Oficina();
        o.setId(id);
        o.setNombre(nombre);
        return o;
    }

    static Usuario usuario(int id, String codigo, String rol, Oficina oficina) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setCodigo(codigo);
        u.setNombres("Brayan Isau Choque Mamani");
        u.setCorreo(codigo + "@unsaac.edu.pe");
        u.setRol(rol);
        u.setOficina(oficina);
        u.setClaveHash("hash");
        return u;
    }

    /** Procedimiento con tres requisitos (ids 1, 2 y 3). */
    static Procedimiento procedimiento(int id, String costo, Oficina oficina) {
        Categoria c = new Categoria();
        c.setId(1);
        c.setNombre("Facultades (estudiantes)");
        Procedimiento p = new Procedimiento();
        p.setId(id);
        p.setNombre("Constancia de estudios");
        p.setCosto(new BigDecimal(costo));
        p.setPlazoDias(3);
        p.setCategoria(c);
        p.setOficina(oficina);
        String[] nombres = { "Solicitud dirigida al director", "Copia de DNI", "Voucher de pago" };
        for (int i = 0; i < nombres.length; i++) {
            Requisito r = new Requisito();
            r.setId(i + 1);
            r.setProcedimiento(p);
            r.setDescripcion(nombres[i]);
            p.getRequisitos().add(r);
        }
        return p;
    }

    /** Trámite con un documento por requisito, todos en el estado indicado. */
    static Tramite tramite(int id, Usuario dueno, Procedimiento p, String estadoTramite, String estadoDocumentos) {
        Tramite t = new Tramite();
        t.setId(id);
        t.setCodigo(String.format("EXP-2026-%04d", id));
        t.setUsuario(dueno);
        t.setProcedimiento(p);
        t.setTipoDocumento("Solicitud");
        t.setAsunto(p.getNombre());
        t.setEstado(estadoTramite);
        for (Requisito r : p.getRequisitos()) {
            Documento d = new Documento();
            d.setId(id * 10 + r.getId());
            d.setTramite(t);
            d.setRequisito(r);
            d.setNombreArchivo("doc" + r.getId() + ".pdf");
            d.setRutaArchivo("ruta" + r.getId());
            d.setTamanoBytes(100L);
            d.setEstado(estadoDocumentos);
            t.getDocumentos().add(d);
        }
        return t;
    }
}
