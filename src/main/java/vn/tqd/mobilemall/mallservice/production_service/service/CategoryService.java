package vn.tqd.mobilemall.mallservice.production_service.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import vn.tqd.mobilemall.mallservice.production_service.dto.request.CategoryRequest;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.CategoryResponse;

import java.util.List;

public interface CategoryService {
    String createCategory(CategoryRequest request);
    Page<CategoryResponse> getAllCategories(Pageable pageable);
    void updateCategory(String id, CategoryRequest request);
    void deleteCategory(String id);
    CategoryResponse getCategoryById(String id);
}
