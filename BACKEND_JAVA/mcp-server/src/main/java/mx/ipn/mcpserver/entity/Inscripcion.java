package mx.ipn.mcpserver.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name="inscripciones")
public class Inscripcion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "estudiante_id", nullable = false)
    private Integer estudianteId;

    @Column(name = "grupo_materia_id", nullable = false)
    private Integer grupoMateriaId;

    @Column(name = "fecha_inscripcion", nullable = false)
    private LocalDate fechaInscripcion; //tipo date en mysql

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false)
    private EstadoInscripcion estado = EstadoInscripcion.ACTIVA;  //mysql tipo enum ('ACTIVA', 'INACTIVA')

}
