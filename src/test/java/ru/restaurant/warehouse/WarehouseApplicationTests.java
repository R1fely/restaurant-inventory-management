package ru.restaurant.warehouse;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class WarehouseApplicationTests {
 @Autowired MockMvc mvc;
 @Autowired JdbcTemplate db;
 @Autowired ObjectMapper mapper;

 @BeforeEach void clean(){
  db.execute("TRUNCATE TABLE stock_movements,order_items,customer_orders,dish_ingredients,dishes,stock_batches,deliveries,products RESTART IDENTITY CASCADE");
 }

 @Test void validatesProductAndCreatesProduct() throws Exception {
  mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
   .content("{\"name\":\"\",\"unit\":\"kg\",\"shelfLifeDays\":0}")).andExpect(status().isBadRequest());
  createProduct("Молоко");
  mvc.perform(get("/api/products")).andExpect(status().isOk()).andExpect(jsonPath("$[0].name").value("Молоко"));
 }

 @Test void deliveryUpdatesStockAndExpiringList() throws Exception {
  long id=createProduct("Сыр");
  deliver("D-1",id,"5",LocalDate.now().plusDays(2));
  mvc.perform(get("/api/stock")).andExpect(status().isOk()).andExpect(jsonPath("$[0].quantity").value(5.0));
  mvc.perform(get("/api/stock/expiring?withinDays=3")).andExpect(status().isOk()).andExpect(jsonPath("$[0].productName").value("Сыр"));
 }

 @Test void orderConsumesBatchesUsingFefo() throws Exception {
  long flour=createProduct("Мука");
  deliver("D-OLD",flour,"2",LocalDate.now().plusDays(3));
  deliver("D-NEW",flour,"5",LocalDate.now().plusDays(20));
  long bread=createDish("Хлеб",flour,"1");
  String body=orderJson("ORDER-1",bread,3);
  mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated());
  assertThat(db.queryForObject("SELECT quantity FROM stock_batches WHERE delivery_id=(SELECT id FROM deliveries WHERE delivery_number='D-OLD')",java.math.BigDecimal.class)).isEqualByComparingTo("0");
  assertThat(db.queryForObject("SELECT quantity FROM stock_batches WHERE delivery_id=(SELECT id FROM deliveries WHERE delivery_number='D-NEW')",java.math.BigDecimal.class)).isEqualByComparingTo("4");
  mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isConflict());
 }

 @Test void insufficientStockRollsBackOrderAndMovements() throws Exception {
  long egg=createProduct("Яйцо"); deliver("D-EGG",egg,"1",LocalDate.now().plusDays(10));
  long omelette=createDish("Омлет",egg,"2");
  mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(orderJson("ORDER-FAIL",omelette,1)))
   .andExpect(status().isConflict());
  assertThat(db.queryForObject("SELECT quantity FROM stock_batches",java.math.BigDecimal.class)).isEqualByComparingTo("1");
  assertThat(db.queryForObject("SELECT COUNT(*) FROM customer_orders",Integer.class)).isZero();
  assertThat(db.queryForObject("SELECT COUNT(*) FROM stock_movements WHERE movement_type='OUT'",Integer.class)).isZero();
 }

 @Test void concurrentOrdersCannotOversellOneUnit() throws Exception {
  long cheese=createProduct("Сыр для пиццы"); deliver("D-CHEESE",cheese,"1",LocalDate.now().plusDays(10));
  long pizza=createDish("Пицца",cheese,"1");
  String first=orderJson("CONCURRENT-1",pizza,1), second=orderJson("CONCURRENT-2",pizza,1);
  ExecutorService pool=Executors.newFixedThreadPool(2);
  CountDownLatch ready=new CountDownLatch(2), start=new CountDownLatch(1);
  try {
   Callable<Integer> a=()->submitOrder(first,ready,start);
   Callable<Integer> b=()->submitOrder(second,ready,start);
   Future<Integer> fa=pool.submit(a),fb=pool.submit(b);
   ready.await(5,TimeUnit.SECONDS); start.countDown();
   int one=fa.get(15,TimeUnit.SECONDS),two=fb.get(15,TimeUnit.SECONDS);
   assertThat(List.of(one,two)).containsExactlyInAnyOrder(201,409);
   assertThat(db.queryForObject("SELECT COALESCE(SUM(quantity),0) FROM stock_batches",java.math.BigDecimal.class)).isEqualByComparingTo("0");
   assertThat(db.queryForObject("SELECT COUNT(*) FROM customer_orders",Integer.class)).isEqualTo(1);
  } finally {pool.shutdownNow();}
 }

 @Test void stopListAndHotOffersReflectAvailableIngredients() throws Exception {
  long flour=createProduct("Мука"); long sugar=createProduct("Сахар");
  deliver("D-FLOUR",flour,"10",LocalDate.now().plusDays(2));
  long cake=createDish("Торт",flour,"1",sugar,"1");
  mvc.perform(get("/api/stop-list")).andExpect(status().isOk()).andExpect(jsonPath("$[0].dishId").value(cake));
  mvc.perform(get("/api/hot-offers")).andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
  deliver("D-SUGAR",sugar,"2",LocalDate.now().plusDays(15));
  mvc.perform(get("/api/stop-list")).andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
  mvc.perform(get("/api/hot-offers")).andExpect(status().isOk()).andExpect(jsonPath("$[0].dishId").value(cake));
 }

 private int submitOrder(String body,CountDownLatch ready,CountDownLatch start) throws Exception {
  ready.countDown(); start.await();
  return mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(body)).andReturn().getResponse().getStatus();
 }
 private long createProduct(String name) throws Exception {
  String json=mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
   .content("{\"name\":\""+name+"\",\"unit\":\"кг\",\"shelfLifeDays\":30}"))
   .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
  return mapper.readTree(json).get("id").asLong();
 }
 private void deliver(String number,long product,String quantity,LocalDate expiry) throws Exception {
  String body="{\"deliveryNumber\":\""+number+"\",\"receivedAt\":\""+LocalDate.now()+"\",\"items\":[{\"productId\":"+product+",\"quantity\":"+quantity+",\"expiresAt\":\""+expiry+"\"}]}";
  mvc.perform(post("/api/deliveries").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated());
 }
 private long createDish(String name,long p1,String q1) throws Exception {return createDish(name,p1,q1,-1,null);}
 private long createDish(String name,long p1,String q1,long p2,String q2) throws Exception {
  String parts=p2<0?"[{\"productId\":"+p1+",\"quantity\":"+q1+"}]":"[{\"productId\":"+p1+",\"quantity\":"+q1+"},{\"productId\":"+p2+",\"quantity\":"+q2+"}]";
  String json=mvc.perform(post("/api/dishes").contentType(MediaType.APPLICATION_JSON)
   .content("{\"name\":\""+name+"\",\"ingredients\":"+parts+"}"))
   .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
  JsonNode node=mapper.readTree(json); return node.get("id").asLong();
 }
 private String orderJson(String number,long dish,int quantity){
  return "{\"externalNumber\":\""+number+"\",\"items\":[{\"dishId\":"+dish+",\"quantity\":"+quantity+"}]}";
 }
}
