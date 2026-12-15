package ru.restaurant.warehouse.entity;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;
@Entity @Table(name="dishes")
public class Dish {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false,unique=true,length=160) public String name;
 @Column(name="created_at",insertable=false,updatable=false) public Instant createdAt;
 @OneToMany(mappedBy="dish",cascade=CascadeType.ALL,orphanRemoval=true) public List<DishIngredient> ingredients=new ArrayList<>();
 protected Dish() {}
 public Dish(String name){this.name=name;}
}