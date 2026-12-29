package ru.yandex.practicum.order.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.yandex.practicum.order.dto.CreateOrderRequest;
import ru.yandex.practicum.order.dto.OrderDto;
import ru.yandex.practicum.order.dto.OrderItemDto;
import ru.yandex.practicum.order.dto.OrderItemRequest;
import ru.yandex.practicum.order.exception.NotFoundException;
import ru.yandex.practicum.order.service.OrderService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
public class OrderControllerTest {
    private static final String API_PREFIX = "/api/orders";
    private static final Long ORDER_ID = 1L;
    private static final Long PRODUCT_ID = 100L;
    private static final String CUSTOMER_NAME = "Customer Name";
    private static final String CUSTOMER_EMAIL = "customer@example.com";
    private static final String STATUS = "CREATED";
    private static final String STATUS_DETAILS = "Заказ создан";
    private static final BigDecimal ITEM_PRICE = new BigDecimal("50.00");
    private static final BigDecimal TOTAL_PRICE = new BigDecimal("100.00");
    private static final Integer QUANTITY = 2;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private OrderService orderService;

    @Test
    public void testFindAll() throws Exception {
        when(orderService.findAll()).thenReturn(List.of(createOrderDto()));

        mockMvc.perform(get(API_PREFIX))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        jsonPath("$[0].id").value(ORDER_ID),
                        jsonPath("$[0].customerName").value(CUSTOMER_NAME),
                        jsonPath("$[0].totalPrice").value(TOTAL_PRICE.intValue())
                );

        verify(orderService).findAll();
        verifyNoMoreInteractions(orderService);
    }

    @Test
    public void testFindAllEmpty() throws Exception {
        when(orderService.findAll()).thenReturn(List.of());

        mockMvc.perform(get(API_PREFIX))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(0)
                );

        verify(orderService).findAll();
        verifyNoMoreInteractions(orderService);
    }

    @Test
    public void testFindByIdWithCorrectParam() throws Exception {
        when(orderService.findById(eq(ORDER_ID))).thenReturn(createOrderDto());

        mockMvc.perform(get(API_PREFIX + "/" + ORDER_ID))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.id").value(ORDER_ID),
                        jsonPath("$.customerEmail").value(CUSTOMER_EMAIL),
                        jsonPath("$.items.length()").value(1)
                );

        verify(orderService).findById(eq(ORDER_ID));
        verifyNoMoreInteractions(orderService);
    }

    @Test
    public void testFindByIdNotFound() throws Exception {
        when(orderService.findById(eq(ORDER_ID))).thenThrow(new NotFoundException(""));

        mockMvc.perform(get(API_PREFIX + "/" + ORDER_ID))
                .andExpectAll(status().isNotFound());

        verify(orderService).findById(eq(ORDER_ID));
        verifyNoMoreInteractions(orderService);
    }

    @Test
    public void testFindByIdWithWrongParam() throws Exception {
        mockMvc.perform(get(API_PREFIX + "/aaaa"))
                .andExpectAll(status().isInternalServerError());

        verifyNoInteractions(orderService);
    }

    @Test
    public void testFindByEmailWithCorrectParam() throws Exception {
        when(orderService.findByEmail(eq(CUSTOMER_EMAIL))).thenReturn(List.of(createOrderDto()));

        mockMvc.perform(get(API_PREFIX + "/by-email").param("email", CUSTOMER_EMAIL))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        jsonPath("$[0].id").value(ORDER_ID)
                );

        verify(orderService).findByEmail(eq(CUSTOMER_EMAIL));
        verifyNoMoreInteractions(orderService);
    }

    @Test
    public void testFindByEmailWithMultipleOrders() throws Exception {
        OrderDto second = OrderDto.builder()
                .id(ORDER_ID + 1)
                .customerName(CUSTOMER_NAME)
                .customerEmail(CUSTOMER_EMAIL)
                .status(STATUS)
                .statusDetails(STATUS_DETAILS)
                .totalPrice(TOTAL_PRICE)
                .createdAt(LocalDateTime.now())
                .items(List.of(createOrderItemDto()))
                .build();
        when(orderService.findByEmail(eq(CUSTOMER_EMAIL)))
                .thenReturn(List.of(createOrderDto(), second));

        mockMvc.perform(get(API_PREFIX + "/by-email").param("email", CUSTOMER_EMAIL))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(2)
                );

        verify(orderService).findByEmail(eq(CUSTOMER_EMAIL));
        verifyNoMoreInteractions(orderService);
    }

    @Test
    public void testFindByEmailWithInvalidEmail() throws Exception {
        mockMvc.perform(get(API_PREFIX + "/by-email").param("email", "not-an-email"))
                .andExpectAll(status().isInternalServerError());

        verifyNoInteractions(orderService);
    }

    @Test
    public void testFindByEmailWithoutParam() throws Exception {
        mockMvc.perform(get(API_PREFIX + "/by-email"))
                .andExpectAll(status().isInternalServerError());

        verifyNoInteractions(orderService);
    }

    @Test
    public void testCreateWithCorrectFields() throws Exception {
        when(orderService.create(any(CreateOrderRequest.class))).thenReturn(createOrderDto());

        mockMvc.perform(post(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createCreateRequest())))
                .andExpectAll(
                        status().isCreated(),
                        jsonPath("$.id").value(ORDER_ID),
                        jsonPath("$.customerName").value(CUSTOMER_NAME)
                );

        verify(orderService).create(any(CreateOrderRequest.class));
        verifyNoMoreInteractions(orderService);
    }

    @Test
    public void testCreateWithBlankCustomerName() throws Exception {
        CreateOrderRequest request = new CreateOrderRequest(
                "", CUSTOMER_EMAIL, List.of(createItemRequest()));

        mockMvc.perform(post(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(orderService);
    }

    @Test
    public void testCreateWithInvalidEmail() throws Exception {
        CreateOrderRequest request = new CreateOrderRequest(
                CUSTOMER_NAME, "invalid-email", List.of(createItemRequest()));

        mockMvc.perform(post(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(orderService);
    }

    @Test
    public void testCreateWithEmptyItems() throws Exception {
        CreateOrderRequest request = new CreateOrderRequest(
                CUSTOMER_NAME, CUSTOMER_EMAIL, List.of());

        mockMvc.perform(post(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(orderService);
    }

    @Test
    public void testCreateWithInvalidItem() throws Exception {
        OrderItemRequest item = new OrderItemRequest(null, "Product", 1, ITEM_PRICE);
        CreateOrderRequest request = new CreateOrderRequest(
                CUSTOMER_NAME, CUSTOMER_EMAIL, List.of(item));

        mockMvc.perform(post(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(orderService);
    }

    @Test
    public void testCreateWithZeroItemQuantity() throws Exception {
        OrderItemRequest item = new OrderItemRequest(PRODUCT_ID, "Product", 0, ITEM_PRICE);
        CreateOrderRequest request = new CreateOrderRequest(
                CUSTOMER_NAME, CUSTOMER_EMAIL, List.of(item));

        mockMvc.perform(post(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(orderService);
    }

    @Test
    public void testCreateWithPriceTooSmall() throws Exception {
        OrderItemRequest item = new OrderItemRequest(
                PRODUCT_ID, "Product", 1, new BigDecimal("0.00"));
        CreateOrderRequest request = new CreateOrderRequest(
                CUSTOMER_NAME, CUSTOMER_EMAIL, List.of(item));

        mockMvc.perform(post(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(orderService);
    }

    private OrderDto createOrderDto() {
        return OrderDto.builder()
                .id(ORDER_ID)
                .customerName(CUSTOMER_NAME)
                .customerEmail(CUSTOMER_EMAIL)
                .status(STATUS)
                .statusDetails(STATUS_DETAILS)
                .totalPrice(TOTAL_PRICE)
                .createdAt(LocalDateTime.now())
                .items(List.of(createOrderItemDto()))
                .build();
    }

    private OrderItemDto createOrderItemDto() {
        return OrderItemDto.builder()
                .id(1L)
                .productId(PRODUCT_ID)
                .productName("Product")
                .quantity(QUANTITY)
                .price(ITEM_PRICE)
                .build();
    }

    private CreateOrderRequest createCreateRequest() {
        return new CreateOrderRequest(
                CUSTOMER_NAME, CUSTOMER_EMAIL, List.of(createItemRequest()));
    }

    private OrderItemRequest createItemRequest() {
        return new OrderItemRequest(PRODUCT_ID, "Product", QUANTITY, ITEM_PRICE);
    }
}