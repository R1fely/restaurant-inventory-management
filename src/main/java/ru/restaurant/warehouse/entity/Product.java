package ru.restaurant.warehouse.entity;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="products")
public class Product {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false,unique=true,length=160) public String name;
 @Column(nullable=false,length=30) public String unit;
 @Column(name="shelf_life_days",nullable=false) public Integer shelfLifeDays;
 @Column(name="created_at",insertable=false,updatable=false) public Instant createdAt;
 protected Product() {}
 public Product(String name,String unit,Integer shelfLifeDays){this.name=name;this.unit=unit;this.shelfLifeDays=shelfLifeDays;}
}