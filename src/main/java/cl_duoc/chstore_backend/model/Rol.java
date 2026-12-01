package cl_duoc.chstore_backend.model;

/**
 * Perfiles del sistema (Anexo 1):
 * - Administrador: acceso total.
 * - Vendedor: ve productos y órdenes (lista y detalle).
 * - Cliente: solo accede a la tienda.
 * Los nombres coinciden con el campo tipoUsuario que usa el frontend.
 */
public enum Rol {
    Administrador,
    Vendedor,
    Cliente
}
