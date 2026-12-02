package com.plassb.fachada;

import com.plassb.dto.CapacidadPlasSBDTO;
import com.plassb.dto.ConfirmacionAsignacionDTO;
import com.plassb.dto.NotificacionAsignacionDTO;
import com.plassb.servicio.ServicioPlasSB;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/plassb")
@Tag(name = "PlasSB Controller", description = "API REST de la planta de reciclaje PlasSB Ltd.")
public class PlasSBController {

    private final ServicioPlasSB servicioPlasSB;

    public PlasSBController(ServicioPlasSB servicioPlasSB) {
        this.servicioPlasSB = servicioPlasSB;
    }

    @GetMapping("/capacidad")
    @Operation(summary = "Consultar capacidad disponible de PlasSB para una fecha")
    @ApiResponse(responseCode = "200", description = "Capacidad disponible obtenida")
    @ApiResponse(responseCode = "400", description = "Fecha inválida o sin capacidad registrada")
    public ResponseEntity<CapacidadPlasSBDTO> consultarCapacidad(
            @Parameter(description = "Fecha de consulta (yyyy-MM-dd)", example = "2026-12-02", required = true)
            @RequestParam("fecha") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return ResponseEntity.ok(servicioPlasSB.consultarCapacidad(fecha));
    }

    @GetMapping("/capacidades")
    @Operation(summary = "Listar capacidades registradas en PlasSB")
    @ApiResponse(responseCode = "200", description = "Listado de capacidades diarias")
    public ResponseEntity<List<CapacidadPlasSBDTO>> listarCapacidades() {
        return ResponseEntity.ok(servicioPlasSB.listarCapacidades());
    }

    @PostMapping("/asignaciones")
    @Operation(summary = "Registrar notificación de asignación y descontar capacidad")
    @ApiResponse(responseCode = "201", description = "Asignación registrada y capacidad actualizada")
    @ApiResponse(responseCode = "400", description = "Capacidad insuficiente o datos inválidos")
    public ResponseEntity<ConfirmacionAsignacionDTO> registrarAsignacion(
            @Valid @RequestBody NotificacionAsignacionDTO peticion) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicioPlasSB.registrarAsignacion(peticion));
    }

    @GetMapping("/asignaciones")
    @Operation(summary = "Listar notificaciones de asignación recibidas en PlasSB")
    @ApiResponse(responseCode = "200", description = "Listado de notificaciones persistidas")
    public ResponseEntity<List<ConfirmacionAsignacionDTO>> listarNotificaciones() {
        return ResponseEntity.ok(servicioPlasSB.listarNotificaciones());
    }
}
