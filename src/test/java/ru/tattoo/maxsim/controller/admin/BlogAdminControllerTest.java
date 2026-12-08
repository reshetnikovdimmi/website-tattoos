package ru.tattoo.maxsim.controller.admin;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;
import ru.tattoo.maxsim.service.interf.BlogService;
import ru.tattoo.maxsim.service.interf.CommitsService;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

class BlogAdminControllerTest {

    private BlogAdminController controller;
    private CommitsService commitsService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        controller = new BlogAdminController();
        commitsService = mock(CommitsService.class);
        BlogService blogService = mock(BlogService.class);
        ReflectionTestUtils.setField(controller, "commitsService", commitsService);
        ReflectionTestUtils.setField(controller, "blogService", blogService);
        when(commitsService.findLimit()).thenReturn(List.of());
        when(blogService.findLimit()).thenReturn(List.of());
        when(blogService.findAll()).thenReturn(List.of());

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setViewResolvers(new InternalResourceViewResolver("/WEB-INF/views/", ".html"))
                .build();
    }

    @Test
    void deleteCommitAcceptsPostAndReturnsCommentFragment() throws Exception {
        mockMvc.perform(post("/admin/blog/delete-commit/42")
                        .param("fragment", "commit"))
                .andExpect(status().isOk())
                .andExpect(view().name("fragment-admin/blog::commit"));

        verify(commitsService).deleteById(42L);
    }
}
