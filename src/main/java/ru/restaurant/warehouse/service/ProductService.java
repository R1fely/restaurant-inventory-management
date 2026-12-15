package ru.restaurant.warehouse.service;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.restaurant.warehouse.api.ApiDtos.*;
import ru.restaurant.warehouse.entity.Product;
import ru.restaurant.warehouse.repository.ProductRepository;
import java.util.*;
import static org.springframework.http.HttpStatus.CONFLICT;
@Service
public class ProductService {
 private final ProductRepository products;
 public ProductService(ProductRepository products){this.products=products;}
 @Transactional public ProductResponse create(ProductRequest request){
  if(products.existsByNameIgnoreCase(request.name())) throw new ResponseStatusException(CONFLICT,"Продукт с таким названием уже существует");
  Product p=products.save(new Product(request.name().trim(),request.unit().trim(),request.shelfLifeDays()));
  return response(p);
 }
 @Transactional(readOnly=true) public List<ProductResponse> findAll(){
  return products.findAll().stream().sorted(Comparator.comparing(p->p.name)).map(this::response).toList();
 }
 private ProductResponse response(Product p){return new ProductResponse(p.id,p.name,p.unit,p.shelfLifeDays);}
}