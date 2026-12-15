package ru.restaurant.warehouse.entity;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="customer_orders")
public class CustomerOrder {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(name="external_number",nullable=false,unique=true,length=80) public String externalNumber;
 @Column(nullable=false,length=30) public String status;
 @Column(name="created_at",insertable=false,updatable=false) public Instant createdAt;
 protected CustomerOrder() {}
 public CustomerOrder(String externalNumber,String status){this.externalNumber=externalNumber;this.status=status;}
}