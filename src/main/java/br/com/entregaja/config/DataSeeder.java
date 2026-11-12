package br.com.entregaja.config;

import br.com.entregaja.model.*;
import br.com.entregaja.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.math.BigDecimal;

@Configuration
public class DataSeeder {
 @Bean CommandLineRunner seed(CategoryRepository categories,StoreRepository stores,ProductRepository products){return args->{
  if(categories.count()>0)return;
  Category food=new Category("Restaurantes","🍔"),market=new Category("Mercados","🛒"),pharmacy=new Category("Farmácias","💊"),coffee=new Category("Cafés","☕"),convenience=new Category("Conveniência","🧃");
  categories.save(food);categories.save(market);categories.save(pharmacy);categories.save(coffee);categories.save(convenience);
  Store burger=new Store("Burguer da Vila","Hambúrgueres artesanais e acompanhamentos","https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=900",new BigDecimal("5.90"),35,4.8,food);
  Store pizza=new Store("Forno & Massa","Pizzas e massas preparadas na hora","https://images.unsplash.com/photo-1513104890138-7c749659a591?w=900",new BigDecimal("7.50"),45,4.7,food);
  Store marketStore=new Store("Mercadinho Central","Itens essenciais para o dia a dia","https://images.unsplash.com/photo-1542838132-92c53300491e?w=900",new BigDecimal("4.50"),25,4.6,market);
  Store pharmacyStore=new Store("Bem-Estar Farmácia","Cuidados pessoais e itens de higiene","https://images.unsplash.com/photo-1601600576337-c1d8a0d1373c?w=900",new BigDecimal("6.00"),30,4.8,pharmacy);
  Store cafeStore=new Store("Café do Pátio","Cafés, doces e pães fresquinhos","https://images.unsplash.com/photo-1445116572660-236099ec97a0?w=900",new BigDecimal("4.90"),20,4.9,coffee);
  stores.save(burger);stores.save(pizza);stores.save(marketStore);stores.save(pharmacyStore);stores.save(cafeStore);
  products.save(new Product("Clássico da Casa","Pão brioche, hambúrguer, queijo e molho especial",new BigDecimal("29.90"),"https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=600",40,burger));
  products.save(new Product("Batata crocante","Porção individual de batatas",new BigDecimal("14.90"),"https://images.unsplash.com/photo-1573080496219-bb080dd4f877?w=600",50,burger));
  products.save(new Product("Pizza Margherita","Molho de tomate, muçarela e manjericão",new BigDecimal("42.90"),"https://images.unsplash.com/photo-1574071318508-1cdbab80d002?w=600",25,pizza));
  products.save(new Product("Tomate italiano","Tomates frescos selecionados - 500g",new BigDecimal("8.49"),"https://images.unsplash.com/photo-1546094096-0df4bcaaa337?w=600",60,marketStore));
  products.save(new Product("Kit higiene","Sabonete, creme dental e escova",new BigDecimal("24.90"),"https://images.unsplash.com/photo-1608248543803-ba4f8c70ae0b?w=600",20,pharmacyStore));
  products.save(new Product("Cappuccino","Cappuccino cremoso 300ml",new BigDecimal("12.90"),"https://images.unsplash.com/photo-1570968915860-54d5c301fa9f?w=600",35,cafeStore));
  products.save(new Product("Brownie","Brownie de chocolate",new BigDecimal("9.90"),"https://images.unsplash.com/photo-1606313564200-e75d5e30476c?w=600",30,cafeStore));
 };}
}
