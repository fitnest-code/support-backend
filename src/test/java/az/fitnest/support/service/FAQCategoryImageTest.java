package az.fitnest.support.service;

import az.fitnest.support.client.StorageGrpcClient;
import az.fitnest.support.exception.BadRequestException;
import az.fitnest.support.exception.ResourceNotFoundException;
import az.fitnest.support.model.entity.FAQCategory;
import az.fitnest.support.repository.FAQCategoryRepository;
import az.fitnest.support.service.impl.FAQCategoryServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.endsWith;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class FAQCategoryImageTest {

    private static final byte[] PNG = "\u0089PNG\r\n\u001a\n...".getBytes(StandardCharsets.ISO_8859_1);

    private final FAQCategoryRepository categories = mock(FAQCategoryRepository.class);
    private final StorageGrpcClient storage = mock(StorageGrpcClient.class);
    private final FAQCategoryService service = new FAQCategoryServiceImpl(categories, null, null, null, storage);

    @BeforeEach
    void oneCategory() {
        FAQCategory category = FAQCategory.builder().id(5L).name("Ödəniş").build();
        when(categories.existsById(5L)).thenReturn(true);
        when(categories.findById(5L)).thenReturn(Optional.of(category));
        when(categories.save(category)).thenReturn(category);
    }

    @Test
    void keepsThePictureUnderAnAddressOfItsOwn() {
        when(storage.upload(eq(PNG), any(), endsWith(".png"), eq("image/png"))).thenReturn("777");
        var saved = service.updateImage(5L, new MockMultipartFile("image", "../../a.html", "text/html", PNG));
        assertEquals("/landing/v1/faqs/images/777", saved.imageUrl());
        assertEquals("Ödəniş", saved.name());
    }

    @Test
    void refusesEverythingThatIsNotAPhoto() {
        for (String content : new String[]{"", "<html></html>", "<svg onload=\"alert(1)\"></svg>", "GIF89a"}) {
            var file = new MockMultipartFile("image", "a.png", "image/png", content.getBytes(StandardCharsets.UTF_8));
            assertThrows(BadRequestException.class, () -> service.updateImage(5L, file));
        }
        assertThrows(ResourceNotFoundException.class,
                () -> service.updateImage(6L, new MockMultipartFile("image", PNG)));
        verifyNoInteractions(storage);
    }
}
