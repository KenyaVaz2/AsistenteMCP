package mx.ipn.mcpserver.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "grupos")
public class Grupo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    //Sin guion bajo en el atributo: Spring Data lo interpretaria como propiedad anidada
    @Column(name = "clave_grupo", length = 20, nullable = false)
    private String claveGrupo;

    @Column(length = 20, nullable = false)
    private String periodo;

    @Column(nullable = false)
    private int semestre;
}
