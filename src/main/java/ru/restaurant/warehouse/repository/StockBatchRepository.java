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
 @Query("select b from StockBatch b join fetch b.product where b.quantity>0 and b.expiresAt>=:today")
 List<StockBatch> findAllAvailable(@Param("today") LocalDate today);
 @Query("select b from StockBatch b join fetch b.product where b.quantity>0 and b.expiresAt between :today and :until order by b.expiresAt")
 List<StockBatch> findExpiring(@Param("today") LocalDate today,@Param("until") LocalDate until);
}