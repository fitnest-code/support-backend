package az.fitnest.support.service;

import az.fitnest.support.dto.FAQCategoryDto;
import az.fitnest.support.dto.FAQCategoryRequest;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

public interface FAQCategoryService {
    List<FAQCategoryDto> getAllCategories();
    FAQCategoryDto getCategoryById(Long id);
    FAQCategoryDto createCategory(FAQCategoryRequest request);
    FAQCategoryDto updateCategory(Long id, FAQCategoryRequest request);
    FAQCategoryDto updateImage(Long id, MultipartFile image);
    void deleteCategory(Long id);
}
