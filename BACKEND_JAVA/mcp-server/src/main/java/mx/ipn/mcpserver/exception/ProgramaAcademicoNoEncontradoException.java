package mx.ipn.mcpserver.exception;

public class ProgramaAcademicoNoEncontradoException extends ResourceNotFoundException {

    public ProgramaAcademicoNoEncontradoException(){
        super("PROGRAMA_NO_ENCONTRADO", "No existe un programa académico con esa clave o nombre.");
    }
}
