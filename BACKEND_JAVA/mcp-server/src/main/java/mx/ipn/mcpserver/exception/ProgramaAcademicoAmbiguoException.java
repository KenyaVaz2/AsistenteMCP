package mx.ipn.mcpserver.exception;

public class ProgramaAcademicoAmbiguoException extends BadRequestException {

    public ProgramaAcademicoAmbiguoException(){
        super("PROGRAMA_AMBIGUO", "El programa académico es ambiguo. Indica su clave única.");
    }
}
