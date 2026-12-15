package ru.restaurant.warehouse.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
@Entity @Table(name="stock_movements")
public class StockMovement {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="product_id") public Product product;
 @Column(nullable=false,precision=14,scale=3) public BigDecimal quantity;
 @Column(name="movement_type",nullable=false,length=12) public String movementType;
 @Column(length=120) public String reference;
 @Column(name="created_at",insertable=false,updatable=false) public Instant createdAt;
 protected StockMovement() {}
 public StockMovement(Product product,BigDecimal quantity,String movementType,String reference){this.product=product;this.quantity=quantity;this.movementType=movementType;this.reference=reference;}
}