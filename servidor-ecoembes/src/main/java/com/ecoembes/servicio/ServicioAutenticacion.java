package com.ecoembes.servicio;

import com.ecoembes.dao.PersonalDAO;
import com.ecoembes.dominio.PersonalEcoembes;
import com.ecoembes.dto.LoginDTO;
import com.ecoembes.dto.TokenDTO;
import com.ecoembes.estado.EstadoServidor;
import com.ecoembes.excepcion.ExcepcionNoAutorizado;
import org.springframework.stereotype.Service;

@Service
public class ServicioAutenticacion {

    private final PersonalDAO personalDAO;
    private final EstadoServidor estadoServidor;

    public ServicioAutenticacion(PersonalDAO personalDAO, EstadoServidor estadoServidor) {
        this.personalDAO = personalDAO;
        this.estadoServidor = estadoServidor;
    }

    public TokenDTO login(LoginDTO peticion) {
        if (peticion == null || peticion.email() == null || peticion.contrasena() == null) {
            throw new ExcepcionNoAutorizado("Es necesario indicar el email y la contraseña");
        }
        PersonalEcoembes personal = personalDAO.findByEmailIgnoreCase(peticion.email().trim())
                .filter(p -> p.getContrasena().equals(peticion.contrasena()))
                .orElseThrow(() -> new ExcepcionNoAutorizado("Credenciales incorrectas"));

        String token = estadoServidor.crearSesion(personal);
        return new TokenDTO(token, personal.getEmail(), personal.getNombre());
    }

    public void logout(String token) {
        boolean eliminado = estadoServidor.cerrarSesion(token);
        if (!eliminado) {
            throw new ExcepcionNoAutorizado("El token no es válido o la sesión ya se ha cerrado");
        }
    }

    public PersonalEcoembes validarToken(String token) {
        return estadoServidor.obtenerPersonalPorToken(token)
                .orElseThrow(() -> new ExcepcionNoAutorizado("Token inválido o sesión caducada"));
    }
}
