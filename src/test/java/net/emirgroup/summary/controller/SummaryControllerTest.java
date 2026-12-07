package net.emirgroup.summary.controller;

import net.emirgroup.summary.model.Post;
import net.emirgroup.summary.model.Summary;
import net.emirgroup.summary.model.User;
import net.emirgroup.summary.service.SummaryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class SummaryControllerTest {
    @Mock
    private SummaryService service;

    @InjectMocks
    private SummaryController controller;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void homeShowsSummaryApiLink() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("Summary API")))
                .andExpect(content().string(containsString("/users/1/summary")));

        verifyNoInteractions(service);
    }

    @Test
    void rendersPartialSummaryAsJson() throws Exception {
        when(service.getSummary(1)).thenReturn(new Summary(
                new User(1, "Ada", "ada", "ada@example.com"), List.of(), false));

        mvc.perform(get("/users/1/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.name").value("Ada"))
                .andExpect(jsonPath("$.posts").isEmpty())
                .andExpect(jsonPath("$.postsAvailable").value(false));
    }

    @Test
    void rendersCompleteSummaryAsJson() throws Exception {
        when(service.getSummary(1)).thenReturn(new Summary(
                new User(1, "Ada", "ada", "ada@example.com"),
                List.of(new Post(1, 10, "Title", "Body")), true));

        mvc.perform(get("/users/1/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.id").value(1))
                .andExpect(jsonPath("$.user.username").value("ada"))
                .andExpect(jsonPath("$.user.email").value("ada@example.com"))
                .andExpect(jsonPath("$.posts[0].userId").value(1))
                .andExpect(jsonPath("$.posts[0].id").value(10))
                .andExpect(jsonPath("$.posts[0].title").value("Title"))
                .andExpect(jsonPath("$.posts[0].body").value("Body"))
                .andExpect(jsonPath("$.postsAvailable").value(true));
    }

    @Test
    void rejectsNonPositiveId() throws Exception {
        mvc.perform(get("/users/0/summary"))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/users/-1/summary"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

}