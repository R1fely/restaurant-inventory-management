package ru.restaurant.warehouse.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
@Entity @Table(name="dish_ingredients",uniqueConstraints=@UniqueConstraint(columnNames={"dish_id","product_id"}))
public class DishIngredient {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="dish_id") public Dish dish;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="product_id") public Product product;
 @Column(nullable=false,precision=14,scale=3) public BigDecimal quantity;
 protected DishIngredient() {}
 public DishIngredient(Dish dish,Product product,BigDecimal quantity){this.dish=dish;this.product=product;this.quantity=quantity;}
}