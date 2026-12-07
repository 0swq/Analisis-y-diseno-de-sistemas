package com.autopartes.repository;
import com.autopartes.model.TokenCuenta;
import org.springframework.data.jpa.repository.*;
import java.time.LocalDateTime;
import java.util.*;
public interface TokenCuentaRepository extends JpaRepository<TokenCuenta,String>{
 @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
 @Query("select t from TokenCuenta t where t.hash=:hash") Optional<TokenCuenta> bloquear(@org.springframework.data.repository.query.Param("hash") String hash);
 long countByUsuarioIdAndCreadoAfter(UUID usuarioId,LocalDateTime desde);
 List<TokenCuenta> findByUsuarioIdAndTipoAndUsadoFalse(UUID usuarioId,String tipo);
}
