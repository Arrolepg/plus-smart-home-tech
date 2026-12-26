package ru.yandex.practicum.product.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.product.entity.Product;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    @Query("""
            select p from Product as p
            left join fetch p.category
            where p.id = ?1
            """)
    Optional<Product> findByIdWithFetch(Long id);

    @Query("""
            select p from Product as p
            left join fetch p.category
            where p.active = true
            """)
    List<Product> findAllByActiveTrueWithFetch();

    @Query("""
            select p from Product as p
            left join fetch p.category
            where lower(p.name) like lower(concat('%', ?1, '%'))
            and p.active = true
            """)
    List<Product> findAllByQueryAndActiveTrueWithFetch(String query);

    @Query("""
            select p from Product as p
            join fetch p.category
            where p.category.id = ?1
            and p.active = true
            """)
    List<Product> findAllByCategoryIdAndActiveTrueWithFetch(Long categoryId);
}
