package ru.restaurant.warehouse.controller;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.restaurant.warehouse.api.ApiDtos.*;
import ru.restaurant.warehouse.service.WarehouseService;
import java.util.List;
@RestController @RequestMapping("/api/products")
public class ProductController {
 private final WarehouseService service;
 public ProductController(WarehouseService service){this.service=service;}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) public ProductResponse create(@Valid @RequestBody ProductRequest request){return service.createProduct(request);}
 @GetMapping public List<ProductResponse> list(){return service.products();}
}