package com.example.demo.controllers;

import java.net.URI;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.dto.CategoriaRequest;
import com.example.demo.dto.CategoriaResponse;
import com.example.demo.model.Department;
import com.example.demo.model.Producto;
import com.example.demo.repo.categoriaRepo;
import com.example.demo.repo.productoRepo;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;

@RestController
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "bearerAuth")
@Validated
@Tag(name = "Categorías", description = "Operaciones para consultar y administrar categorías")
public class CategoriaController {

@Autowired
categoriaRepo repo;

@Autowired
productoRepo repoProducto;

@GetMapping("categorias")
@PreAuthorize("permitAll()")
@SecurityRequirements
  @Operation(summary = "Listar categorías")
  public ResponseEntity<List<CategoriaResponse>> findAllcategoria() {
    List<CategoriaResponse> response = repo.findAll().stream()
        .map(CategoriaResponse::from)
        .toList();
    return ResponseEntity.ok(response);
  }

@PostMapping("categoria")
  @Operation(summary = "Crear categoría")
  public ResponseEntity<CategoriaResponse> addcategoria(@Valid @RequestBody CategoriaRequest request) {
    Department saved = repo.save(request.toEntity());
    URI location = URI.create("/categoria/" + saved.getId());
    return ResponseEntity.created(location).body(CategoriaResponse.from(saved));
  }

  @PostMapping("addProductoCategoria/{productId}/{categoriaId}")
  @Operation(summary = "Asociar un producto con una categoría")
  public ResponseEntity<CategoriaResponse> addProductoCategoria(
      @PathVariable String productId,
      @PathVariable String categoriaId) {
    Optional<Producto> p = repoProducto.findById(productId);
    Optional<Department> d = repo.findById(categoriaId);
        
    if (p.isEmpty() || d.isEmpty()) {
      return ResponseEntity.notFound().build();
    }

    d.get().getProductos().add(p.get());
    return ResponseEntity.ok(CategoriaResponse.from(repo.save(d.get())));
  }

  @GetMapping("categoria/producto/{productId}")
  @PreAuthorize("permitAll()")
  @SecurityRequirements
  @Operation(summary = "Listar categorías asociadas a un producto")
  public ResponseEntity<Set<CategoriaResponse>> getDepartmentsByProduct(@PathVariable String productId) {
    return repoProducto.findById(productId)
        .map(producto -> producto.getDeparments().stream()
            .map(CategoriaResponse::from)
            .collect(Collectors.toSet()))
        .map(set -> ResponseEntity.ok(set))
        .orElseGet(() -> ResponseEntity.notFound().build());
  }

@GetMapping("categoria/{id}")
@PreAuthorize("permitAll()")
@SecurityRequirements
  @Operation(summary = "Buscar categoría por ID")
  public ResponseEntity<CategoriaResponse> getById(@PathVariable String id) {
    return repo.findById(id)
        .map(categoria -> ResponseEntity.ok(CategoriaResponse.from(categoria)))
        .orElseGet(() -> ResponseEntity.notFound().build());
}

@PutMapping("categoria/{id}")
  @Operation(summary = "Reemplazar categoría")
  public ResponseEntity<CategoriaResponse> putDepartment(
      @PathVariable String id,
      @Valid @RequestBody CategoriaRequest request) {
    return repo.findById(id)
        .map(categoria -> {
          request.updateEntity(categoria);
          return ResponseEntity.ok(CategoriaResponse.from(repo.save(categoria)));
        })
        .orElseGet(() -> ResponseEntity.notFound().build());
}

@DeleteMapping("categoria/{id}")
  @Operation(summary = "Eliminar categoría")
  public ResponseEntity<Void> deleteDeparment(@PathVariable String id) {
    if (!repo.existsById(id)) {
      return ResponseEntity.notFound().build();
    }
    repo.deleteById(id);
    return ResponseEntity.noContent().build();
}
}