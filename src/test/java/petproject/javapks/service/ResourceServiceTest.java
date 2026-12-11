package petproject.javapks.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import petproject.javapks.dto.request.resource.ResourceFilterRequest;
import petproject.javapks.dto.response.ResourceDto;
import petproject.javapks.mapper.ResourceMapper;
import petproject.javapks.model.Resource;
import petproject.javapks.repository.ResourceRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ResourceServiceTest {

    @Mock
    private ResourceRepository resourceRepository;

    @Mock
    private ResourceMapper resourceMapper;

    @InjectMocks
    private ResourceService resourceService;

    private Resource buildResource() {
        Resource resource = new Resource();
        resource.setUuid(UUID.fromString("22222222-2222-2222-2222-222222222222"));
        resource.setTitle("pag-e2e-1");
        resource.setDescription("desc");
        resource.setCreatedAt(LocalDateTime.of(2024, 1, 1, 12, 0));
        resource.setUpdatedAt(LocalDateTime.of(2024, 1, 1, 12, 0));
        return resource;
    }

    private ResourceDto buildResourceDto() {
        return new ResourceDto(
                UUID.fromString("22222222-2222-2222-2222-222222222222"),
                "pag-e2e-1",
                "desc",
                LocalDateTime.of(2024, 1, 1, 12, 0),
                LocalDateTime.of(2024, 1, 1, 12, 0),
                List.of()
        );
    }

    // ===================== getResources =====================

    @Test
    void getResources_shouldReturnMappedDtos() {
        // given
        ResourceFilterRequest filter = new ResourceFilterRequest(null, null, null, null);
        Resource resource = buildResource();
        ResourceDto dto = buildResourceDto();

        when(resourceRepository.findAll(any(Specification.class), any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of(resource)));
        when(resourceMapper.toDto(resource)).thenReturn(dto);

        // when
        List<ResourceDto> result = resourceService.getResources(filter, 0L, 20L, "createdAt", "desc", null, null);

        // then
        assertThat(result).containsExactly(dto);
    }

    @Test
    void getResources_shouldAppendUuidTiebreaker_forStablePagination() {
        // given — порядок должен быть тотальным: без uuid-тайбрейкера
        // offset-пагинация дублирует строки при вставке/удалении между страницами
        ResourceFilterRequest filter = new ResourceFilterRequest(null, null, null, null);

        when(resourceRepository.findAll(any(Specification.class), any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of()));

        // when
        resourceService.getResources(filter, 0L, 20L, "createdAt", "desc", null, null);

        // then — createdAt DESC, затем ASC по uuid как последнее правило
        ArgumentCaptor<PageRequest> captor = ArgumentCaptor.forClass(PageRequest.class);
        verify(resourceRepository).findAll(any(Specification.class), captor.capture());

        Sort sort = captor.getValue().getSort();
        assertThat(sort.getOrderFor("createdAt")).isNotNull();
        assertThat(sort.getOrderFor("createdAt").getDirection()).isEqualTo(Sort.Direction.DESC);
        assertThat(sort.getOrderFor("uuid")).isNotNull();
        assertThat(sort.getOrderFor("uuid").getDirection()).isEqualTo(Sort.Direction.ASC);
        assertThat(sort.toList().get(sort.toList().size() - 1).getProperty()).isEqualTo("uuid");
    }

    @Test
    void getResources_shouldKeepUuidTiebreaker_whenSortFieldInvalid() {
        // given / when
        ResourceFilterRequest filter = new ResourceFilterRequest(null, null, null, null);

        when(resourceRepository.findAll(any(Specification.class), any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of()));

        resourceService.getResources(filter, 0L, 20L, "hackerField", "asc", null, null);

        // then — фолбэк на createdAt не должен терять uuid-тайбрейкер
        ArgumentCaptor<PageRequest> captor = ArgumentCaptor.forClass(PageRequest.class);
        verify(resourceRepository).findAll(any(Specification.class), captor.capture());

        Sort sort = captor.getValue().getSort();
        assertThat(sort.getOrderFor("createdAt")).isNotNull();
        assertThat(sort.getOrderFor("uuid")).isNotNull();
    }

    @Test
    void getResources_shouldUseDefaultPageParams_whenNull() {
        // given
        ResourceFilterRequest filter = new ResourceFilterRequest(null, null, null, null);

        when(resourceRepository.findAll(any(Specification.class), any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of()));

        // when
        resourceService.getResources(filter, null, null, null, null, null, null);

        // then — дефолты 0/20 и сортировка createdAt DESC + uuid ASC
        ArgumentCaptor<PageRequest> captor = ArgumentCaptor.forClass(PageRequest.class);
        verify(resourceRepository).findAll(any(Specification.class), captor.capture());

        PageRequest pageRequest = captor.getValue();
        assertThat(pageRequest.getPageNumber()).isZero();
        assertThat(pageRequest.getPageSize()).isEqualTo(20);
        assertThat(pageRequest.getSort().getOrderFor("createdAt").getDirection())
                .isEqualTo(Sort.Direction.DESC);
        assertThat(pageRequest.getSort().getOrderFor("uuid")).isNotNull();
    }

    @Test
    void getResources_shouldUseCursor_whenProvided() {
        // given — keyset-режим: курсор задаёт позицию, offset-страница всегда первая
        ResourceFilterRequest filter = new ResourceFilterRequest(null, null, null, null);
        LocalDateTime cursorTime = LocalDateTime.of(2024, 1, 1, 12, 0);
        UUID cursorUuid = UUID.fromString("22222222-2222-2222-2222-222222222222");

        when(resourceRepository.findAll(any(Specification.class), any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of()));

        // when — offset=20 при курсоре не должен двигать страницу
        resourceService.getResources(filter, 20L, 20L, "createdAt", "desc", cursorTime, cursorUuid);

        // then
        ArgumentCaptor<PageRequest> captor = ArgumentCaptor.forClass(PageRequest.class);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Specification<Resource>> specCaptor =
                ArgumentCaptor.forClass(Specification.class);
        verify(resourceRepository).findAll(specCaptor.capture(), captor.capture());

        assertThat(captor.getValue().getPageNumber()).isZero();
        assertThat(captor.getValue().getPageSize()).isEqualTo(20);
        assertThat(specCaptor.getValue()).isNotNull();
    }

    @Test
    void getResources_shouldIgnoreHalfCursor_andFallBackToOffset() {
        // given — передан только afterCreatedAt без afterUuid: курсор неполный,
        // работаем как раньше по offset
        ResourceFilterRequest filter = new ResourceFilterRequest(null, null, null, null);
        LocalDateTime cursorTime = LocalDateTime.of(2024, 1, 1, 12, 0);

        when(resourceRepository.findAll(any(Specification.class), any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of()));

        // when
        resourceService.getResources(filter, 40L, 20L, "createdAt", "desc", cursorTime, null);

        // then — страница 2 по offset (40/20)
        ArgumentCaptor<PageRequest> captor = ArgumentCaptor.forClass(PageRequest.class);
        verify(resourceRepository).findAll(any(Specification.class), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isEqualTo(2);
    }
}
