package com.sica.acme.service;

import com.sica.acme.model.Empresa;
import com.sica.acme.model.Rol;
import com.sica.acme.model.Usuario;
import com.sica.acme.repository.EmpresaRepositoryInterface;
import com.sica.acme.repository.RolRepository;
import com.sica.acme.repository.UsuarioRepository;

import org.mindrot.jbcrypt.BCrypt;

import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final EmpresaRepositoryInterface empresaRepository;
    private final PermisoService permisoService;
    private final AuditoriaService auditoriaService;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            RolRepository rolRepository,
            EmpresaRepositoryInterface empresaRepository,
            PermisoService permisoService,
            AuditoriaService auditoriaService) {

        this.usuarioRepository = Objects.requireNonNull(usuarioRepository);
        this.rolRepository = Objects.requireNonNull(rolRepository);
        this.empresaRepository = Objects.requireNonNull(empresaRepository);
        this.permisoService = Objects.requireNonNull(permisoService);
        this.auditoriaService = Objects.requireNonNull(auditoriaService);
    }

    public void crearUsuario(
            Usuario nuevoUsuario,
            String contrasena,
            Usuario usuarioActual) throws SQLException {

        verificarPermiso(usuarioActual, "crear_usuario");

        if (nuevoUsuario == null) {
            throw new IllegalArgumentException(
                    "Los datos del usuario son obligatorios.");
        }

        if (nuevoUsuario.getNombre() == null
                || nuevoUsuario.getNombre().isBlank()) {
            throw new IllegalArgumentException(
                    "El nombre del usuario es obligatorio.");
        }

        if (nuevoUsuario.getEmail() == null
                || nuevoUsuario.getEmail().isBlank()) {
            throw new IllegalArgumentException(
                    "El correo electrónico es obligatorio.");
        }

        String email = nuevoUsuario.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (!email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            throw new IllegalArgumentException(
                    "El correo electrónico no tiene un formato válido.");
        }

        if (contrasena == null || contrasena.length() < 8) {
            throw new IllegalArgumentException(
                    "La contraseña debe tener mínimo 8 caracteres.");
        }

        if (nuevoUsuario.getRol() == null
                || nuevoUsuario.getRol().getId() <= 0) {
            throw new IllegalArgumentException(
                    "Debes seleccionar un rol.");
        }

        if (usuarioRepository.existePorEmail(email)) {
            throw new IllegalArgumentException(
                    "Ya existe un usuario registrado con ese correo.");
        }

        List<Rol> rolesDisponibles = rolRepository.listarTodos();

        Rol rolSeleccionado = rolesDisponibles.stream()
                .filter(rol -> rol.getId()
                        == nuevoUsuario.getRol().getId())
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "El rol seleccionado no existe."));

        Integer empresaId = nuevoUsuario.getEmpresaId();

        if ("Funcionario de Empresa".equalsIgnoreCase(
                rolSeleccionado.getNombreRol())) {

            if (empresaId == null || empresaId <= 0) {
                throw new IllegalArgumentException(
                        "Debes seleccionar una empresa para este rol.");
            }

            empresaRepository.buscarPorId(empresaId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "La empresa seleccionada no existe."));
        } else {
            empresaId = null;
        }

        nuevoUsuario.setNombre(nuevoUsuario.getNombre().trim());
        nuevoUsuario.setEmail(email);
        nuevoUsuario.setPassword(
                BCrypt.hashpw(contrasena, BCrypt.gensalt())
        );
        nuevoUsuario.setRol(rolSeleccionado);
        nuevoUsuario.setEmpresaId(empresaId);
        nuevoUsuario.setEstaActivo(true);

        usuarioRepository.crear(nuevoUsuario);

        auditoriaService.registrarAccion(
                usuarioActual,
                "Crear usuario",
                "usuarios",
                nuevoUsuario.getId(),
                "Se creó el usuario "
                        + nuevoUsuario.getEmail()
                        + " con el rol "
                        + rolSeleccionado.getNombreRol() + "."
        );
    }

    private void verificarPermiso(
            Usuario usuario,
            String nombrePermiso) throws SQLException {

        if (!permisoService.tienePermiso(usuario, nombrePermiso)) {
            throw new SecurityException(
                    "No tienes permiso para realizar esta operación.");
        }
    }
}