package mx.ipn.mcpserver.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "programas_academicos")
public class ProgramaAcademico {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(length = 150, nullable = false)
    private String nombre;

    @Column(length = 20, nullable = false, unique = true)
    private String clave;

    @Column(name="creditos_totales", nullable = false)
    private int creditosTotales;
}
