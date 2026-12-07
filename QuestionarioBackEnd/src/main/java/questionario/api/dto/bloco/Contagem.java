package questionario.api.dto.bloco;

import jakarta.validation.Constraint;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.Payload;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.PositiveOrZero;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Pacientes em fila num procedimento: inteiro de 0 a {@value #MAXIMO}. O teto barra erro de digitação (um número 10x ou
 * 1000x maior) sem atrapalhar nenhum município real: o maior da Baixada não chega perto disso num procedimento só.
 */
@Documented
@Constraint(validatedBy = {})
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER, ElementType.ANNOTATION_TYPE})
@Retention(RetentionPolicy.RUNTIME)
@PositiveOrZero
@Max(Contagem.MAXIMO)
@ReportAsSingleViolation
public @interface Contagem {
    int MAXIMO = 50_000;

    String message() default "Use um número inteiro de 0 a 50.000";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
