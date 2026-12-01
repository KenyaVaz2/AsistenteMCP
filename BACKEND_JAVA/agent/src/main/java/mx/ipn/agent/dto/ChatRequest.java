package mx.ipn.agent.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatRequest {

    //Un mensaje vacio es valido: el Service responde pidiendo los datos
    @NotNull
    @JsonAlias("Message")
    private String message;
}
