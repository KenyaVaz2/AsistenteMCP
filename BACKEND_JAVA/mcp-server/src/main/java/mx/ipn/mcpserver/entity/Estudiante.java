package mx.ipn.mcpserver.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@NoArgsConstructor
@Getter
@Setter
@Table(name = "estudiantes")
public class Estudiante {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name="programa_academico_id", nullable = false)
    private Integer programaAcademicoId;

    @Column(length = 20, nullable = false, unique = true)
    private String boleta;

    @Column(length = 150, nullable = false)
    private String nombre;

    @Column(length = 100, nullable = false)
    private String correo;

    @Column(length = 20, nullable = false, unique = true)
    private String telefono;
}
