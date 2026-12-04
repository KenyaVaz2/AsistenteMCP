package mx.ipn.mcpserver.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "horarios")
public class Horario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "grupo_materia_id",nullable = false)
    private Integer grupoMateriaId;

    @Column(name = "salon_id", nullable = false)
    private Integer salonId;

    @Column(name = "dia", nullable = false) //tipo enum dia_semana en la base
    private String dia; //LUNES, MARTES, MIERCOLES, JUEVES o VIERNES

    @Column(name = "hora_inicio", nullable = false)
    private LocalTime horaInicio;  //tipo time en mysql

    @Column(name = "hora_fin", nullable = false)
    private LocalTime horaFin; //tipo time en mysql
}
