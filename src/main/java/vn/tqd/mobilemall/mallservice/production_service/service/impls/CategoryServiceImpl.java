package vn.tqd.mobilemall.mallservice.production_service.service.impls;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import vn.tqd.mobilemall.mallservice.production_service.dto.request.CategoryRequest;
import vn.tqd.mobilemall.mallservice.production_service.dto.response.CategoryResponse;
import vn.tqd.mobilemall.mallservice.production_service.entity.Category;
import vn.tqd.mobilemall.mallservice.exception.ResourceNotFoundException;
import vn.tqd.mobilemall.mallservice.production_service.mapper.CategoryMapper;
import vn.tqd.mobilemall.mallservice.production_service.repository.CategoryRepository;
import vn.tqd.mobilemall.mallservice.production_service.repository.ProductRepository;
import vn.tqd.mobilemall.mallservice.production_service.service.CategoryService;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;
    private final ProductRepository productRepository;
    private static final Pattern NONLATIN = Pattern.compile("[^\\w-]");
    private static final Pattern WHITESPACE = Pattern.compile("[\\s]");

    @Override
    @Transactional
    public String createCategory(CategoryRequest request) {
        Category category = categoryMapper.toEntity(request);
        category.setId(UUID.randomUUID().toString());

        // Tạo slug
        String slug = generateSlug(request.getName());
        if (categoryRepository.existsBySlug(slug)) {
            slug += "-" + UUID.randomUUID().toString().substring(0, 4);
        }
        category.setSlug(slug);

        // Xử lý Parent (Cha - Con)
        if (StringUtils.hasText(request.getParentId())) {
            Category parent = categoryRepository.findById(request.getParentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Danh mục cha không tồn tại"));
            category.setParent(parent);
            category.setLevel(parent.getLevel() + 1);
        } else {
            category.setLevel(1);
        }

        categoryRepository.save(category);
        return category.getId();
    }
    // 1. Update Category
    @Override
    @Transactional
    public void updateCategory(String id, CategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Danh mục không tồn tại"));

        // Map data mới vào entity cũ
        // Lưu ý: Nếu tên đổi -> Muốn đổi slug thì phải generate lại (Tùy logic nghiệp vụ)
        // Ở đây mình giả định admin đổi tên thì đổi luôn slug
        if (!category.getName().equals(request.getName())) {
            String slug = generateSlug(request.getName());
            if (categoryRepository.existsBySlug(slug)) {
                slug += "-" + UUID.randomUUID().toString().substring(0, 4);
            }
            category.setSlug(slug);
        }

        category.setName(request.getName());
        category.setIsActive(request.getIsActive());

        // Update Parent nếu có thay đổi (Logic cây danh mục)
        if (StringUtils.hasText(request.getParentId()) && !request.getParentId().equals(category.getParent() != null ? category.getParent().getId() : null)) {
            Category newParent = categoryRepository.findById(request.getParentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Danh mục cha mới không tồn tại"));
            category.setParent(newParent);
            category.setLevel(newParent.getLevel() + 1);
        } else if (!StringUtils.hasText(request.getParentId())) {
            // Nếu set parent = null -> Trở thành danh mục gốc
            category.setParent(null);
            category.setLevel(1);
        }

        categoryRepository.save(category);
    }

    // 2. Delete Category
    @Override
    @Transactional
    public void deleteCategory(String id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Danh mục không tồn tại"));

        // Check ràng buộc 1: Có danh mục con không?
        if (categoryRepository.existsByParentId(id)) {
            throw new RuntimeException("Không thể xóa danh mục này vì vẫn còn danh mục con.");
        }

        // Check ràng buộc 2: Có sản phẩm không?
        if (productRepository.existsByCategoryId(id)) { // Cần thêm method này trong ProductRepository
            throw new RuntimeException("Không thể xóa danh mục này vì vẫn còn sản phẩm liên kết.");
        }

        categoryRepository.delete(category);
    }

    // 3. Get Detail
    @Override
    public CategoryResponse getCategoryById(String id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Danh mục không tồn tại"));
        return categoryMapper.toResponse(category);
    }

    @Override
    public Page<CategoryResponse> getAllCategories(Pageable pageable) {
        // findAll(pageable) là hàm có sẵn của JpaRepository
        Page<Category> categoryPage = categoryRepository.findAll(pageable);

        // Convert Page<Entity> sang Page<DTO>
        return categoryPage.map(categoryMapper::toResponse);
    }
    // ... (Hàm generateSlug giống ProductService)
    private String generateSlug(String input) {
        if (!StringUtils.hasText(input)) return "";
        String nowhitespace = WHITESPACE.matcher(input).replaceAll("-");
        String normalized = Normalizer.normalize(nowhitespace, Normalizer.Form.NFD);
        String slug = NONLATIN.matcher(normalized).replaceAll("");
        return slug.toLowerCase(Locale.ENGLISH);
    }
}