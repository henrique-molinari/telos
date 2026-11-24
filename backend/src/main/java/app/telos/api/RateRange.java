package app.telos.api;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Alíquota em percentual, de 0 a 100, com até 4 casas decimais. */
@Documented
@Constraint(validatedBy = {})
@DecimalMin(value = "0", message = "deve ser maior ou igual a 0")
@DecimalMax(value = "100", message = "deve ser menor ou igual a 100")
@Digits(integer = 3, fraction = 4, message = "use até 4 casas decimais")
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface RateRange {
    String message() default "alíquota inválida";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
