package ru.restaurant.warehouse.repository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import ru.restaurant.warehouse.entity.StockBatch;
import java.time.LocalDate;
import java.util.List;
public interface StockBatchRepository extends JpaRepository<StockBatch,Long> {
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select b from StockBatch b where b.product.id=:productId and b.quantity>0 and b.expiresAt>=:today order by b.expiresAt,b.receivedAt,b.id")
 List<StockBatch> findAvailableForUpdate(@Param("productId") Long productId,@Param("today") LocalDate today);
 List<StockBatch> findByQuantityGreaterThanAndExpiresAtBetweenOrderByExpiresAtAsc(java.math.BigDecimal quantity,LocalDate from,LocalDate to);
}