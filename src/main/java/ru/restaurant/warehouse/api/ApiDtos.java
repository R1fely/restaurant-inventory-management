package ru.restaurant.warehouse.api;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Instant;
import java.util.List;
public final class ApiDtos {
 private ApiDtos() {}
 public record ProductRequest(@NotBlank String name,@NotBlank String unit,@NotNull @Positive Integer shelfLifeDays) {}
 public record ProductResponse(Long id,String name,String unit,Integer shelfLifeDays) {}
 public record DeliveryItem(@NotNull @Positive Long productId,@NotNull @Positive BigDecimal quantity,LocalDate expiresAt) {}
 public record DeliveryRequest(@NotBlank String deliveryNumber,@NotNull LocalDate receivedAt,@NotEmpty List<@Valid DeliveryItem> items) {}
 public record DeliveryResponse(Long id,String deliveryNumber,int itemsCreated) {}
 public record Ingredient(@NotNull @Positive Long productId,@NotNull @Positive BigDecimal quantity) {}
 public record DishRequest(@NotBlank String name,@NotEmpty List<@Valid Ingredient> ingredients) {}
 public record DishResponse(Long id,String name,int ingredientsCount) {}
 public record OrderLine(@NotNull @Positive Long dishId,@NotNull @Positive Integer quantity) {}
 public record OrderRequest(@NotBlank String externalNumber,@NotEmpty List<@Valid OrderLine> items) {}
 public record OrderResponse(Long id,String externalNumber,String status,String message) {}
 public record StockRow(Long productId,String productName,String unit,BigDecimal quantity,LocalDate nearestExpiry) {}
 public record StopListRow(Long dishId,String dishName,String reason) {}
 public record ExpiringBatch(Long batchId,String productName,BigDecimal quantity,LocalDate expiresAt,long daysLeft) {}
 public record HotOffer(Long dishId,String dishName,int priority,String reason) {}
 public record MovementRow(Long id,Long productId,String productName,BigDecimal quantity,String movementType,String reference,Instant createdAt) {}
}