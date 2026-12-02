package com.vortex.controller;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Datos del formulario de registro de clientes (HU-02). */
public class RegistroForm {

    @NotBlank(message = "Escribe tu nombre")
    @Size(min = 3, max = 60, message = "Entre 3 y 60 caracteres")
    private String nombre;

    @NotBlank(message = "Escribe tu correo")
    @Email(message = "El correo no es válido")
    @Size(max = 100, message = "Máximo 100 caracteres")
    private String correo;

    @NotBlank(message = "Escribe una contraseña")
    private String password;

    @NotBlank(message = "Repite la contraseña")
    private String confirmar;

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre == null ? null : nombre.trim(); }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo == null ? null : correo.trim().toLowerCase(); }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getConfirmar() { return confirmar; }
    public void setConfirmar(String confirmar) { this.confirmar = confirmar; }
}
