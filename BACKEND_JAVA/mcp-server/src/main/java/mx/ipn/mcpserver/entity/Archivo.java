package mx.ipn.mcpserver.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/** Archivo (PDF, JPG o PNG) asociado a un estudiante. El contenido se guarda en la base de datos. */
@Entity
@NoArgsConstructor
@Getter
@Setter
@Table(name = "archivos")
public class Archivo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "estudiante_id", nullable = false)
    private Estudiante estudiante;

    @Column(length = 255, nullable = false)
    private String nombre;

    @Column(name = "tipo_mime", length = 100, nullable = false)
    private String tipoMime;

    @Column(nullable = false)
    private Long tamano; //bytes

    //byte[] sin @Lob: LONGBLOB en MySQL y BYTEA en PostgreSQL/YugabyteDB
    @JdbcTypeCode(SqlTypes.VARBINARY)
    @Column(nullable = false)
    private byte[] contenido;

    @Column(name = "fecha_subida", nullable = false)
    private LocalDateTime fechaSubida;
}
