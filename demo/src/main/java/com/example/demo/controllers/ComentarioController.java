package com.example.demo.controllers;

import java.net.URI;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.model.Comment;
import com.example.demo.model.Producto;
import com.example.demo.repo.comentarioRepo;
import com.example.demo.repo.productoRepo;
import com.example.demo.dto.ComentarioRequest;
import com.example.demo.dto.ComentarioResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;

@RestController
@PreAuthorize("hasAnyRole('USER', 'ADMIN')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Comentarios", description = "Operaciones para consultar y administrar comentarios")
public class ComentarioController {

@Autowired
comentarioRepo repo;

@Autowired
productoRepo repoProducto;

@GetMapping("comentarios")
@PreAuthorize("permitAll()")
@SecurityRequirements
  @Operation(summary = "Listar comentarios")
  public ResponseEntity<List<ComentarioResponse>> findAllcomentarios() {
    return ResponseEntity.ok(this.repo.findAll().stream().map(ComentarioResponse::from).toList());
  }

@PostMapping("comentario")
  @Operation(summary = "Crear comentario")
  public ResponseEntity<ComentarioResponse> addcomentario(@Valid @RequestBody ComentarioRequest request) {
    Comment saved = repo.save(request.toEntity());
    URI location = URI.create("/comentario/" + saved.getId());
    return ResponseEntity.created(location).body(ComentarioResponse.from(saved));
  }

  @PostMapping("comentario/{productId}")
  @Operation(summary = "Crear comentario para un producto")
  public ResponseEntity<ComentarioResponse> addComentarioProducto(
      @Valid @RequestBody ComentarioRequest request,
      @PathVariable String productId) {
    Optional<Producto> p = repoProducto.findById(productId);
    if (p.isEmpty()) {
      return ResponseEntity.notFound().build();
    }
      Comment comentario = request.toEntity();
    comentario.setProducto(p.get());
    Comment saved = repo.save(comentario);
    URI location = URI.create("/comentario/" + saved.getId());
    return ResponseEntity.created(location).body(ComentarioResponse.from(saved));
    }

  @GetMapping("comentarios/{productId}")
  @PreAuthorize("permitAll()")
  @SecurityRequirements
  @Operation(summary = "Listar comentarios de un producto")
  public ResponseEntity<Set<ComentarioResponse>> getCommentsByProduct(@PathVariable String productId) {
    Optional<Producto> p = repoProducto.findById(productId);
    if (p.isPresent()) {
      return ResponseEntity.ok(p.get().getComentarios().stream().map(ComentarioResponse::from).collect(Collectors.toSet()));
    }
    return ResponseEntity.notFound().build();
  }

@GetMapping("comentario/{id}")
@PreAuthorize("permitAll()")
@SecurityRequirements
  @Operation(summary = "Buscar comentario por ID")
  public ResponseEntity<ComentarioResponse> getById(@PathVariable String id) {
    return repo.findById(id)
        .map(value -> ResponseEntity.ok(ComentarioResponse.from(value)))
        .orElseGet(() -> ResponseEntity.notFound().build());
}

@PutMapping("comentario/{id}")
  @Operation(summary = "Reemplazar comentario")
  public ResponseEntity<ComentarioResponse> putComentario(
      @PathVariable String id,
      @Valid @RequestBody ComentarioRequest request) {
    return repo.findById(id)
        .map(value -> {
          request.updateEntity(value);
          return ResponseEntity.ok(ComentarioResponse.from(repo.save(value)));
        })
        .orElseGet(() -> ResponseEntity.notFound().build());
}

@DeleteMapping("comentario/{id}")
  @Operation(summary = "Eliminar comentario")
  public ResponseEntity<Void> deleteComentario(@PathVariable String id) {
    if (!repo.existsById(id)) {
      return ResponseEntity.notFound().build();
    }
    repo.deleteById(id);
    return ResponseEntity.noContent().build();
}
}
