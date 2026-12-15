package ru.restaurant.warehouse.entity;
import jakarta.persistence.*;
@Entity @Table(name="order_items")
public class OrderItem {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="order_id") public CustomerOrder order;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="dish_id") public Dish dish;
 @Column(nullable=false) public Integer quantity;
 protected OrderItem() {}
 public OrderItem(CustomerOrder order,Dish dish,Integer quantity){this.order=order;this.dish=dish;this.quantity=quantity;}
}