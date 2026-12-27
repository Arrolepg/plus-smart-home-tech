package ru.yandex.practicum.inventory.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import ru.yandex.practicum.inventory.entity.Inventory;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(showSql = false)
public class InventoryRepositoryTest {
    private static final Long PRODUCT_ID = 10L;
    private static final Long OTHER_PRODUCT_ID = 20L;

    @Autowired
    private InventoryRepository inventoryRepository;

    @Autowired
    private TestEntityManager testEntityManager;

    @Test
    public void testExistsInventoryByProductIdExist() {
        saveInventory(PRODUCT_ID, 100, 0);
        assertThat(inventoryRepository.existsInventoryByProductId(PRODUCT_ID)).isTrue();
    }

    @Test
    public void testExistsInventoryByProductIdNoExist() {
        assertThat(inventoryRepository.existsInventoryByProductId(PRODUCT_ID)).isFalse();
    }

    @Test
    public void testExistsInventoryByProductIdDifferentProduct() {
        saveInventory(PRODUCT_ID, 100, 0);
        assertThat(inventoryRepository.existsInventoryByProductId(OTHER_PRODUCT_ID)).isFalse();
    }

    @Test
    public void testFindInventoryByProductIdFound() {
        Inventory saved = saveInventory(PRODUCT_ID, 100, 20);

        Optional<Inventory> result = inventoryRepository.findInventoryByProductId(PRODUCT_ID);

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(saved.getId());
        assertThat(result.get().getProductId()).isEqualTo(PRODUCT_ID);
        assertThat(result.get().getQuantity()).isEqualTo(100);
        assertThat(result.get().getReservedQuantity()).isEqualTo(20);
    }

    @Test
    public void testFindInventoryByProductIdNotFound() {
        assertThat(inventoryRepository.findInventoryByProductId(PRODUCT_ID)).isEmpty();
    }

    @Test
    public void testFindInventoryByProductIdDoesNotConfuseProducts() {
        saveInventory(PRODUCT_ID, 100, 0);
        Inventory other = saveInventory(OTHER_PRODUCT_ID, 200, 0);

        Optional<Inventory> result = inventoryRepository.findInventoryByProductId(OTHER_PRODUCT_ID);

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(other.getId());
        assertThat(result.get().getQuantity()).isEqualTo(200);
    }

    private Inventory saveInventory(Long productId, Integer quantity, Integer reserved) {
        Inventory inventory = Inventory.builder()
                .productId(productId)
                .quantity(quantity)
                .reservedQuantity(reserved)
                .build();
        return testEntityManager.persistAndFlush(inventory);
    }
}