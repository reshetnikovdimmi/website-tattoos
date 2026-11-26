package ru.tattoo.maxsim.controller.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;
import ru.tattoo.maxsim.model.DTO.PageResult;
import ru.tattoo.maxsim.model.Sketches;
import ru.tattoo.maxsim.service.interf.SketchesService;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

class SketchesPageControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        SketchesService service = mock(SketchesService.class);
        when(service.getSketchesPage(anyInt(), anyInt()))
                .thenReturn(new PageResult<>(List.<Sketches>of(), 0, 9, 0, 0, List.of(9, 12, 15)));

        mockMvc = MockMvcBuilders.standaloneSetup(new SketchesController(service))
                .setViewResolvers(new InternalResourceViewResolver("/WEB-INF/views/", ".html"))
                .build();
    }

    @Test
    void pageAlwaysReturnsFullView() throws Exception {
        mockMvc.perform(get("/sketches"))
                .andExpect(status().isOk())
                .andExpect(view().name("sketches"));
    }

    @Test
    void fragmentReturnsOnlyGrid() throws Exception {
        mockMvc.perform(get("/sketches").param("fragment", "grid"))
                .andExpect(status().isOk())
                .andExpect(view().name("sketches::galleryFilter"));
    }
}
