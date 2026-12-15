package ru.restaurant.warehouse.entity;
import jakarta.persistence.*;
import java.time.*;
@Entity @Table(name="deliveries")
public class Delivery {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(name="delivery_number",nullable=false,unique=true,length=80) public String deliveryNumber;
 @Column(name="received_at",nullable=false) public LocalDate receivedAt;
 @Column(name="created_at",insertable=false,updatable=false) public Instant createdAt;
 protected Delivery() {}
 public Delivery(String number,LocalDate receivedAt){this.deliveryNumber=number;this.receivedAt=receivedAt;}
}