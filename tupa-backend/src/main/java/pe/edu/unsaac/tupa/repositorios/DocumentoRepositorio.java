package pe.edu.unsaac.tupa.repositorios;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.edu.unsaac.tupa.entidades.Documento;

public interface DocumentoRepositorio extends JpaRepository<Documento, Integer> {
}
