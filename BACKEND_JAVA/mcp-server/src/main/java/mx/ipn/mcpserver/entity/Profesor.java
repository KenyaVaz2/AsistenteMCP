package mx.ipn.mcpserver.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "profesores")
public class Profesor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "numero_empleado", length = 50, nullable = false, unique = true)
    private String numeroEmpleado;

    @Column(length = 50, nullable = false)
    private String nombre;

    @Email
    @Column(length = 50, nullable = false, unique = true)
    private String correo;

    @Column(length = 20, nullable = false, unique = true)
    private String telefono;

}
