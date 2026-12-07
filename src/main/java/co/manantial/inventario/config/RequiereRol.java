package co.manantial.inventario.config;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import co.manantial.inventario.modelo.usuarios.Rol;

/** Marca una operacion como restringida a ciertos roles (RF-02). */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
public @interface RequiereRol {
    Rol[] value();
}
