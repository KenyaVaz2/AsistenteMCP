package mx.ipn.mcpserver.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name="grupos_materia")
public class GrupoMateria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "grupo_id", nullable = false)
    private Integer grupoId;

    @Column(name = "materia_id", nullable = false)
    private Integer materiaId;

    @Column(name = "profesor_id", nullable = false)
    private Integer profesorId;

    @Column(nullable = false)
    private int cupo;

}
