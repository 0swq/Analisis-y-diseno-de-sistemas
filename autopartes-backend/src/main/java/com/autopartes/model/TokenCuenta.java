package com.autopartes.model;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;
@Entity @Getter @Setter
public class TokenCuenta {
 @Id private String hash;
 @Column(nullable=false) private UUID usuarioId;
 @Column(nullable=false) private String tipo;
 private LocalDateTime creado;
 private LocalDateTime vence;
 private boolean usado;
 private String correoDestino;
}
