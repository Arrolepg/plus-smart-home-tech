package ru.yandex.practicum.inventory.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.yandex.practicum.inventory.dto.InventoryDto;
import ru.yandex.practicum.inventory.dto.ReserveRequest;
import ru.yandex.practicum.inventory.dto.ReserveResponse;
import ru.yandex.practicum.inventory.dto.UpdateInventoryRequest;
import ru.yandex.practicum.inventory.exception.AlreadyExistsException;
import ru.yandex.practicum.inventory.exception.InsufficientStockException;
import ru.yandex.practicum.inventory.exception.InventoryQuantityException;
import ru.yandex.practicum.inventory.exception.NotFoundException;
import ru.yandex.practicum.inventory.service.InventoryService;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InventoryController.class)
public class InventoryControllerTest {
    private static final String API_PREFIX = "/api/inventory";
    private static final Long INVENTORY_ID = 1L;
    private static final Long PRODUCT_ID = 10L;
    private static final Integer QUANTITY = 100;
    private static final Integer RESERVED = 20;
    private static final Integer AVAILABLE = 80;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private InventoryService inventoryService;

    @Test
    public void testFindAll() throws Exception {
        when(inventoryService.findAll()).thenReturn(List.of(createInventoryDto()));

        mockMvc.perform(get(API_PREFIX))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        jsonPath("$[0].id").value(INVENTORY_ID),
                        jsonPath("$[0].productId").value(PRODUCT_ID),
                        jsonPath("$[0].availableQuantity").value(AVAILABLE)
                );

        verify(inventoryService).findAll();
        verifyNoMoreInteractions(inventoryService);
    }

    @Test
    public void testFindAllEmpty() throws Exception {
        when(inventoryService.findAll()).thenReturn(List.of());

        mockMvc.perform(get(API_PREFIX))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(0)
                );

        verify(inventoryService).findAll();
        verifyNoMoreInteractions(inventoryService);
    }

    @Test
    public void testFindByProductIdWithCorrectParam() throws Exception {
        when(inventoryService.findByProductId(eq(PRODUCT_ID))).thenReturn(createInventoryDto());

        mockMvc.perform(get(API_PREFIX + "/" + PRODUCT_ID))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.id").value(INVENTORY_ID),
                        jsonPath("$.productId").value(PRODUCT_ID),
                        jsonPath("$.quantity").value(QUANTITY),
                        jsonPath("$.reservedQuantity").value(RESERVED),
                        jsonPath("$.availableQuantity").value(AVAILABLE)
                );

        verify(inventoryService).findByProductId(eq(PRODUCT_ID));
        verifyNoMoreInteractions(inventoryService);
    }

    @Test
    public void testFindByProductIdNotFound() throws Exception {
        when(inventoryService.findByProductId(eq(PRODUCT_ID)))
                .thenThrow(new NotFoundException(""));

        mockMvc.perform(get(API_PREFIX + "/" + PRODUCT_ID))
                .andExpectAll(status().isNotFound());

        verify(inventoryService).findByProductId(eq(PRODUCT_ID));
        verifyNoMoreInteractions(inventoryService);
    }

    @Test
    public void testFindByProductIdWithWrongParam() throws Exception {
        mockMvc.perform(get(API_PREFIX + "/aaaa"))
                .andExpectAll(status().isInternalServerError());

        verifyNoInteractions(inventoryService);
    }

    @Test
    public void testCreateWithCorrectFields() throws Exception {
        when(inventoryService.create(any(UpdateInventoryRequest.class)))
                .thenReturn(createInventoryDto());

        mockMvc.perform(post(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateInventoryRequest(PRODUCT_ID, QUANTITY))))
                .andExpectAll(
                        status().isCreated(),
                        jsonPath("$.id").value(INVENTORY_ID),
                        jsonPath("$.productId").value(PRODUCT_ID),
                        jsonPath("$.quantity").value(QUANTITY)
                );

        verify(inventoryService).create(any(UpdateInventoryRequest.class));
        verifyNoMoreInteractions(inventoryService);
    }

    @Test
    public void testCreateWithNullProductId() throws Exception {
        mockMvc.perform(post(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":100}"))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(inventoryService);
    }

    @Test
    public void testCreateWithNullQuantity() throws Exception {
        mockMvc.perform(post(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":10}"))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(inventoryService);
    }

    @Test
    public void testCreateWithNegativeQuantity() throws Exception {
        mockMvc.perform(post(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateInventoryRequest(PRODUCT_ID, -1))))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(inventoryService);
    }

    @Test
    public void testCreateWithAlreadyExists() throws Exception {
        when(inventoryService.create(any(UpdateInventoryRequest.class)))
                .thenThrow(new AlreadyExistsException(""));

        mockMvc.perform(post(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateInventoryRequest(PRODUCT_ID, QUANTITY))))
                .andExpectAll(status().isConflict());

        verify(inventoryService).create(any(UpdateInventoryRequest.class));
        verifyNoMoreInteractions(inventoryService);
    }

    @Test
    public void testCreateReserveWithCorrectFields() throws Exception {
        ReserveResponse response = ReserveResponse.builder()
                .success(true)
                .availableQuantity(50)
                .build();
        when(inventoryService.createReserve(any(ReserveRequest.class))).thenReturn(response);

        mockMvc.perform(post(API_PREFIX + "/reserve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ReserveRequest(PRODUCT_ID, 30))))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.success").value(true),
                        jsonPath("$.availableQuantity").value(50)
                );

        verify(inventoryService).createReserve(any(ReserveRequest.class));
        verifyNoMoreInteractions(inventoryService);
    }

    @Test
    public void testCreateReserveWithNullProductId() throws Exception {
        mockMvc.perform(post(API_PREFIX + "/reserve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":10}"))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(inventoryService);
    }

    @Test
    public void testCreateReserveWithZeroQuantity() throws Exception {
        mockMvc.perform(post(API_PREFIX + "/reserve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ReserveRequest(PRODUCT_ID, 0))))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(inventoryService);
    }

    @Test
    public void testCreateReserveWithInsufficientStock() throws Exception {
        when(inventoryService.createReserve(any(ReserveRequest.class)))
                .thenThrow(new InsufficientStockException(""));

        mockMvc.perform(post(API_PREFIX + "/reserve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ReserveRequest(PRODUCT_ID, 999))))
                .andExpectAll(status().isConflict());

        verify(inventoryService).createReserve(any(ReserveRequest.class));
        verifyNoMoreInteractions(inventoryService);
    }

    @Test
    public void testCreateReserveNotFound() throws Exception {
        when(inventoryService.createReserve(any(ReserveRequest.class)))
                .thenThrow(new NotFoundException(""));

        mockMvc.perform(post(API_PREFIX + "/reserve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ReserveRequest(PRODUCT_ID, 10))))
                .andExpectAll(status().isNotFound());

        verify(inventoryService).createReserve(any(ReserveRequest.class));
        verifyNoMoreInteractions(inventoryService);
    }

    @Test
    public void testUpdateWithCorrectFields() throws Exception {
        when(inventoryService.update(any(UpdateInventoryRequest.class)))
                .thenReturn(createInventoryDto());

        mockMvc.perform(put(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateInventoryRequest(PRODUCT_ID, 200))))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.id").value(INVENTORY_ID),
                        jsonPath("$.productId").value(PRODUCT_ID)
                );

        verify(inventoryService).update(any(UpdateInventoryRequest.class));
        verifyNoMoreInteractions(inventoryService);
    }

    @Test
    public void testUpdateWithNullProductId() throws Exception {
        mockMvc.perform(put(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":100}"))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(inventoryService);
    }

    @Test
    public void testUpdateWithNegativeQuantity() throws Exception {
        mockMvc.perform(put(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateInventoryRequest(PRODUCT_ID, -5))))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(inventoryService);
    }

    @Test
    public void testUpdateWithQuantityLessThanReserved() throws Exception {
        when(inventoryService.update(any(UpdateInventoryRequest.class)))
                .thenThrow(new InventoryQuantityException(""));

        mockMvc.perform(put(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateInventoryRequest(PRODUCT_ID, 5))))
                .andExpectAll(status().isBadRequest());

        verify(inventoryService).update(any(UpdateInventoryRequest.class));
        verifyNoMoreInteractions(inventoryService);
    }

    @Test
    public void testUpdateNotFound() throws Exception {
        when(inventoryService.update(any(UpdateInventoryRequest.class)))
                .thenThrow(new NotFoundException(""));

        mockMvc.perform(put(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateInventoryRequest(PRODUCT_ID, 200))))
                .andExpectAll(status().isNotFound());

        verify(inventoryService).update(any(UpdateInventoryRequest.class));
        verifyNoMoreInteractions(inventoryService);
    }

    private InventoryDto createInventoryDto() {
        return InventoryDto.builder()
                .id(INVENTORY_ID)
                .productId(PRODUCT_ID)
                .quantity(QUANTITY)
                .reservedQuantity(RESERVED)
                .availableQuantity(AVAILABLE)
                .build();
    }
}