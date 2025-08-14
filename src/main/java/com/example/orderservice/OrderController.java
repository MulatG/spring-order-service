package com.example.orderservice;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/orders")
public class OrderController {
    private Map<Long, Order> orders = new HashMap<>();

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private DiscoveryClient discoveryClient;

    @Operation(summary = "Create a new order", description = "Creates an order after validating customer and inventory")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Order created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid customer or insufficient stock")
    })
    @PostMapping
    public Order createOrder(@RequestBody Order order) {
        ServiceInstance customerInstance = discoveryClient.getInstances("customer-service").get(0);
        String customerUrl = customerInstance.getUri() + "/customers/" + order.getCustomerId();
        Customer customer = restTemplate.getForObject(customerUrl, Customer.class);

        ServiceInstance inventoryInstance = discoveryClient.getInstances("inventory-service").get(0);
        String inventoryUrl = inventoryInstance.getUri() + "/inventory/" + order.getProduct();
        Inventory inventory = restTemplate.getForObject(inventoryUrl, Inventory.class);

        if (customer != null && inventory != null && inventory.getStock() > 0) {
            orders.put(order.getId(), order);
            return order;
        } else {
            throw new RuntimeException("Invalid customer or insufficient stock");
        }
    }

    @Operation(summary = "Get an order by ID", description = "Retrieves an order by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Order found"),
            @ApiResponse(responseCode = "404", description = "Order not found")
    })
    @GetMapping("/{id}")
    public Order getOrder(@PathVariable Long id) {
        return orders.get(id);
    }

    /**
     * @DB
     * */
    @Autowired
    private OrderRepository orderRepository;



    @Operation(summary = "Create a new order", description = "Creates an order after validating customer and inventory")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Order created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid customer or insufficient stock")
    })
    @PostMapping("/on-db")
    public ResponseEntity<OrderDB> createOrderDb(@RequestBody OrderDB order) {

        ServiceInstance customerInstance = discoveryClient.getInstances("customer-service").get(0);
        String customerUrl = customerInstance.getUri() + "/customers/on-db/" + order.getCustomerId();

        // Validate customer
        Customer customer = restTemplate.getForObject(customerUrl, Customer.class);
        if (customer == null) {
            throw new RuntimeException("Invalid customer");
        }

        ServiceInstance inventoryInstance = discoveryClient.getInstances("inventory-service").get(0);
        String inventoryUrl = inventoryInstance.getUri() + "/inventory/from-db/" + order.getProduct();
        // Validate inventory
        Inventory inventory = restTemplate.getForObject(inventoryUrl, Inventory.class);
        if (inventory == null || inventory.getStock() <= 0) {
            throw new RuntimeException("Insufficient stock");
        }

        /*
        // Update inventory (decrease stock by 2)
        String updateInventoryUrl = inventoryInstance.getUri() + "/inventory/from-db/" + order.getProduct() + "/decrease/2";
        restTemplate.put(updateInventoryUrl, null);
        */

        return ResponseEntity.ok(orderRepository.save(order));
    }


    @PostMapping("/on-db-stock")
    public ResponseEntity<OrderDB> createOrderDbAndUpdateSTock(@RequestBody OrderDB order) {
        // Validate customer
        ServiceInstance customerInstance = discoveryClient.getInstances("customer-service").get(0);
        String customerUrl = customerInstance.getUri() + "/customers/on-db/" + order.getCustomerId();
        Customer customer = restTemplate.getForObject(customerUrl, Customer.class);
        if (customer == null) {
            throw new RuntimeException("Invalid customer");
        }

        // Get and validate inventory
        ServiceInstance inventoryInstance = discoveryClient.getInstances("inventory-service").get(0);
        String inventoryUrl = inventoryInstance.getUri() + "/inventory/from-db/" + order.getProduct();
        InventoryDB inventory = restTemplate.getForObject(inventoryUrl, InventoryDB.class);

        if (inventory == null || inventory.getStock() < 2) {
            throw new RuntimeException("Insufficient stock");
        }

        // Update inventory - decrease stock by 2
        inventory.setStock(inventory.getStock() - 2); // Modify the stock

        String updateInventoryUrl = inventoryInstance.getUri() + "/inventory/from-db/update";
        restTemplate.put(updateInventoryUrl, inventory); // Pass the full Inventory object

        // Save order
        return ResponseEntity.ok(orderRepository.save(order));
    }

    @Operation(summary = "Get an order by ID", description = "Retrieves an order by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Order found"),
            @ApiResponse(responseCode = "404", description = "Order not found")
    })
    @GetMapping("/from-db/{id}")
    public ResponseEntity<OrderDB> getOrderDb(@PathVariable Long id) {
        return orderRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}