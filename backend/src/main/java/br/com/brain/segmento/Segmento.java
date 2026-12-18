package br.com.brain.segmento;

import br.com.brain.shared.EntidadeBase;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.hibernate.envers.Audited;

/**
 * Segmento de ensino: Educação Infantil, Ensino Fundamental I, Ensino Médio...
 * Agrupa séries (a série aponta para o segmento) e define a grade de horários:
 * cada horário é de um segmento num turno.
 */
@Entity
@Audited
@Table(name = "segmentos")
@Data
@EqualsAndHashCode(callSuper = false)
public class Segmento extends EntidadeBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nome;
}
