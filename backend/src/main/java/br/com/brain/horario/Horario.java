package br.com.brain.horario;

import br.com.brain.disponibilidadeProfessor.DisponibilidadeProfessor;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;

import br.com.brain.shared.EntidadeBase;
import br.com.brain.aula.Aula;
import br.com.brain.enums.TipoHorario;
import br.com.brain.enums.Turno;
import br.com.brain.segmento.Segmento;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Entity
@Audited
@Table(name = "horarios")
@Data
@EqualsAndHashCode(callSuper = false)
public class Horario extends EntidadeBase {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nome;

    @Column(name = "horario_inicio")
    private LocalTime horarioInicio;

    @Column(name = "horario_fim")
    private LocalTime horarioFim;

    /**
     * Segmento e turno donos do horário: a grade de uma turma usa os horários
     * do segmento da série dela no turno dela. Nulos nos horários anteriores
     * à V132, até a escola classificá-los.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "segmento_id")
    private Segmento segmento;

    @Enumerated(EnumType.STRING)
    private Turno turno;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoHorario tipo = TipoHorario.AULA;

    @NotAudited
    @OneToMany(mappedBy = "horario", fetch = FetchType.LAZY)
    @JsonIgnore
    private List<DisponibilidadeProfessor> disponibilidades = new ArrayList<>();

    @NotAudited
    @OneToMany(mappedBy = "horario", fetch = FetchType.LAZY)
    @JsonIgnore
    private List<Aula> aulas = new ArrayList<>();
}
