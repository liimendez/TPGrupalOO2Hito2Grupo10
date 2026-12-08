package com.grupo10.epicentrogourmet.controllers.api;

import com.grupo10.epicentrogourmet.dtos.PlatoAltaDTO;
import com.grupo10.epicentrogourmet.entities.Plato;
import com.grupo10.epicentrogourmet.entities.UnidadVenta;
import com.grupo10.epicentrogourmet.services.IPlatoService;
import com.grupo10.epicentrogourmet.services.IUnidadVentaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/v1/responsables")
@Tag(name = "Platos API - Santiago Sosa", description = "Hito 3 - API REST")
public class PlatosApiController {

    private final IUnidadVentaService unidadVentaService;
    private final IPlatoService platoService;

    public PlatosApiController(IUnidadVentaService unidadVentaService,
                               IPlatoService platoService) {
        this.unidadVentaService = unidadVentaService;
        this.platoService = platoService;
    }

    @Operation(
            summary = "GET - Listar y filtrar todos los platos",
            description = "Lista todos los platos si no se envian filtros. Permite filtrar opcionalmente por id, unidadVentaId, nombre, precioMax y soloConStock."
    )
    @GetMapping("/platos")
    public ResponseEntity<?> listarPlatos(
            @Parameter(description = "ID Plato (opcional)")
            @RequestParam(required = false) Long id,
            @Parameter(description = "ID UnidadVenta (opcional)")
            @RequestParam(required = false) Long unidadVentaId,
            @Parameter(description = "Nombre o parte del nombre del Plato (opcional)")
            @RequestParam(required = false) String nombre,
            @Parameter(description = "Precio de venta maximo (opcional)")
            @RequestParam(required = false) Double precioMax,
            @Parameter(description = "Si es TRUE, devuelve solo platos con stockPlato > 0 (opcional)")
            @RequestParam(required = false) Boolean soloConStock
    ) {
        try {
            if (id != null && id <= 0) {
                throw new IllegalArgumentException("El id del plato debe ser mayor a cero.");
            }
            if (unidadVentaId != null && unidadVentaId <= 0) {
                throw new IllegalArgumentException("El id de la unidad de venta debe ser mayor a cero.");
            }
            if (precioMax != null && precioMax < 0) {
                throw new IllegalArgumentException("El precio maximo no puede ser negativo.");
            }

            if (unidadVentaId != null) {
                unidadVentaService.findById(unidadVentaId)
                        .orElseThrow(() -> new NoSuchElementException(
                                "No existe una unidad de venta con el ID " + unidadVentaId + "."
                        ));
            }

            List<Plato> todosLosPlatos = platoService.getAll();

            if (id != null) {
                boolean existePlatoConId = todosLosPlatos.stream()
                        .anyMatch(p -> id.equals(p.getId()));
                if (!existePlatoConId) {
                    throw new NoSuchElementException("No existe un plato con el ID " + id + ".");
                }
            }

            if (id != null && unidadVentaId != null) {
                boolean perteneceAUnidad = todosLosPlatos.stream()
                        .anyMatch(p -> id.equals(p.getId())
                                && p.getUnidadVenta() != null
                                && unidadVentaId.equals(p.getUnidadVenta().getId()));
                if (!perteneceAUnidad) {
                    throw new NoSuchElementException(
                            "El plato con ID " + id + " no pertenece a la unidad de venta con ID " + unidadVentaId + "."
                    );
                }
            }

            var resultado = todosLosPlatos.stream()
                    .filter(p -> id == null || id.equals(p.getId()))
                    .filter(p -> unidadVentaId == null
                            || (p.getUnidadVenta() != null && unidadVentaId.equals(p.getUnidadVenta().getId())))
                    .filter(p -> nombre == null || nombre.isBlank()
                            || (p.getNombre() != null
                            && p.getNombre().toLowerCase().contains(nombre.trim().toLowerCase())))
                    .filter(p -> precioMax == null || p.getPrecioVenta() <= precioMax)
                    .filter(p -> !Boolean.TRUE.equals(soloConStock)
                            || (p.getStockPlato() != null && p.getStockPlato() > 0))
                    .map(p -> {
                        Map<String, Object> item = new LinkedHashMap<>();
                        item.put("id", p.getId());
                        item.put("nombre", p.getNombre());
                        item.put("precioVenta", p.getPrecioVenta());
                        item.put("costoProduccion", p.getCostoProduccion());
                        item.put("stockPlato", p.getStockPlato());
                        item.put("imagenUrl", p.getImagenUrl());
                        item.put("activo", p.isActivo());
                        item.put("unidadVentaId", p.getUnidadVenta() != null ? p.getUnidadVenta().getId() : null);
                        return item;
                    })
                    .toList();

            return ResponseEntity.ok(resultado);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (NoSuchElementException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(
            summary = "POST - Alta/Creacion de Plato",
            description = "Crea un nuevo plato asociado a una unidad de venta."
    )
    @PostMapping("/platos")
    public ResponseEntity<?> crearPlato(@RequestBody PlatoAltaDTO request) {
        try {
            if (request.getNombre() == null || request.getNombre().isBlank()) {
                throw new IllegalArgumentException("El nombre del plato es obligatorio.");
            }
            if (request.getUnidadVentaId() == null) {
                throw new IllegalArgumentException("El id de la unidad de venta es obligatorio.");
            }
            if (request.getPrecioVenta() <= 0) {
                throw new IllegalArgumentException("El precio de venta debe ser mayor a cero.");
            }
            if (request.getCostoProduccion() < 0) {
                throw new IllegalArgumentException("El costo de produccion no puede ser negativo.");
            }
            if (request.getStockPlato() != null && request.getStockPlato() < 0) {
                throw new IllegalArgumentException("El stock inicial no puede ser negativo.");
            }

            UnidadVenta unidadVenta = unidadVentaService.findById(request.getUnidadVentaId())
                    .orElseThrow(() -> new RuntimeException(
                            "No existe una unidad de venta con el ID " + request.getUnidadVentaId() + "."
                    ));

            String nombreNormalizado = request.getNombre().trim();
            boolean nombreDuplicado = platoService.findByUnidadVentaId(unidadVenta.getId()).stream()
                    .anyMatch(p -> p.getNombre() != null
                            && p.getNombre().trim().equalsIgnoreCase(nombreNormalizado));

            if (nombreDuplicado) {
                throw new IllegalArgumentException(
                        "Ya existe un plato con el nombre '" + nombreNormalizado
                                + "' en la unidad de venta con ID " + unidadVenta.getId() + "."
                );
            }

            String rawImagen = request.getImagenUrl();
            String imagenNormalizada = (rawImagen == null
                    || rawImagen.isBlank()
                    || rawImagen.trim().equalsIgnoreCase("string")
                    || rawImagen.trim().equalsIgnoreCase("null"))
                    ? null
                    : rawImagen.trim();

            Plato plato = new Plato();
            plato.setNombre(nombreNormalizado);
            plato.setPrecioVenta(request.getPrecioVenta());
            plato.setCostoProduccion(request.getCostoProduccion());
            plato.setStockPlato(request.getStockPlato());
            plato.setImagenUrl(imagenNormalizada);
            plato.setActivo(true);
            plato.setUnidadVenta(unidadVenta);

            Plato guardado = platoService.insertOrUpdate(plato);

            Map<String, Object> respuesta = new LinkedHashMap<>();
            respuesta.put("mensaje", "Plato creado");
            respuesta.put("id", guardado.getId());
            respuesta.put("nombre", guardado.getNombre());
            respuesta.put("precioVenta", guardado.getPrecioVenta());
            respuesta.put("costoProduccion", guardado.getCostoProduccion());
            respuesta.put("stockPlato", guardado.getStockPlato());
            respuesta.put("imagenUrl", guardado.getImagenUrl());
            respuesta.put("activo", guardado.isActivo());
            respuesta.put("unidadVentaId", unidadVenta.getId());
            respuesta.put("createdAt", guardado.getCreatedAt());

            return ResponseEntity.status(HttpStatus.CREATED).body(respuesta);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
        }
    }
}