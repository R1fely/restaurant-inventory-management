package ru.restaurant.warehouse.controller;
import org.springframework.web.bind.annotation.*;
import ru.restaurant.warehouse.api.ApiDtos.*;
import ru.restaurant.warehouse.service.WarehouseService;
import java.util.List;
@RestController @RequestMapping("/api")
public class StockController {
 private final WarehouseService service;
 public StockController(WarehouseService service){this.service=service;}
 @GetMapping("/stock") public List<StockRow> stock(){return service.stock();}
 @GetMapping("/stock/expiring") public List<ExpiringBatch> expiring(@RequestParam(defaultValue="7") int withinDays){return service.expiring(withinDays);}
 @GetMapping("/stop-list") public List<StopListRow> stopList(){return service.stopList();}
 @GetMapping("/hot-offers") public List<HotOffer> hotOffers(){return service.hotOffers();}
 @GetMapping("/stock/movements") public List<MovementRow> movements(){return service.movements();}
}