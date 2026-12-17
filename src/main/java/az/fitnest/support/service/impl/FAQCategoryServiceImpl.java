package az.fitnest.support.service.impl;

import az.fitnest.support.dto.FAQCategoryDto;
import az.fitnest.support.dto.FAQCategoryRequest;
import az.fitnest.support.mapper.FAQCategoryMapper;
import az.fitnest.support.model.entity.FAQCategory;
import az.fitnest.support.repository.FAQCategoryRepository;
import az.fitnest.support.repository.SupportFAQRepository;
import az.fitnest.support.service.FAQCategoryService;
import az.fitnest.support.service.TranslationService;
import az.fitnest.support.client.StorageGrpcClient;
import az.fitnest.support.client.UserServiceGrpcClient;
import az.fitnest.support.exception.BadRequestException;
import az.fitnest.support.exception.ResourceNotFoundException;
import az.fitnest.support.landing.LandingImageOutput;
import az.fitnest.support.exception.ConflictException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FAQCategoryServiceImpl implements FAQCategoryService {
    /** No SVG: it can carry scripts, and a category picture is a photo. */
    private static final Map<String, String> IMAGE_EXTENSIONS = Map.of(
            "image/png", "png", "image/jpeg", "jpg", "image/webp", "webp", "image/avif", "avif");

    private final FAQCategoryRepository categoryRepository;
    private final SupportFAQRepository faqRepository;
    private final TranslationService translationService;
    private final UserServiceGrpcClient userServiceGrpcClient;
    private final StorageGrpcClient storageClient;

    @Override
    public List<FAQCategoryDto> getAllCategories() {
        String language = resolveUserLanguage();
        return categoryRepository.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
                .map(category -> mapToDto(category, language))
                .toList();
    }

    @Override
    public FAQCategoryDto getCategoryById(Long id) {
        String language = resolveUserLanguage();
        FAQCategory category = categoryRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Category not found"));
        return mapToDto(category, language);
    }

    private FAQCategoryDto mapToDto(FAQCategory category, String language) {
        String localizedName = translationService.getTranslatedValue("FAQ_CATEGORY", String.valueOf(category.getId()), "name", language);
        if (localizedName == null || localizedName.isBlank()) {
            localizedName = category.getName();
        }
        return FAQCategoryMapper.toDto(category, localizedName);
    }

    private String resolveUserLanguage() {
        Long userId = az.fitnest.support.util.UserContext.getCurrentUserId();
        if (userId != null) {
            try {
                var user = userServiceGrpcClient.getUserById(userId);
                if (user != null && user.getLanguage() != null && !user.getLanguage().isBlank()) {
                    return user.getLanguage().toUpperCase();
                }
            } catch (Exception ignored) {
            }
        }
        try {
            org.springframework.web.context.request.RequestAttributes requestAttributes = 
                    org.springframework.web.context.request.RequestContextHolder.getRequestAttributes();
            if (requestAttributes instanceof org.springframework.web.context.request.ServletRequestAttributes) {
                jakarta.servlet.http.HttpServletRequest request = 
                        ((org.springframework.web.context.request.ServletRequestAttributes) requestAttributes).getRequest();
                String acceptLanguage = request.getHeader("Accept-Language");
                if (acceptLanguage != null && !acceptLanguage.trim().isEmpty()) {
                    String localeLang = org.springframework.context.i18n.LocaleContextHolder.getLocale().getLanguage()
                            .toUpperCase();
                    if (localeLang.equals("EN") || localeLang.equals("RU") || localeLang.equals("AZ")) {
                        return localeLang;
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return "AZ";
    }

    @Override
    @Transactional
    public FAQCategoryDto createCategory(FAQCategoryRequest request) {
        FAQCategory category = FAQCategory.builder()
                .name(request.name())
                .build();
        return FAQCategoryMapper.toDto(categoryRepository.save(category));
    }

    @Override
    @Transactional
    public FAQCategoryDto updateCategory(Long id, FAQCategoryRequest request) {
        FAQCategory category = categoryRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Category not found"));
        category.setName(request.name());
        return FAQCategoryMapper.toDto(categoryRepository.save(category));
    }

    /** Not one transaction: the upload is slow and must not hold a database connection. The old file stays in storage. */
    @Override
    public FAQCategoryDto updateImage(Long id, MultipartFile image) {
        if (!categoryRepository.existsById(id)) {
            throw new ResourceNotFoundException("error.faq_category_not_found");
        }
        byte[] bytes = read(image);
        // From the content itself: the name and the type that the browser sends can say anything.
        String type = LandingImageOutput.imageType(bytes, 0, bytes.length);
        String extension = type == null ? null : IMAGE_EXTENSIONS.get(type);
        if (extension == null) {
            throw new BadRequestException("error.image_invalid");
        }
        String fileId = storageClient.upload(bytes, "/faq-categories", UUID.randomUUID() + "." + extension, type);
        FAQCategory category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("error.faq_category_not_found"));
        category.setImageFileId(fileId);
        return FAQCategoryMapper.toDto(categoryRepository.save(category));
    }

    private static byte[] read(MultipartFile image) {
        try {
            return image.getBytes();
        } catch (IOException e) {
            throw new BadRequestException("error.image_invalid");
        }
    }

    @Override
    @Transactional
    public void deleteCategory(Long id) {
        if (faqRepository.existsByCategoryId(id)) {
            throw new ConflictException("Category cannot be deleted because it has associated FAQs", "CATEGORY_HAS_FAQS");
        }
        categoryRepository.deleteById(id);
    }
}
