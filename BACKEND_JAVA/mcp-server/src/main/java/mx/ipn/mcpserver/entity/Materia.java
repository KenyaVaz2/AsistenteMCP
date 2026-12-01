package mx.ipn.mcpserver.entity;


import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@NoArgsConstructor
@Getter
@Setter
@Table(name="materias")
public class Materia {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false)
    private Integer programaAcademicoId;

    @Column(length = 50, nullable = false, unique = true)
    private String clave;

    @Column(length = 150, nullable = false)
    private String nombre;

    @Column(nullable = false)
    private int creditos;

    @Column(nullable = false)
    private int semestre;

}
