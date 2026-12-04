package mx.ipn.mcpserver.config;

import org.hibernate.boot.model.FunctionContributions;
import org.hibernate.boot.model.FunctionContributor;
import org.hibernate.dialect.MySQLDialect;
import org.hibernate.query.sqm.produce.function.FunctionParameterType;
import org.hibernate.type.StandardBasicTypes;

/**
 * Funciones HQL para comparar texto igual en las dos bases relacionales. MySQL ya ignora
 * mayusculas y acentos por la intercalacion de sus columnas, asi que la columna se usa tal cual
 * (y conserva sus indices). YugabyteDB distingue ambas cosas.
 *
 * Se registra en META-INF/services/org.hibernate.boot.model.FunctionContributor
 */
public class FuncionesSqlContributor implements FunctionContributor {

    @Override
    public void contributeFunctions(FunctionContributions contribuciones) {
        boolean mysql = contribuciones.getDialect() instanceof MySQLDialect;

        //En YugabyteDB usa los indices ux_*_ci sobre lower(columna)
        registrar(contribuciones, "sin_mayusculas", mysql ? "?1" : "lower(?1)");

        registrar(contribuciones, "sin_acentos",
                mysql ? "?1" : "translate(lower(?1), 'áéíóúüñ', 'aeiouun')");
    }

    private void registrar(FunctionContributions contribuciones, String nombre, String sql) {
        contribuciones.getFunctionRegistry()
                .patternDescriptorBuilder(nombre, sql)
                .setExactArgumentCount(1)
                .setParameterTypes(FunctionParameterType.STRING)
                .setInvariantType(contribuciones.getTypeConfiguration().getBasicTypeRegistry()
                        .resolve(StandardBasicTypes.STRING))
                .register();
    }
}
