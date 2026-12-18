package com.pizzeria.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Datos de entrada para crear o actualizar un usuario.
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UsuarioRequestDTO {

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100)
    private String nombre;

    @NotBlank(message = "El email es obligatorio")
    @Email(message = "Debe ingresar un email válido")
    @Size(max = 120)
    private String email;

    @NotBlank(message = "El teléfono es obligatorio")
    @Size(max = 25)
    @Pattern(regexp = "^[+0-9() .-]{7,25}$", message = "El teléfono contiene caracteres inválidos")
    private String telefono;

    @NotBlank(message = "La dirección es obligatoria")
    @Size(max = 200)
    private String direccion;

    @Pattern(regexp = "^$|^.{8,72}$", message = "La contraseña debe tener entre 8 y 72 caracteres")
    private String password;
    private String rol;
    private Boolean activo;
}
