package com.handygrid.category;

import com.handygrid.category.entity.Category;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Owner: Member 7
 * Purpose: Spring Data JPA repository for Category entities.
 */
@Repository
public interface CategoryRepository extends JpaRepository<Category, Integer> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Integer id);

    boolean existsBySlug(String slug);

    List<Category> findByActiveTrueOrderByDisplayOrderAscNameAsc();

    List<Category> findByNameContainingIgnoreCaseAndActiveTrueOrderByDisplayOrderAscNameAsc(String name);

    List<Category> findByNameContainingIgnoreCaseOrderByDisplayOrderAscNameAsc(String name);

    List<Category> findByParentId(Integer parentId);

    long countByParentId(Integer parentId);
}
