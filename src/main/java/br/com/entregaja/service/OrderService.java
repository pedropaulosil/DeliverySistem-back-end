package br.com.entregaja.service;

import br.com.entregaja.dto.OrderRequest;
import br.com.entregaja.model.*;
import br.com.entregaja.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.*;

@Service
public class OrderService {
 private final ProductRepository products; private final CustomerOrderRepository orders;
 public OrderService(ProductRepository products,CustomerOrderRepository orders){this.products=products;this.orders=orders;}
 @Transactional public CustomerOrder create(OrderRequest request){
  Map<Long,Integer> quantities=new LinkedHashMap<>();
  request.items().forEach(i->quantities.merge(i.productId(),i.quantity(),Integer::sum));
  List<Product> selected=new ArrayList<>();
  for(var entry:quantities.entrySet()){
   Product p=products.findById(entry.getKey()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Produto não encontrado: "+entry.getKey()));
   if(!p.isAvailable() || p.getStock()<entry.getValue()) throw new ResponseStatusException(HttpStatus.CONFLICT,"Produto sem estoque suficiente: "+p.getName());
   selected.add(p);
  }
  Set<Long> storeIds=new HashSet<>(); selected.forEach(p->storeIds.add(p.getStore().getId()));
  if(storeIds.size()!=1) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Um pedido deve conter produtos de uma única loja.");
  Store store=selected.get(0).getStore();
  BigDecimal subtotal=BigDecimal.ZERO;
  CustomerOrder order=new CustomerOrder(); order.setCustomerName(request.customerName()); order.setCustomerEmail(request.customerEmail()); order.setDeliveryAddress(request.deliveryAddress());
  for(Product p:selected){int qty=quantities.get(p.getId()); subtotal=subtotal.add(p.getPrice().multiply(BigDecimal.valueOf(qty))); p.setStock(p.getStock()-qty); if(p.getStock()==0)p.setAvailable(false); order.addItem(new OrderItem(p,store,qty,p.getPrice()));}
  BigDecimal fee=store.getDeliveryFee(); order.setSubtotal(subtotal); order.setDeliveryFee(fee); order.setTotal(subtotal.add(fee));
  return orders.save(order);
 }
}
