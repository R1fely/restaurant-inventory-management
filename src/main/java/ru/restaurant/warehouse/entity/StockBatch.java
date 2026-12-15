package ru.restaurant.warehouse.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
@Entity @Table(name="stock_batches",indexes=@Index(name="idx_stock_batches_fefo",columnList="product_id,expires_at,received_at,id"))
public class StockBatch {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="delivery_id") public Delivery delivery;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="product_id") public Product product;
 @Column(nullable=false,precision=14,scale=3) public BigDecimal quantity;
 @Column(name="received_at",nullable=false) public LocalDate receivedAt;
 @Column(name="expires_at",nullable=false) public LocalDate expiresAt;
 @Version @Column(nullable=false) public Long version;
 @Column(name="created_at",insertable=false,updatable=false) public Instant createdAt;
 protected StockBatch() {}
 public StockBatch(Delivery delivery,Product product,BigDecimal quantity,LocalDate receivedAt,LocalDate expiresAt){this.delivery=delivery;this.product=product;this.quantity=quantity;this.receivedAt=receivedAt;this.expiresAt=expiresAt;}
}